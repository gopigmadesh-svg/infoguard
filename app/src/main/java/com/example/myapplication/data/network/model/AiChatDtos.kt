package com.example.myapplication.data.network.model

import com.google.gson.annotations.SerializedName

/**
 * Request payload sent to TruthLens PHP backend ai_chat.php
 */
data class AiChatRequest(
    @SerializedName("prompt")
    val prompt: String,

    @SerializedName("history")
    val history: List<AiChatHistoryItem> = emptyList(),

    @SerializedName("provider")
    val provider: String? = "local_slm",

    @SerializedName("model")
    val model: String? = "qwen-2.5-1.5b-instruct",

    @SerializedName("user_id")
    val userId: Int? = null,

    @SerializedName("conversation_id")
    val conversationId: String? = null,

    @SerializedName("conversation_title")
    val conversationTitle: String? = null,

    @SerializedName("user_msg_id")
    val userMsgId: String? = null,

    @SerializedName("assistant_msg_id")
    val assistantMsgId: String? = null,

    @SerializedName("user_timestamp")
    val userTimestamp: String? = null
)

/**
 * Context history item representing previous turns in the chat
 */
data class AiChatHistoryItem(
    @SerializedName("role")
    val role: String, // "user" or "model" / "assistant"

    @SerializedName("text")
    val text: String
)

/**
 * Detailed metadata payload returned inside ApiResponse.data
 */
data class AiChatResponseData(
    @SerializedName("reply")
    val reply: String,

    @SerializedName("provider")
    val provider: String? = null,

    @SerializedName("model")
    val model: String? = null,

    @SerializedName("is_live_model")
    val isLiveModel: Boolean = false,

    @SerializedName("response_time_sec")
    val responseTimeSec: Double? = null,

    @SerializedName("conversation_id")
    val conversationId: String? = null,

    @SerializedName("conversation_title")
    val conversationTitle: String? = null
)

data class AiConversationSummaryDto(
    @SerializedName("id")
    val id: String,

    @SerializedName("title")
    val title: String,

    @SerializedName("is_custom_title")
    val isCustomTitle: Boolean = false,

    @SerializedName("message_count")
    val messageCount: Int = 0,

    @SerializedName("last_message_preview")
    val lastMessagePreview: String? = null,

    @SerializedName("created_at")
    val createdAt: String? = null,

    @SerializedName("updated_at")
    val updatedAt: String? = null
)

data class AiConversationMessageDto(
    @SerializedName("id")
    val id: String,

    @SerializedName("text")
    val text: String,

    @SerializedName("is_user")
    val isUser: Boolean,

    @SerializedName("is_error")
    val isError: Boolean = false,

    @SerializedName("timestamp")
    val timestamp: String? = null
)

data class AiConversationDetailDto(
    @SerializedName("id")
    val id: String,

    @SerializedName("title")
    val title: String,

    @SerializedName("is_custom_title")
    val isCustomTitle: Boolean = false,

    @SerializedName("created_at")
    val createdAt: String? = null,

    @SerializedName("updated_at")
    val updatedAt: String? = null,

    @SerializedName("messages")
    val messages: List<AiConversationMessageDto> = emptyList()
)

data class RenameAiConversationRequest(
    @SerializedName("user_id")
    val userId: Int,

    @SerializedName("conversation_id")
    val conversationId: String,

    @SerializedName("title")
    val title: String
)

data class DeleteAiConversationRequest(
    @SerializedName("user_id")
    val userId: Int,

    @SerializedName("conversation_id")
    val conversationId: String
)

data class DeleteAiConversationResultDto(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("deleted")
    val deleted: Boolean = false
)

/**
 * Direct response structure from ai_chat.php supporting both root 'reply' and nested 'data'
 */
data class AiChatDirectResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("reply")
    val reply: String? = null,

    @SerializedName("data")
    val data: AiChatResponseData? = null,

    @SerializedName("timestamp")
    val timestamp: String? = null
)
