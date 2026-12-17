package com.example.myapplication.data.network.model

import com.example.myapplication.data.network.client.RetrofitClient
import com.example.myapplication.data.network.repository.TruthLensDomainEvaluator
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken

data class AnalyzeClaimRequest(
    @SerializedName("user_id")
    val userId: Int? = null,

    @SerializedName("content")
    val content: String,

    @SerializedName("scan_type")
    val scanType: String = "news"
)

data class AnalyzeImageRequest(
    @SerializedName("user_id")
    val userId: Int? = null,

    @SerializedName("image")
    val image: String,

    @SerializedName("mime_type")
    val mimeType: String = "image/jpeg",

    @SerializedName("claim")
    val claim: String? = null,

    @SerializedName("ocr_text")
    val ocrText: String? = null
)

data class AnalyzeUrlRequest(
    @SerializedName("user_id")
    val userId: Int? = null,

    @SerializedName("url")
    val url: String,

    @SerializedName("scan_type")
    val scanType: String = "url"
)

data class PageSignalDto(
    @SerializedName("icon_emoji")
    val iconEmoji: String = "🌐",

    @SerializedName("title")
    val title: String = "",

    @SerializedName("subtitle")
    val subtitle: String = "",

    @SerializedName("status")
    val status: String = "verified"
)

data class ImageSignalDto(
    @SerializedName("label")
    val label: String = "",

    @SerializedName("status")
    val status: String = "normal",

    @SerializedName("description")
    val description: String = ""
)

data class SubClaimDto(
    @SerializedName("statement")
    val statement: String = "",

    @SerializedName("status")
    val status: String = "VERIFIED", // VERIFIED, FALSE, MISLEADING, UNVERIFIED

    @SerializedName("details")
    val details: String? = null,

    @SerializedName("evidence_sources")
    val evidenceSources: List<String> = emptyList()
)

data class AnalysisSourceDto(
    @SerializedName("name")
    val name: String = "",

    @SerializedName("domain")
    val domain: String? = null,

    @SerializedName("match_percentage")
    val matchPercentage: Int = 80,

    @SerializedName("url")
    val url: String? = null,

    @SerializedName("details")
    val details: String? = null,

    @SerializedName("published_date")
    val publishedDate: String? = null,

    @SerializedName("stance")
    val stance: String? = "supports"
)

data class ReportMetricDto(
    @SerializedName("label")
    val label: String = "",

    @SerializedName("percentage")
    val percentage: Int = 50
)

enum class ResolvedVerdictKind {
    SYNTHETIC_MEDIA,
    TRUE,
    FALSE,
    MISLEADING,
    INSUFFICIENT
}

