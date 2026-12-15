package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.data.network.client.DirectApiClient
import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.client.RetrofitClient
import com.example.myapplication.data.network.model.AiChatHistoryItem
import com.example.myapplication.data.network.model.AiChatRequest
import com.example.myapplication.data.network.model.AiChatResponseData
import com.example.myapplication.data.network.model.AiConversationDetailDto
import com.example.myapplication.data.network.model.AiConversationSummaryDto
import com.example.myapplication.data.network.model.ApiResponse
import com.example.myapplication.data.network.model.DeleteAiConversationRequest
import com.example.myapplication.data.network.model.RenameAiConversationRequest
import com.google.gson.reflect.TypeToken
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * AI Providers supported by TruthLens
 */
enum class AiProvider {
    LOCAL_SLM,
    LOCAL_ML
}

/**
 * AI Models configurable in Ask AI Chat Screen
 */
enum class AiModelOption(
    val id: String,
    val displayName: String,
    val provider: String,
    val modelCode: String,
    val badge: String,
    val description: String
) {
    TRUTHLENS_LOCAL_SLM(
        id = "truthlens-slm",
        displayName = "TruthLens AI (Local SLM)",
        provider = "local_slm",
        modelCode = "qwen-2.5-1.5b-instruct",
        badge = "Offline / Local",
        description = "On-device/local Qwen 2.5 1.5B model running strictly on CPU with zero cloud API dependency"
    ),
    TRUTHLENS_LOCAL_ML(
        id = "truthlens-ml",
        displayName = "TruthLens Local ML & Evidence Engine",
        provider = "local_ml",
        modelCode = "tfidf-logistic-regression",
        badge = "Local NLP",
        description = "Trained TF-IDF + Logistic Regression model & real-time multi-source evidence synthesizer"
    );

    companion object {
        fun fromId(id: String): AiModelOption {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
                ?: entries.firstOrNull { it.modelCode.equals(id, ignoreCase = true) }
                ?: TRUTHLENS_LOCAL_SLM
        }
    }
}

/**
 * Fact-Checking Focus Modes
 */
enum class AiVerificationFocus(
    val id: String,
    val title: String,
    val description: String,
    val promptContext: String
) {
    FACT_CHECK(
        id = "fact_check",
        title = "Fact-Checking",
        description = "Verify factual claims against authoritative databases",
        promptContext = "[Focus: Verify factual accuracy and identify disinformation patterns]"
    ),
    SOURCE_BIAS(
        id = "source_bias",
        title = "Source & Bias",
        description = "Analyze publisher bias, tone, and editorial integrity",
        promptContext = "[Focus: Analyze source credibility, potential bias, and journalistic standards]"
    ),
    DEEP_EVIDENCE(
        id = "deep_evidence",
        title = "Deep Evidence",
        description = "In-depth breakdown with primary source citations",
        promptContext = "[Focus: Provide detailed historical context, primary documents, and counter-evidence]"
    );

    companion object {
        fun fromId(id: String): AiVerificationFocus {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FACT_CHECK
        }
    }
}

data class ChatHistoryMessage(
    val text: String,
    val isUser: Boolean
)

/**
 * Secure AI Chat Repository for TruthLens.
 * 
 * LOCAL AI ARCHITECTURE:
 * - Zero cloud AI API keys required.
 * - All AI requests are handled securely by the local TruthLens backend (ai_chat.php)
 * - Communicates directly with local Qwen 2.5 1.5B SLM and trained local ML engine.
 */
object AiChatRepository {

    private const val PREFS_NAME = "truthlens_ai_config"
    private const val KEY_SELECTED_MODEL = "selected_ai_model"
    private const val KEY_SELECTED_FOCUS = "selected_ai_focus"
    private const val KEY_CUSTOM_BASE_URL = "custom_backend_base_url"

    // User-configurable preferences (Defaults to local SLM)
    var selectedModel: AiModelOption = AiModelOption.TRUTHLENS_LOCAL_SLM
    var selectedFocus: AiVerificationFocus = AiVerificationFocus.FACT_CHECK

    // Backward-compatible properties
    var apiKey: String = ""
    var selectedProvider: AiProvider
        get() = when (selectedModel.provider) {
            "local_ml" -> AiProvider.LOCAL_ML
            else -> AiProvider.LOCAL_SLM
        }
        set(value) {
            selectedModel = when (value) {
                AiProvider.LOCAL_ML -> AiModelOption.TRUTHLENS_LOCAL_ML
                AiProvider.LOCAL_SLM -> AiModelOption.TRUTHLENS_LOCAL_SLM
            }
        }
    var customBackendUrl: String = ""

    fun loadPreferences(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedModelId = prefs.getString(KEY_SELECTED_MODEL, AiModelOption.TRUTHLENS_LOCAL_SLM.id) ?: AiModelOption.TRUTHLENS_LOCAL_SLM.id
        val savedFocusId = prefs.getString(KEY_SELECTED_FOCUS, AiVerificationFocus.FACT_CHECK.id) ?: AiVerificationFocus.FACT_CHECK.id
        val savedBaseUrl = NetworkConfig.loadSavedBaseUrl(context)

        if (!savedBaseUrl.isNullOrBlank()) {
            customBackendUrl = savedBaseUrl
            RetrofitClient.updateBaseUrl(savedBaseUrl)
        }
        
        selectedModel = AiModelOption.fromId(savedModelId)
        selectedFocus = AiVerificationFocus.fromId(savedFocusId)
    }

