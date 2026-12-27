package com.example

import com.example.ai.EmotionalContextEngine
import com.example.ai.EmotionalTone
import com.example.services.VirgoApkDownloader
import com.example.services.VirgoUpdateChecker
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VirgoLogicUnitTest {

    @Test
    fun emotionalTone_detectsSadnessConfusionFrustrationHappiness() {
        assertEquals(EmotionalTone.SADNESS, EmotionalContextEngine.detectTone("I feel so lonely and sad today"))
        assertEquals(EmotionalTone.SADNESS, EmotionalContextEngine.detectTone("Aaja dherai dukhi chu"))
        assertEquals(EmotionalTone.FRUSTRATION, EmotionalContextEngine.detectTone("This app is not working, so frustrated!"))
        assertEquals(EmotionalTone.CONFUSION, EmotionalContextEngine.detectTone("I don't understand how this works"))
        assertEquals(EmotionalTone.CONFUSION, EmotionalContextEngine.detectTone("Yo kasari garne?"))
        assertEquals(EmotionalTone.HAPPINESS, EmotionalContextEngine.detectTone("I passed my exam, so happy!"))
        assertEquals(EmotionalTone.LEARNING, EmotionalContextEngine.detectTone("Teach me Kotlin coroutines"))
        assertEquals(EmotionalTone.ADVICE, EmotionalContextEngine.detectTone("Should I buy this phone?"))
        assertEquals(EmotionalTone.NEUTRAL, EmotionalContextEngine.detectTone("Good morning Virgo"))
    }

    @Test
    fun smartModelRouting_distinguishesFastFromComplexQueries() {
        assertTrue(EmotionalContextEngine.isSimpleFastQuery("Hi Virgo, how are you?"))
        assertFalse(EmotionalContextEngine.isSimpleFastQuery("Write Kotlin code to analyze and sort a list step by step"))
        assertFalse(EmotionalContextEngine.isSimpleFastQuery("Translate this paragraph into Nepali"))
    }

    @Test
    fun updateVersionCheck_preventsDowngradesAndDetectsNewerSemver() {
        assertTrue(VirgoUpdateChecker.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(VirgoUpdateChecker.isNewerVersion("1.2", "1.1.9"))
        assertTrue(VirgoUpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(VirgoUpdateChecker.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(VirgoUpdateChecker.isNewerVersion("1.0", "1.0.1"))
        assertFalse(VirgoUpdateChecker.isNewerVersion("0.9.5", "1.0"))
    }

    @Test
    fun apkSha256_matchesKnownDigest() {
        val temp = File.createTempFile("virgo_sha_test", ".bin")
        try {
            temp.writeText("virgo-ai")
            val digest = VirgoApkDownloader.computeSha256(temp)
            assertEquals(64, digest.length)
            assertEquals(
                "70891ec73105407f1c2342cd296afd303aa767b6050bff890d46e182c67803f9",
                digest
            )
        } finally {
            temp.delete()
        }
    }
}
