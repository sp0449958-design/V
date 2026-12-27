package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.services.LiveInfoResult
import com.example.services.VirgoLiveInfoService
import com.example.ui.components.VirgoGlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalVirgoVisuals
import com.example.ui.theme.VirgoAmber
import com.example.ui.theme.VirgoEmerald
import com.example.ui.theme.VirgoRose
import com.example.viewmodel.VirgoViewModel
import java.util.Locale

@Composable
fun LiveWebTab(viewModel: VirgoViewModel) {
    val visuals = LocalVirgoVisuals.current
    val weatherRes by viewModel.weatherResult.collectAsStateWithLifecycle()
    val weatherLoading by viewModel.weatherLoading.collectAsStateWithLifecycle()
    val currencyRes by viewModel.currencyResult.collectAsStateWithLifecycle()
    val currencyLoading by viewModel.currencyLoading.collectAsStateWithLifecycle()
    val searchRes by viewModel.searchResult.collectAsStateWithLifecycle()
    val searchLoading by viewModel.searchLoading.collectAsStateWithLifecycle()

    var city by remember { mutableStateOf("Kathmandu") }
    var amount by remember { mutableStateOf("100") }
    var fromCurr by remember { mutableStateOf("USD") }
    var toCurr by remember { mutableStateOf("INR") }
    var searchQuery by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        // Real-Time Weather (Open-Meteo HTTPS)
        item {
            VirgoGlassCard(borderColor = visuals.highlightGlow.copy(alpha = 0.38f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.WbSunny, null, tint = VirgoAmber)
                    Text("Live Weather", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                }
                Text("Source: Open-Meteo real-time HTTPS API", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("live_weather_city")
                    )
                    Button(
                        onClick = { viewModel.fetchLiveWeather(city) },
                        enabled = !weatherLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.primaryAccent, contentColor = visuals.voidColor),
                        modifier = Modifier.testTag("live_weather_button")
                    ) {
                        if (weatherLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = visuals.voidColor)
                        else Text("Check")
                    }
                }
                when (val r = weatherRes) {
                    is LiveInfoResult.Success -> {
                        val w = r.data
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(w.locationName, style = MaterialTheme.typography.titleSmall, color = visuals.primaryAccent, fontWeight = FontWeight.Bold)
                        Text(
                            String.format(Locale.US, "%.1f°C • %s", w.temperatureC, w.condition),
                            style = MaterialTheme.typography.headlineSmall,
                            color = visuals.textPrimary
                        )
                        Text(
                            String.format(Locale.US, "Feels %.1f°C  |  Humidity %d%%  |  Wind %.1f km/h", w.feelsLikeC, w.humidityPercent, w.windKmh),
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.textSecondary
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("LIVE • ${w.retrievedAt}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = VirgoEmerald)
                            OutlinedButton(onClick = { viewModel.runDeviceAction(viewModel.deviceController.openUrl(w.sourceUrl)) }) {
                                Text("Source", color = visuals.highlightGlow)
                            }
                        }
                    }
                    is LiveInfoResult.Error -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(r.message, style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                    }
                    null -> Unit
                }
            }
        }

        // Live Currency Rates (Frankfurter HTTPS)
        item {
            VirgoGlassCard(borderColor = visuals.primaryAccent.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CurrencyExchange, null, tint = VirgoEmerald)
                    Text("Live Currency Exchange", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                }
                Text("Source: Frankfurter ECB rates (note: major world currencies)", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amt") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fromCurr, onValueChange = { fromCurr = it.uppercase().take(3) }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(value = toCurr, onValueChange = { toCurr = it.uppercase().take(3) }, label = { Text("To") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("USD→INR", "EUR→USD", "GBP→USD", "USD→JPY", "AUD→USD")) { pair ->
                        Surface(
                            onClick = {
                                val parts = pair.split("→")
                                fromCurr = parts[0]; toCurr = parts[1]
                                viewModel.fetchLiveCurrency(amount.toDoubleOrNull() ?: 1.0, parts[0], parts[1])
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = visuals.voidColor.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, visuals.primaryAccent.copy(alpha = 0.3f))
                        ) {
                            Text(pair, style = MaterialTheme.typography.labelSmall, color = visuals.primaryAccent, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.fetchLiveCurrency(amount.toDoubleOrNull() ?: 1.0, fromCurr, toCurr) },
                    enabled = !currencyLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = visuals.voidColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (currencyLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = visuals.voidColor)
                    else Text("Convert Live Rate")
                }
                when (val r = currencyRes) {
                    is LiveInfoResult.Success -> {
                        val c = r.data
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            String.format(Locale.US, "%.2f %s = %.2f %s", c.inputAmount, c.base, c.convertedAmount, c.target),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = VirgoEmerald
                        )
                        Text(
                            String.format(Locale.US, "Rate: 1 %s = %.4f %s • As of %s (fetched %s)", c.base, c.rate, c.target, c.date, c.retrievedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = visuals.textSecondary
                        )
                    }
                    is LiveInfoResult.Error -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(r.message, style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                    }
                    null -> Unit
                }
            }
        }

        // Live Web Knowledge Search (DuckDuckGo Instant Answer + Wikipedia REST)
        item {
            VirgoGlassCard(borderColor = visuals.secondaryAccent.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Public, null, tint = visuals.highlightGlow)
                    Text("Live Internet Search", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
                }
                Text("Fetches live summaries with clickable source links & timestamps", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tech news, science, places, public info...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("live_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.fetchLiveSearch(searchQuery) },
                        enabled = !searchLoading && searchQuery.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.secondaryAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1f).testTag("live_search_button")
                    ) {
                        if (searchLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        else {
                            Icon(Icons.Filled.Search, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Search Live")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (searchQuery.isNotBlank()) {
                                viewModel.runDeviceAction(
                                    viewModel.deviceController.openUrl(VirgoLiveInfoService.buildWebSearchUrl(searchQuery))
                                )
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp), tint = visuals.highlightGlow)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Browser", color = visuals.highlightGlow)
                    }
                }
                when (val r = searchRes) {
                    is LiveInfoResult.Success -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        r.data.forEach { hit ->
                            Surface(
                                onClick = { viewModel.runDeviceAction(viewModel.deviceController.openUrl(hit.sourceUrl)) },
                                shape = RoundedCornerShape(14.dp),
                                color = visuals.voidColor.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, visuals.primaryAccent.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(hit.title, style = MaterialTheme.typography.titleSmall, color = visuals.primaryAccent, fontWeight = FontWeight.Bold)
                                    Text(hit.summary, style = MaterialTheme.typography.bodySmall, color = visuals.textSecondary)
                                    Text(
                                        "${hit.sourceName} • Retrieved ${hit.retrievedAt} (tap to open)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = visuals.highlightGlow
                                    )
                                }
                            }
                        }
                    }
                    is LiveInfoResult.Error -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(r.message, style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                    }
                    null -> Unit
                }
            }
        }
    }
}