    fun savePreferences(context: Context, model: AiModelOption, focus: AiVerificationFocus, customUrl: String? = null) {
        selectedModel = model
        selectedFocus = focus
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_SELECTED_MODEL, model.id)
            putString(KEY_SELECTED_FOCUS, focus.id)
            apply()
        }
        if (!customUrl.isNullOrBlank()) {
            if (NetworkConfig.saveCustomBaseUrl(context, customUrl)) {
                customBackendUrl = NetworkConfig.currentBaseUrl
                RetrofitClient.updateBaseUrl(NetworkConfig.currentBaseUrl)
            }
        }
    }

    /**
     * Sends message to TruthLens local backend AI service.
     */
    suspend fun fetchAiResponse(
        history: List<ChatHistoryMessage>,
        userMessage: String,
        userId: Int? = null,
        conversationId: String? = null,
        conversationTitle: String? = null,
        userMsgId: String? = null,
        assistantMsgId: String? = null,
        userTimestamp: String? = null
    ): String = withContext(Dispatchers.IO) {
        val trimmedMessage = userMessage.trim()
        if (trimmedMessage.isBlank()) {
            return@withContext "Please type a message before sending."
        }

        // Map compact recent history turns (last 4, trimmed to keep CPU prefill fast)
        val historyItems = history.takeLast(4).mapNotNull { turn ->
            val clean = turn.text.trim()
            if (clean.isEmpty()) return@mapNotNull null
            val cap = if (turn.isUser) 220 else 260
            val clipped = if (clean.length > cap) clean.take(cap) + "..." else clean
            AiChatHistoryItem(
                role = if (turn.isUser) "user" else "model",
                text = clipped
            )
        }

        // Formulate prompt with verification focus context
        val contextPrompt = if (selectedFocus != AiVerificationFocus.FACT_CHECK) {
            "${selectedFocus.promptContext}\n\n$trimmedMessage"
        } else {
            trimmedMessage
        }

        val request = AiChatRequest(
            prompt = contextPrompt,
            history = historyItems,
            provider = selectedModel.provider,
            model = selectedModel.modelCode,
            userId = userId,
            conversationId = conversationId,
            conversationTitle = conversationTitle,
            userMsgId = userMsgId,
            assistantMsgId = assistantMsgId,
            userTimestamp = userTimestamp
        )

        val response = RetrofitClient.executeApiCall { it.sendAiChatMessage(request) }
        if (response.success) {
            val reply = response.data?.reply ?: response.message
            if (reply.isNotBlank()) {
                return@withContext reply
            }
        } else if (response.message.isNotBlank() &&
            !response.message.contains("Cannot connect", ignoreCase = true) &&
            !response.message.contains("Cannot reach", ignoreCase = true)
        ) {
            return@withContext "⚠️ **TruthLens AI Notice**\n\n${response.message}"
        }

        // Server Unreachable: Display clear, actionable error
        val serverTarget = NetworkConfig.currentBaseUrl
        val lanHost = NetworkConfig.getHostLabel(NetworkConfig.DEFAULT_LAN_BASE_URL)
        return@withContext "⚠️ **TruthLens AI Server Connection Error**\n\n" +
                "Could not establish a connection to the TruthLens backend server at:\n`$serverTarget`\n\n" +
                "**Troubleshooting Checklist:**\n" +
                "1. **Apache Server:** Verify that Apache is started in your XAMPP Control Panel on port 80.\n" +
                "2. **USB Debugging (Physical Device):** Run `ensure_adb_reverse.bat` on your PC so port 80 is forwarded to your phone (`adb reverse tcp:80 tcp:80`).\n" +
                "3. **Wi-Fi LAN (Same Network):** Ensure your phone and PC are connected to the same Wi-Fi (`$lanHost`).\n" +
                "4. Tap ⚙️ at the top right of this chat to verify the server address or select an AI model."
    }

    suspend fun fetchConversations(userId: Int): Result<List<AiConversationSummaryDto>> = withContext(Dispatchers.IO) {
        val response = RetrofitClient.executeApiCall { it.getAiConversations(userId = userId) }
        if (response.success) {
            Result.success(response.data ?: emptyList())
        } else {
            Result.failure(Exception(response.message.ifBlank { "Unable to fetch AI conversations." }))
        }
    }

    suspend fun fetchConversationDetail(
        userId: Int,
        conversationId: String
    ): Result<AiConversationDetailDto> = withContext(Dispatchers.IO) {
        val response = RetrofitClient.executeApiCall { it.getAiConversation(userId = userId, conversationId = conversationId) }
        val detail = response.data
        if (response.success && detail != null) {
            Result.success(detail)
        } else {
            Result.failure(Exception(response.message.ifBlank { "Unable to load AI conversation." }))
        }
    }

    suspend fun renameConversation(
        userId: Int,
        conversationId: String,
        title: String
    ): Result<AiConversationSummaryDto> = withContext(Dispatchers.IO) {
        val response = RetrofitClient.executeApiCall {
            it.renameAiConversation(RenameAiConversationRequest(userId = userId, conversationId = conversationId, title = title))
        }
        val dto = response.data
        if (response.success && dto != null) {
            Result.success(dto)
        } else {
            Result.failure(Exception(response.message.ifBlank { "Unable to rename conversation." }))
        }
    }

    suspend fun deleteConversation(
        userId: Int,
        conversationId: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val response = RetrofitClient.executeApiCall {
            it.deleteAiConversation(DeleteAiConversationRequest(userId = userId, conversationId = conversationId))
        }
        if (response.success) {
            Result.success(response.data?.deleted ?: true)
        } else {
            Result.failure(Exception(response.message.ifBlank { "Unable to delete conversation." }))
        }
    }
}