data class AnalysisResultDto(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("user_id")
    val userId: Int? = null,

    @SerializedName("title")
    val title: String = "",

    @SerializedName("content")
    val content: String? = null,

    @SerializedName("trust_score")
    val trustScore: Int? = null,

    @SerializedName("is_insufficient_evidence")
    val isInsufficientEvidence: Boolean = false,

    @SerializedName("verdict")
    val verdict: String = "Needs Further Verification",

    @SerializedName("label")
    val label: String? = null,

    @SerializedName("badge")
    val badge: String? = null,

    @SerializedName("classification")
    val classification: String? = null,

    @SerializedName("ml_classification")
    val mlClassification: String? = null,

    @SerializedName("is_ai_generated")
    val isAiGenerated: Boolean = false,

    @SerializedName("synthetic_media")
    val syntheticMedia: Boolean = false,

    @SerializedName("risk_level")
    val riskLevel: String? = null,

    @SerializedName("risk_explanation")
    val riskExplanation: String? = null,

    @SerializedName("risk_assessment")
    val riskAssessment: String? = null,

    @SerializedName("summary")
    val summary: String = "",

    @SerializedName("original_explanation")
    val originalExplanation: String? = null,

    @SerializedName("reasons")
    val reasons: List<String> = emptyList(),

    @SerializedName("evidence_supporting_score")
    val evidenceSupportingScore: String? = null,

    @SerializedName("sub_claims")
    val subClaims: List<SubClaimDto> = emptyList(),

    @SerializedName("supporting_sources")
    val supportingSources: List<AnalysisSourceDto> = emptyList(),

    @SerializedName("contradicting_sources")
    val contradictingSources: List<AnalysisSourceDto> = emptyList(),

    @SerializedName("metrics")
    val metrics: List<ReportMetricDto> = emptyList(),

    @SerializedName("supporting_evidence")
    val supportingEvidence: String? = null,

    @SerializedName("contradicting_evidence")
    val contradictingEvidence: String? = null,

    @SerializedName("verification_limitations")
    val verificationLimitations: String? = null,

    @SerializedName("caveat")
    val caveat: String? = null,

    @SerializedName("source_credibility")
    val sourceCredibility: String? = null,

    @SerializedName("domain")
    val domain: String? = null,

    @SerializedName("scan_type")
    val scanType: String = "news",

    @SerializedName("image_url")
    val imageUrl: String? = null,

    @SerializedName("image_signals")
    val imageSignals: List<ImageSignalDto> = emptyList(),

    @SerializedName("page_signals")
    val pageSignals: List<PageSignalDto> = emptyList(),

    @SerializedName("is_ssl_verified")
    val isSslVerified: Boolean = false,

    @SerializedName("effective_url")
    val effectiveUrl: String? = null,

    @SerializedName("timestamp")
    val timestamp: String? = null,

    @SerializedName("formatted_date")
    val formattedDate: String? = null,

    @SerializedName("search_time")
    val searchTime: String? = null
) {
    fun resolvedOriginalExplanation(): String {
        return originalExplanation?.trim()?.takeIf { it.isNotEmpty() }
            ?: riskAssessment?.trim()?.takeIf { it.isNotEmpty() }
            ?: summary.trim()
    }

    fun buildTrustScoreSubExplanation(): String {
        val unit = when (scanType.lowercase()) {
            "url" -> "webpage"
            "image" -> "image"
            else -> "claim"
        }
        val kind = resolveVerdictKind()
        val score = trustScore
        val supName = supportingSources.firstOrNull()?.name?.trim()?.takeIf { it.isNotEmpty() }
        val conName = contradictingSources.firstOrNull()?.name?.trim()?.takeIf { it.isNotEmpty() }
        val mlNote = mlClassification?.trim()?.uppercase()?.takeIf { it == "REAL" || it == "FAKE" }

        return when (kind) {
            ResolvedVerdictKind.SYNTHETIC_MEDIA -> {
                val scorePart = score?.let { " ($it%)" }.orEmpty()
                "Synthetic or AI-generated media signals were detected$scorePart; treat this media as unauthentic."
            }
            ResolvedVerdictKind.INSUFFICIENT -> {
                when (unit) {
                    "webpage" -> "Not enough reliable external evidence is available to confidently verify this webpage."
                    "image" -> "Not enough reliable evidence or verifiable text is available to confirm this image."
                    else -> "Not enough reliable evidence is available to confidently verify this claim."
                }
            }
            ResolvedVerdictKind.FALSE -> {
                val sourcePart = conName?.let { " and contradicted by $it" }.orEmpty()
                "The available evidence does not support this $unit$sourcePart."
            }
            ResolvedVerdictKind.MISLEADING -> {
                "Some parts of this $unit are supported, but certain details are contradicted or need further verification."
            }
            ResolvedVerdictKind.TRUE -> {
                val s = score ?: 0
                when {
                    s >= 70 -> {
                        val srcSuffix = when {
                            supportingSources.size > 1 && supName != null -> " ($supName and ${supportingSources.size - 1} more)"
                            supName != null -> " ($supName)"
                            else -> ""
                        }
                        "This $unit is supported by the available evidence and verified sources$srcSuffix."
                    }
                    s >= 40 -> {
                        "Some parts of this $unit are supported, but certain details need further verification."
                    }
                    else -> {
                        val mlSuffix = if (mlNote != null) " (ML style: $mlNote)" else ""
                        "The available evidence does not sufficiently support this $unit$mlSuffix."
                    }
                }
            }
        }
    }

    fun isSyntheticMedia(): Boolean {
        if (isAiGenerated || syntheticMedia) return true
        val combined = listOfNotNull(verdict, label, badge, classification)
            .joinToString(" ")
        return combined.contains("ai-generated", ignoreCase = true) ||
            combined.contains("synthetic", ignoreCase = true)
    }

    fun resolveVerdictKind(): ResolvedVerdictKind {
        // 1. Strict Priority 1: Synthetic / AI-Generated Media
        if (isSyntheticMedia()) {
            return ResolvedVerdictKind.SYNTHETIC_MEDIA
        }
        val raw = verdict.trim()
        // 2. Strict Priority 2: Explicit TRUE / FALSE / MISLEADING verdict with numeric trustScore
        if (trustScore != null && !isInsufficientEvidence) {
            if (raw.contains("Manipulated", ignoreCase = true) ||
                raw.contains("Misleading", ignoreCase = true) ||
                raw.contains("Partial", ignoreCase = true) ||
                raw.contains("Exaggerat", ignoreCase = true)
            ) {
                return ResolvedVerdictKind.MISLEADING
            }
            if (raw.contains("False", ignoreCase = true) ||
                raw.contains("Fake", ignoreCase = true)
            ) {
                return ResolvedVerdictKind.FALSE
            }
            if (raw.contains("True", ignoreCase = true) ||
                raw.contains("Verified", ignoreCase = true) ||
                raw.contains("Authentic", ignoreCase = true)
            ) {
                return ResolvedVerdictKind.TRUE
            }
        }
        // 3. Strict Priority 3: Needs Further Verification (N/A)
        if ((isInsufficientEvidence && trustScore == null) ||
            trustScore == null ||
            raw.isBlank() ||
            raw.contains("Further", ignoreCase = true) ||
            raw.contains("Insufficient", ignoreCase = true) ||
            raw.contains("Unverified", ignoreCase = true)
        ) {
            return ResolvedVerdictKind.INSUFFICIENT
        }
        return ResolvedVerdictKind.TRUE
    }

    fun normalizedWithPriority(): AnalysisResultDto {
        return when (resolveVerdictKind()) {
            ResolvedVerdictKind.SYNTHETIC_MEDIA -> copy(
                isInsufficientEvidence = false,
                verdict = verdict.ifBlank { label ?: "AI-Generated" },
                riskExplanation = riskExplanation ?: riskAssessment
            )
            ResolvedVerdictKind.INSUFFICIENT -> copy(
                trustScore = null,
                isInsufficientEvidence = true,
                verdict = verdict.ifBlank { "Needs Further Verification" }
            )
            else -> copy(
                isInsufficientEvidence = false
            )
        }
    }
}

