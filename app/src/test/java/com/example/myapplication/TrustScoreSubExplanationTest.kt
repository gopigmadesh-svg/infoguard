package com.example.myapplication

import com.example.myapplication.data.network.model.AnalysisResultDto
import com.example.myapplication.data.network.model.AnalysisSourceDto
import org.junit.Assert.assertTrue
import org.junit.Test

class TrustScoreSubExplanationTest {

    @Test
    fun scanNews_verdictsGenerateDynamicExplanations() {
        val verified = AnalysisResultDto(
            verdict = "Verified / True",
            trustScore = 88,
            scanType = "news",
            supportingSources = listOf(AnalysisSourceDto(name = "Reuters"))
        )
        assertTrue(verified.buildTrustScoreSubExplanation().contains("supported by the available evidence"))
        assertTrue(verified.buildTrustScoreSubExplanation().contains("Reuters"))

        val refuted = AnalysisResultDto(
            verdict = "False",
            trustScore = 20,
            scanType = "news",
            contradictingSources = listOf(AnalysisSourceDto(name = "NASA"))
        )
        assertTrue(refuted.buildTrustScoreSubExplanation().contains("does not support this claim"))
        assertTrue(refuted.buildTrustScoreSubExplanation().contains("NASA"))

        val misleading = AnalysisResultDto(
            verdict = "Misleading",
            trustScore = 48,
            scanType = "news"
        )
        assertTrue(misleading.buildTrustScoreSubExplanation().contains("Some parts of this claim are supported"))

        val insufficient = AnalysisResultDto(
            verdict = "Needs Further Verification",
            trustScore = null,
            isInsufficientEvidence = true,
            scanType = "news"
        )
        assertTrue(insufficient.buildTrustScoreSubExplanation().contains("Not enough reliable evidence"))
    }

    @Test
    fun scanUrl_andScanImage_generateScanTypeSpecificExplanations() {
        val urlVerified = AnalysisResultDto(
            verdict = "Verified / True",
            trustScore = 90,
            scanType = "url",
            supportingSources = listOf(AnalysisSourceDto(name = "nasa.gov"))
        )
        assertTrue(urlVerified.buildTrustScoreSubExplanation().contains("webpage"))
        assertTrue(urlVerified.buildTrustScoreSubExplanation().contains("nasa.gov"))

        val imageAi = AnalysisResultDto(
            verdict = "AI-Generated",
            trustScore = 16,
            isAiGenerated = true,
            scanType = "image"
        )
        assertTrue(imageAi.buildTrustScoreSubExplanation().contains("Synthetic or AI-generated"))

        val imageInsufficient = AnalysisResultDto(
            verdict = "Needs Further Verification",
            trustScore = null,
            isInsufficientEvidence = true,
            scanType = "image"
        )
        assertTrue(imageInsufficient.buildTrustScoreSubExplanation().contains("image"))
    }
}
