package com.example.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LiveWeatherData(
    val locationName: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val condition: String,
    val retrievedAt: String,
    val sourceUrl: String
)

data class LiveCurrencyData(
    val base: String,
    val target: String,
    val rate: Double,
    val convertedAmount: Double,
    val inputAmount: Double,
    val date: String,
    val retrievedAt: String,
    val sourceUrl: String
)

data class LiveSearchHit(
    val title: String,
    val summary: String,
    val sourceName: String,
    val sourceUrl: String,
    val retrievedAt: String
)

sealed interface LiveInfoResult<out T> {
    data class Success<T>(val data: T) : LiveInfoResult<T>
    data class Error(val message: String) : LiveInfoResult<Nothing>
}

object VirgoLiveInfoService {

    private fun nowLabel(): String =
        SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()).format(Date())

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9_000
            readTimeout = 10_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "VIRGO-AI-Android/1.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Service returned HTTP $code")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchWeather(cityQuery: String): LiveInfoResult<LiveWeatherData> =
        withContext(Dispatchers.IO) {
            val cleanCity = cityQuery.trim().ifBlank { "Kathmandu" }
            runCatching {
                val enc = URLEncoder.encode(cleanCity, "UTF-8")
                val geoBody = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$enc&count=1&language=en&format=json")
                val geoJson = JSONObject(geoBody)
                val results = geoJson.optJSONArray("results")
                if (results == null || results.length() == 0) {
                    return@withContext LiveInfoResult.Error("Couldn't find location \"$cleanCity\". Try another city name.")
                }
                val place = results.getJSONObject(0)
                val lat = place.getDouble("latitude")
                val lon = place.getDouble("longitude")
                val label = listOfNotNull(
                    place.optString("name").takeIf { it.isNotBlank() },
                    place.optString("country").takeIf { it.isNotBlank() }
                ).joinToString(", ")

                val wUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto"
                val wJson = JSONObject(httpGet(wUrl))
                val cur = wJson.getJSONObject("current")
                val code = cur.optInt("weather_code", -1)

                LiveInfoResult.Success(
                    LiveWeatherData(
                        locationName = label,
                        temperatureC = cur.optDouble("temperature_2m", 0.0),
                        feelsLikeC = cur.optDouble("apparent_temperature", 0.0),
                        humidityPercent = cur.optInt("relative_humidity_2m", 0),
                        windKmh = cur.optDouble("wind_speed_10m", 0.0),
                        condition = mapWmoCode(code),
                        retrievedAt = nowLabel(),
                        sourceUrl = "https://open-meteo.com/"
                    )
                )
            }.getOrElse { e ->
                LiveInfoResult.Error("Live weather unavailable: ${e.localizedMessage ?: "Check your internet connection."}")
            }
        }

    suspend fun fetchCurrencyRate(
        amount: Double,
        from: String,
        to: String
    ): LiveInfoResult<LiveCurrencyData> = withContext(Dispatchers.IO) {
        val base = from.uppercase().trim()
        val target = to.uppercase().trim()
        if (base == target) {
            return@withContext LiveInfoResult.Success(
                LiveCurrencyData(base, target, 1.0, amount, amount, "Live", nowLabel(), "https://www.frankfurter.app/")
            )
        }
        runCatching {
            val url = "https://api.frankfurter.app/latest?amount=${String.format(Locale.US, "%.2f", amount)}&from=$base&to=$target"
            val json = JSONObject(httpGet(url))
            val rates = json.getJSONObject("rates")
            val converted = rates.getDouble(target)
            val rate = if (amount > 0.0) converted / amount else converted
            LiveInfoResult.Success(
                LiveCurrencyData(
                    base = base,
                    target = target,
                    rate = rate,
                    convertedAmount = converted,
                    inputAmount = amount,
                    date = json.optString("date", "Latest"),
                    retrievedAt = nowLabel(),
                    sourceUrl = "https://www.frankfurter.app/"
                )
            )
        }.getOrElse { e ->
            LiveInfoResult.Error(
                "Currency rate unavailable for $base → $target (${e.localizedMessage ?: "offline or unsupported currency pair"})."
            )
        }
    }

    suspend fun searchLiveKnowledge(query: String): LiveInfoResult<List<LiveSearchHit>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) {
                return@withContext LiveInfoResult.Error("Please enter a search topic.")
            }
            val hits = mutableListOf<LiveSearchHit>()
            val enc = URLEncoder.encode(clean, "UTF-8")
            val retrieved = nowLabel()

            // 1. DuckDuckGo Instant Answer API (free HTTPS, no key)
            runCatching {
                val ddg = JSONObject(httpGet("https://api.duckduckgo.com/?q=$enc&format=json&no_html=1&skip_disambig=1"))
                val abs = ddg.optString("AbstractText").trim()
                val absUrl = ddg.optString("AbstractURL").trim()
                val heading = ddg.optString("Heading").trim().ifBlank { clean }
                if (abs.isNotBlank()) {
                    hits.add(
                        LiveSearchHit(
                            title = heading,
                            summary = abs,
                            sourceName = ddg.optString("AbstractSource").ifBlank { "DuckDuckGo Instant Answer" },
                            sourceUrl = absUrl.ifBlank { "https://duckduckgo.com/?q=$enc" },
                            retrievedAt = retrieved
                        )
                    )
                }
                val related = ddg.optJSONArray("RelatedTopics")
                if (related != null) {
                    for (i in 0 until minOf(related.length(), 4)) {
                        val item = related.optJSONObject(i) ?: continue
                        val text = item.optString("Text").trim()
                        val firstUrl = item.optString("FirstURL").trim()
                        if (text.isNotBlank() && firstUrl.startsWith("https://")) {
                            hits.add(
                                LiveSearchHit(
                                    title = text.substringBefore(" - ").take(60),
                                    summary = text,
                                    sourceName = "Web Result",
                                    sourceUrl = firstUrl,
                                    retrievedAt = retrieved
                                )
                            )
                        }
                    }
                }
            }

            // 2. Wikipedia REST summary API (free HTTPS, trustworthy encyclopedic source)
            runCatching {
                val wikiTitle = URLEncoder.encode(clean.replace(' ', '_'), "UTF-8")
                val wiki = JSONObject(httpGet("https://en.wikipedia.org/api/rest_v1/page/summary/$wikiTitle"))
                val extract = wiki.optString("extract").trim()
                val pageUrl = wiki.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page")
                    .orEmpty()
                if (extract.isNotBlank()) {
                    hits.add(
                        LiveSearchHit(
                            title = wiki.optString("title", clean),
                            summary = extract,
                            sourceName = "Wikipedia",
                            sourceUrl = pageUrl.ifBlank { "https://en.wikipedia.org/wiki/$wikiTitle" },
                            retrievedAt = retrieved
                        )
                    )
                }
            }

            if (hits.isEmpty()) {
                LiveInfoResult.Error("No instant summary found for \"$clean\". You can tap 'Open Web Search' to view live results in your browser.")
            } else {
                LiveInfoResult.Success(hits.distinctBy { it.sourceUrl })
            }
        }

    fun buildWebSearchUrl(query: String): String {
        val enc = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://duckduckgo.com/?q=$enc"
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75 -> "Snowfall"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Live conditions"
    }
}
