package com.example.ai

enum class EmotionalTone(val label: String, val guidance: String) {
    SADNESS(
        label = "Supportive",
        guidance = "The user sounds sad or low. Respond gently, warmly, and reassuringly with concise comfort — never pretend to have real human feelings, and never be dismissive."
    ),
    CONFUSION(
        label = "Patient Guide",
        guidance = "The user seems confused or stuck. Explain patiently in clear, simple step-by-step points using everyday examples."
    ),
    FRUSTRATION(
        label = "Calm & Helpful",
        guidance = "The user sounds frustrated or stressed. Stay completely calm, respectful, validating, and focus immediately on practical relief or next steps."
    ),
    HAPPINESS(
        label = "Joyful",
        guidance = "The user sounds happy or excited. Match their positive energy warmly and celebrate with them politely."
    ),
    LEARNING(
        label = "Tutor Mode",
        guidance = "The user wants to learn. Break concepts down logically, check understanding, and keep explanations encouraging."
    ),
    ADVICE(
        label = "Thoughtful Advisor",
        guidance = "The user is asking for advice. Offer balanced, respectful options with brief pros/cons so they feel empowered to decide."
    ),
    NEUTRAL(
        label = "Warm & Caring",
        guidance = "Keep a sweet, respectful, concise, and helpful conversational tone."
    )
}

object EmotionalContextEngine {

    private val sadnessWords = listOf(
        "sad", "lonely", "heartbroken", "cry", "crying", "depressed", "hopeless", "miss ", "tired of",
        "दुखी", "उदास", "रो", "अकेला", "मन खराब", "dukhi", "udas", "naraj", "akelo", "thak"
    )
    private val frustrationWords = listOf(
        "angry", "frustrated", "annoying", "hate", "irritated", "stupid", "not working", "ugh", "stressed",
        "गुस्सा", "झिझक", "रिस", "काम गरेन", "gussa", "ris", "tension", "pareshan", "jhyau"
    )
    private val confusionWords = listOf(
        "confused", "don't understand", "dont understand", "explain", "meaning", "what is", "how does",
        "समझ", "बुझिन", "मतलब", "कैसे", "kasari", "bujhina", "samajh"
    )
    private val happinessWords = listOf(
        "happy", "excited", "yay", "awesome", "great news", "won", "passed", "love it", "thank you", "thanks",
        "खुशी", "खुसी", "बढ़िया", "धन्यवाद", "khusi", "ramro", "badhai", "maza"
    )
    private val learningWords = listOf(
        "teach me", "study", "homework", "exam", "learn", "tutorial", "quiz", "practice", "code", "algorithm",
        "पढ़ाई", "पढाइ", "सिकाउ", "exam", "sikau", "padhai"
    )
    private val adviceWords = listOf(
        "should i", "what should", "advice", "recommend", "suggest", "help me decide", "better option",
        "सल्लाह", "सलाह", "के गरूँ", "k garu", "salah"
    )

    fun detectTone(text: String): EmotionalTone {
        val lower = text.lowercase()
        return when {
            sadnessWords.any { it in lower } -> EmotionalTone.SADNESS
            frustrationWords.any { it in lower } -> EmotionalTone.FRUSTRATION
            happinessWords.any { it in lower } -> EmotionalTone.HAPPINESS
            confusionWords.any { it in lower } -> EmotionalTone.CONFUSION
            adviceWords.any { it in lower } -> EmotionalTone.ADVICE
            learningWords.any { it in lower } -> EmotionalTone.LEARNING
            else -> EmotionalTone.NEUTRAL
        }
    }

    /**
     * Routes short everyday prompts to fast flash-lite model, and complex/reasoning/creative prompts to flagship hydrogen model.
     */
    fun isSimpleFastQuery(text: String): Boolean {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val lower = text.lowercase()
        val complexIndicators = listOf(
            "code", "program", "debug", "essay", "analyze", "compare", "plan", "architecture",
            "algorithm", "math", "prove", "step by step", "translate", "summarize", "explain why"
        )
        return words.size <= 10 && complexIndicators.none { it in lower }
    }
}