data class RecentScanDto(
    @SerializedName("id")
    val id: Int,

    @SerializedName("title")
    val title: String,

    @SerializedName("scan_type")
    val scanType: String,

    @SerializedName("trust_score")
    val trustScore: Int? = null,

    @SerializedName("is_insufficient_evidence")
    val isInsufficientEvidence: Boolean = false,

    @SerializedName("verdict")
    val verdict: String,

    @SerializedName("source_credibility")
    val sourceCredibility: String? = null,

    @SerializedName("created_at")
    val createdAt: String,

    @SerializedName("reasoning")
    val reasoning: String? = null,

    @SerializedName("image_url")
    val imageUrl: String? = null
)

data class TrendTopicItemDto(
    @SerializedName("topic")
    val topic: String = "",

    @SerializedName("count")
    val count: Int = 0,

    @SerializedName("percentage")
    val percentage: Int = 0,

    @SerializedName("avg_trust_score")
    val avgTrustScore: Int? = null
)

data class TrendingClaimItemDto(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("title")
    val title: String = "",

    @SerializedName("topic")
    val topic: String = "General News",

    @SerializedName("scan_type")
    val scanType: String = "news",

    @SerializedName("verdict")
    val verdict: String = "Needs Further Verification",

    @SerializedName("trust_score")
    val trustScore: Int? = null,

    @SerializedName("is_insufficient_evidence")
    val isInsufficientEvidence: Boolean = false,

    @SerializedName("created_at")
    val createdAt: String = ""
)

data class TrendInsightsDto(
    @SerializedName("most_checked_topic")
    val mostCheckedTopic: String = "No Topics Yet",

    @SerializedName("most_checked_count")
    val mostCheckedCount: Int = 0,

    @SerializedName("total_checks")
    val totalChecks: Int = 0,

    @SerializedName("average_trust_score")
    val averageTrustScore: Int? = null,

    @SerializedName("topic_breakdown")
    val topicBreakdown: List<TrendTopicItemDto> = emptyList(),

    @SerializedName("trending_claims")
    val trendingClaims: List<TrendingClaimItemDto> = emptyList(),

    @SerializedName("updated_at")
    val updatedAt: String = "",

    @SerializedName("retention_days")
    val retentionDays: Int = 14
)

