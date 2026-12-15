package com.example.myapplication

import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.model.RecentScanDto
import com.example.myapplication.data.network.model.toAnalysisResultDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditRegressionUnitTest {

    @Test
    fun isValidBackendUrl_acceptsHttpAndHttpsWithHostAndRejectsInvalidSchemes() {
        assertTrue(NetworkConfig.isValidBackendUrl("http://127.0.0.1/Truthlense_backened/"))
        assertTrue(NetworkConfig.isValidBackendUrl("http://192.168.1.42:8080/Truthlense_backened/"))
        assertTrue(NetworkConfig.isValidBackendUrl("https://api.example.org/Truthlense_backened/"))

        assertFalse(NetworkConfig.isValidBackendUrl(""))
        assertFalse(NetworkConfig.isValidBackendUrl("   "))
        assertFalse(NetworkConfig.isValidBackendUrl("ftp://127.0.0.1/file"))
        assertFalse(NetworkConfig.isValidBackendUrl("javascript:alert(1)"))
        assertFalse(NetworkConfig.isValidBackendUrl("http:///missing-host"))
    }

    @Test
    fun recentScanToAnalysisResult_safelyHandlesJsonNullFields() {
        val dto = RecentScanDto(
            id = 42,
            title = "Test Claim",
            scanType = "news",
            trustScore = null,
            isInsufficientEvidence = true,
            verdict = "Needs Further Verification",
            sourceCredibility = null,
            createdAt = "2026-12-01 12:00:00",
            reasoning = """{"summary":null,"risk_level":null,"risk_explanation":null,"formatted_date":null,"reasons":null,"supporting_sources":null}"""
        )

        val result = dto.toAnalysisResultDto()
        assertEquals(42, result.id)
        assertNull(result.trustScore)
        assertTrue(result.isInsufficientEvidence)
        assertEquals("Moderate Caution Risk", result.riskLevel)
        assertTrue(result.reasons.isEmpty())
        assertTrue(result.supportingSources.isEmpty())
    }

    @Test
    fun isValidWebUrl_requiresHostWithDot() {
        assertTrue(NetworkConfig.isValidWebUrl("https://www.bbc.com/news"))
        assertTrue(NetworkConfig.isValidWebUrl("http://reuters.com"))
        assertFalse(NetworkConfig.isValidWebUrl("https://localhost"))
        assertFalse(NetworkConfig.isValidWebUrl("https://notadomain"))
        assertFalse(NetworkConfig.isValidWebUrl("ftp://bbc.com"))
    }

    @Test
    fun recentScanToAnalysisResult_restoresUrlAndForensicMetadataFromReasoning() {
        val dto = RecentScanDto(
            id = 99,
            title = "NASA Earth Photo",
            scanType = "url",
            trustScore = 92,
            isInsufficientEvidence = false,
            verdict = "Verified / True",
            sourceCredibility = "Authoritative",
            createdAt = "2026-12-02 12:00:00",
            reasoning = """{
                "summary":"Verified by NASA",
                "risk_level":"Minimal Risk",
                "domain":"nasa.gov",
                "effective_url":"https://science.nasa.gov/earth",
                "evidence_supporting_score":"Corroborated by 2 sources",
                "caveat":"Check primary mission page",
                "search_time":"02 Dec 2026, 06:30:00 UTC"
            }"""
        )
        val result = dto.toAnalysisResultDto()
        assertEquals("Minimal Risk", result.riskLevel)
        assertEquals("nasa.gov", result.domain)
        assertEquals("https://science.nasa.gov/earth", result.content)
        assertEquals("Corroborated by 2 sources", result.evidenceSupportingScore)
        assertEquals("Check primary mission page", result.caveat)
        assertEquals("02 Dec 2026, 06:30:00 UTC", result.searchTime)
    }
}
