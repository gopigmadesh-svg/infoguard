package com.example.myapplication.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrValidationTest {

    @Test
    fun clearFactualClaim_isAccepted() {
        val eval = OcrProcessor.evaluateExtractedText(
            "India successfully landed Chandrayaan-3 near the Moon south pole region in August 2023."
        )
        assertTrue(eval.isMeaningfulClaim)
        assertEquals(
            "India successfully landed Chandrayaan-3 near the Moon south pole region in August 2023.",
            eval.validClaimText
        )
        assertNull(eval.rejectedReason)
    }

    @Test
    fun emptyText_isRejectedAsNoClaim() {
        val eval = OcrProcessor.evaluateExtractedText("   \n  ")
        assertFalse(eval.isMeaningfulClaim)
        assertNull(eval.validClaimText)
        assertNull(eval.rejectedReason)
    }

    @Test
    fun incompleteAndMeaninglessOcrFragments_areRejected() {
        val samples = listOf("Star", "iStOr", "iStQr", "BREAKING NEWS", "a1 b2 c3 d4", "xx zzz qqq pppp")
        for (sample in samples) {
            val eval = OcrProcessor.evaluateExtractedText(sample)
            assertFalse("Expected rejection for: $sample", eval.isMeaningfulClaim)
            assertNull("Expected null claim for: $sample", eval.validClaimText)
            assertEquals("incomplete_or_unreadable", eval.rejectedReason)
        }
    }

    @Test
    fun manualClaimForUploadedPhoto_isAccepted() {
        assertTrue(
            OcrProcessor.isValidClaimText("MS Dhoni captained India to win the 2011 Cricket World Cup")
        )
    }

    @Test
    fun identificationQuestionPrompt_isRejectedWithClearReason() {
        val prompt = "Who is this person? Identify him and provide verified facts about his career, achievements, contributions to Indian cricket."
        val eval = OcrProcessor.evaluateExtractedText(prompt)
        assertFalse(eval.isMeaningfulClaim)
        assertNull(eval.validClaimText)
        assertEquals("identification_question", eval.rejectedReason)
        assertTrue(OcrProcessor.isIdentificationQuestionOrPrompt(prompt))
    }
}