fun RecentScanDto.toAnalysisResultDto(): AnalysisResultDto {
    var parsedSummary = "Verified scan record #$id from history."
    var parsedReasons = emptyList<String>()
    var parsedSuppSources = emptyList<AnalysisSourceDto>()
    var parsedContraSources = emptyList<AnalysisSourceDto>()
    var parsedMetrics = emptyList<ReportMetricDto>()
    var parsedSubClaims = emptyList<SubClaimDto>()
    var parsedImageSignals = emptyList<ImageSignalDto>()
    var parsedPageSignals = emptyList<PageSignalDto>()
    var parsedRiskLevel: String? = null
    var parsedRiskExplanation: String? = null
    var parsedEvidenceSupportingScore: String? = null
    var parsedSupportingEvidence: String? = null
    var parsedContradictingEvidence: String? = null
    var parsedVerificationLimitations: String? = null
    var parsedCaveat: String? = null
    var parsedDomain: String? = null
    var parsedEffectiveUrl: String? = null
    var parsedSearchTime: String? = null
    var parsedFormattedDate: String? = createdAt

    if (!reasoning.isNullOrBlank()) {
        try {
            val jsonObject = JsonParser.parseString(reasoning).asJsonObject
            fun optStr(key: String): String? =
                jsonObject.get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString

            optStr("summary")?.let { parsedSummary = it }
            optStr("reply")?.takeIf { it.isNotBlank() }?.let { aiReplyText ->
                parsedSummary = aiReplyText
            }
            jsonObject.get("reasons")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<String>>() {}.type
                parsedReasons = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            jsonObject.get("supporting_sources")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<AnalysisSourceDto>>() {}.type
                parsedSuppSources = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            jsonObject.get("contradicting_sources")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<AnalysisSourceDto>>() {}.type
                parsedContraSources = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            jsonObject.get("metrics")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<ReportMetricDto>>() {}.type
                parsedMetrics = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            jsonObject.get("sub_claims")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<SubClaimDto>>() {}.type
                parsedSubClaims = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            jsonObject.get("image_signals")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<ImageSignalDto>>() {}.type
                parsedImageSignals = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            jsonObject.get("page_signals")?.takeIf { !it.isJsonNull && it.isJsonArray }?.let { el ->
                val listType = object : TypeToken<List<PageSignalDto>>() {}.type
                parsedPageSignals = RetrofitClient.gson.fromJson(el, listType) ?: emptyList()
            }
            optStr("risk_level")?.let { parsedRiskLevel = it }
            optStr("risk_explanation")?.let { parsedRiskExplanation = it }
            optStr("evidence_supporting_score")?.let { parsedEvidenceSupportingScore = it }
            optStr("supporting_evidence")?.let { parsedSupportingEvidence = it }
            optStr("contradicting_evidence")?.let { parsedContradictingEvidence = it }
            optStr("verification_limitations")?.let { parsedVerificationLimitations = it }
            optStr("caveat")?.let { parsedCaveat = it }
            optStr("domain")?.let { parsedDomain = it }
            optStr("effective_url")?.let { parsedEffectiveUrl = it }
            optStr("search_time")?.let { parsedSearchTime = it }
            optStr("formatted_date")?.let { parsedFormattedDate = it }
        } catch (_: Exception) {}
    }

    val isSynthetic = verdict.contains("ai-generated", ignoreCase = true) ||
        verdict.contains("synthetic", ignoreCase = true)

    val effectiveInsufficient = !isSynthetic && (
        isInsufficientEvidence ||
        trustScore == null ||
        verdict.contains("Further", ignoreCase = true) ||
        verdict.contains("Insufficient", ignoreCase = true) ||
        verdict.contains("Unverified", ignoreCase = true)
    )

    val fallbackRisk = when {
        effectiveInsufficient -> "Moderate Caution Risk"
        verdict.contains("False", ignoreCase = true) || verdict.contains("Fake", ignoreCase = true) -> "Critical Misinformation Risk"
        verdict.contains("Manipulated", ignoreCase = true) || verdict.contains("AI-Generated", ignoreCase = true) ||
            verdict.contains("Misleading", ignoreCase = true) -> "High Risk"
        else -> "Minimal Risk"
    }

    return AnalysisResultDto(
        id = id,
        title = title,
        content = parsedEffectiveUrl ?: title,
        trustScore = if (effectiveInsufficient) null else trustScore,
        isInsufficientEvidence = effectiveInsufficient,
        verdict = if (effectiveInsufficient) verdict.ifBlank { "Needs Further Verification" } else verdict,
        riskLevel = parsedRiskLevel ?: fallbackRisk,
        riskExplanation = parsedRiskExplanation ?: "Verification record loaded from scan history.",
        summary = parsedSummary,
        reasons = parsedReasons,
        evidenceSupportingScore = parsedEvidenceSupportingScore,
        pageSignals = parsedPageSignals,
        subClaims = parsedSubClaims,
        supportingSources = parsedSuppSources,
        contradictingSources = parsedContraSources,
        metrics = parsedMetrics,
        supportingEvidence = parsedSupportingEvidence,
        contradictingEvidence = parsedContradictingEvidence,
        verificationLimitations = parsedVerificationLimitations,
        caveat = parsedCaveat,
        sourceCredibility = sourceCredibility,
        domain = parsedDomain,
        scanType = scanType,
        imageUrl = imageUrl,
        effectiveUrl = parsedEffectiveUrl,
        formattedDate = parsedFormattedDate,
        searchTime = parsedSearchTime,
        timestamp = createdAt
    ).normalizedWithPriority()
}
