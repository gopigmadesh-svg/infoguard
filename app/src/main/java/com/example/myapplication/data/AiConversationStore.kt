package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.data.network.model.AiConversationDetailDto
import com.example.myapplication.data.network.model.AiConversationSummaryDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class StoredAiMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val timestamp: String = ""
)

data class StoredAiConversation(
    val id: String = "conv_${UUID.randomUUID().toString().replace("-", "").take(16)}",
    val title: String = "New Chat",
    val isCustomTitle: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastPreview: String = "",
    val remoteMessageCount: Int = 0,
    val messages: List<StoredAiMessage> = emptyList()
)

interface AiKeyValueBacking {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class InMemoryAiBacking : AiKeyValueBacking {
    private val map = mutableMapOf<String, String>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) {
        map[key] = value
    }
    override fun remove(key: String) {
        map.remove(key)
    }
}

private class SharedPrefsAiBacking(private val prefs: SharedPreferences) : AiKeyValueBacking {
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

/**
 * Pure, testable conversation storage manager completely isolated from Scan History.
 */
class AiConversationManager(private val backing: AiKeyValueBacking) {
    private val gson = Gson()
    private val listType = object : TypeToken<List<StoredAiConversation>>() {}.type

    private fun userKey(userId: Int): String = if (userId > 0) "user_$userId" else "guest"
    private fun listPrefKey(userId: Int): String = "ai_convos_${userKey(userId)}"
    private fun activePrefKey(userId: Int): String = "ai_active_convo_${userKey(userId)}"

    @Synchronized
    fun loadConversations(userId: Int): List<StoredAiConversation> {
        val raw = backing.getString(listPrefKey(userId)) ?: return emptyList()
        return try {
            val parsed: List<StoredAiConversation>? = gson.fromJson(raw, listType)
            (parsed ?: emptyList()).sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun saveConversations(userId: Int, list: List<StoredAiConversation>) {
        val trimmed = list
            .sortedByDescending { it.updatedAt }
            .take(60)
        backing.putString(listPrefKey(userId), gson.toJson(trimmed))
    }

    @Synchronized
    fun loadConversation(userId: Int, conversationId: String): StoredAiConversation? {
        return loadConversations(userId).firstOrNull { it.id == conversationId }
    }

    @Synchronized
    fun upsertConversation(userId: Int, conversation: StoredAiConversation): StoredAiConversation {
        val list = loadConversations(userId).toMutableList()
        val idx = list.indexOfFirst { it.id == conversation.id }
        val nonEmptyPreview = conversation.messages.lastOrNull()?.text
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.let { if (it.length > 96) it.take(93).trimEnd() + "..." else it }
            ?: conversation.lastPreview

        val cleanTitle = if (!conversation.isCustomTitle &&
            (conversation.title.isBlank() || conversation.title == "New Chat")
        ) {
            val firstUser = conversation.messages.firstOrNull { it.isUser }?.text
            if (!firstUser.isNullOrBlank()) deriveTitle(firstUser) else "New Chat"
        } else {
            conversation.title
        }

        val updated = conversation.copy(
            title = cleanTitle,
            lastPreview = nonEmptyPreview,
            remoteMessageCount = maxOf(conversation.remoteMessageCount, conversation.messages.size)
        )

        if (idx >= 0) {
            list[idx] = updated
        } else {
            list.add(0, updated)
        }
        saveConversations(userId, list)
        return updated
    }

    @Synchronized
    fun appendTurn(
        userId: Int,
        conversationId: String,
        message: StoredAiMessage
    ): StoredAiConversation {
        val existing = loadConversation(userId, conversationId)
        val now = System.currentTimeMillis()
        val base = existing ?: StoredAiConversation(
            id = conversationId,
            title = if (message.isUser) deriveTitle(message.text) else "New Chat",
            createdAt = now,
            updatedAt = now,
            messages = emptyList()
        )
        val updatedMessages = base.messages.toMutableList()
        val existingMsgIdx = updatedMessages.indexOfFirst { it.id == message.id }
        if (existingMsgIdx >= 0) {
            updatedMessages[existingMsgIdx] = message
        } else {
            updatedMessages.add(message)
        }
        val next = base.copy(
            updatedAt = now,
            messages = updatedMessages
        )
        return upsertConversation(userId, next)
    }

    @Synchronized
    fun renameConversation(userId: Int, conversationId: String, newTitle: String): StoredAiConversation? {
        val clean = newTitle.replace(Regex("\\s+"), " ").trim().take(120)
        if (clean.isEmpty()) return null
        val existing = loadConversation(userId, conversationId) ?: return null
        val updated = existing.copy(
            title = clean,
            isCustomTitle = true,
            updatedAt = System.currentTimeMillis()
        )
        return upsertConversation(userId, updated)
    }

    @Synchronized
    fun deleteConversation(userId: Int, conversationId: String): Boolean {
        val list = loadConversations(userId).toMutableList()
        val removed = list.removeAll { it.id == conversationId }
        if (removed) {
            saveConversations(userId, list)
            if (getActiveConversationId(userId) == conversationId) {
                backing.remove(activePrefKey(userId))
            }
        }
        return removed
    }

    @Synchronized
    fun getActiveConversationId(userId: Int): String? =
        backing.getString(activePrefKey(userId))?.takeIf { it.isNotBlank() }

    @Synchronized
    fun setActiveConversationId(userId: Int, conversationId: String?) {
        if (conversationId.isNullOrBlank()) {
            backing.remove(activePrefKey(userId))
        } else {
            backing.putString(activePrefKey(userId), conversationId)
        }
    }

    @Synchronized
    fun mergeRemoteSummaries(
        userId: Int,
        summaries: List<AiConversationSummaryDto>
    ): List<StoredAiConversation> {
        val localMap = loadConversations(userId).associateBy { it.id }.toMutableMap()
        val merged = mutableListOf<StoredAiConversation>()

        for (remote in summaries) {
            val existing = localMap.remove(remote.id)
            val remoteTs = parseServerTimestamp(remote.updatedAt)
            val createdTs = parseServerTimestamp(remote.createdAt)
            if (existing != null) {
                val keepTitle = if (existing.isCustomTitle && !remote.isCustomTitle) {
                    existing.title
                } else {
                    remote.title.ifBlank { existing.title }
                }
                merged.add(
                    existing.copy(
                        title = keepTitle,
                        isCustomTitle = existing.isCustomTitle || remote.isCustomTitle,
                        updatedAt = maxOf(existing.updatedAt, remoteTs),
                        remoteMessageCount = maxOf(remote.messageCount, existing.messages.size),
                        lastPreview = remote.lastMessagePreview?.ifBlank { null } ?: existing.lastPreview
                    )
                )
            } else {
                merged.add(
                    StoredAiConversation(
                        id = remote.id,
                        title = remote.title.ifBlank { "AI Conversation" },
                        isCustomTitle = remote.isCustomTitle,
                        createdAt = createdTs,
                        updatedAt = remoteTs,
                        lastPreview = remote.lastMessagePreview.orEmpty(),
                        remoteMessageCount = remote.messageCount,
                        messages = emptyList()
                    )
                )
            }
        }

        // Keep locally unsynced conversations intact
        merged.addAll(localMap.values)
        val sorted = merged.sortedByDescending { it.updatedAt }
        saveConversations(userId, sorted)
        return sorted
    }

    @Synchronized
    fun applyRemoteDetail(userId: Int, detail: AiConversationDetailDto): StoredAiConversation {
        val existing = loadConversation(userId, detail.id)
        val remoteMsgs = detail.messages.map { m ->
            StoredAiMessage(
                id = m.id,
                text = m.text,
                isUser = m.isUser,
                isError = m.isError,
                timestamp = m.timestamp ?: ""
            )
        }
        val base = existing ?: StoredAiConversation(
            id = detail.id,
            title = detail.title.ifBlank { "AI Conversation" },
            isCustomTitle = detail.isCustomTitle,
            createdAt = parseServerTimestamp(detail.createdAt),
            updatedAt = parseServerTimestamp(detail.updatedAt)
        )
        val resolvedMessages = if (remoteMsgs.size >= base.messages.size) remoteMsgs else base.messages
        val updated = base.copy(
            title = detail.title.ifBlank { base.title },
            isCustomTitle = detail.isCustomTitle || base.isCustomTitle,
            updatedAt = maxOf(base.updatedAt, parseServerTimestamp(detail.updatedAt)),
            remoteMessageCount = maxOf(resolvedMessages.size, detail.messages.size),
            messages = resolvedMessages
        )
        return upsertConversation(userId, updated)
    }

    companion object {
        fun deriveTitle(firstPrompt: String): String {
            val cleaned = firstPrompt
                .replace(Regex("^\\[Focus:\\s*[^\\]]+\\]\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.isEmpty()) return "New Chat"
            return if (cleaned.length > 52) cleaned.take(49).trimEnd() + "..." else cleaned
        }

        private fun parseServerTimestamp(raw: String?): Long {
            if (raw.isNullOrBlank()) return System.currentTimeMillis()
            return try {
                val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                fmt.parse(raw.trim())?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
    }
}

/**
 * Singleton Android wrapper storing AI Assistant conversations in dedicated SharedPreferences
 * (`truthlens_ai_conversations`), completely separated from Scan History.
 */
object AiConversationStore {
    private const val PREFS_NAME = "truthlens_ai_conversations"

    @Volatile
    private var cachedManager: AiConversationManager? = null

    private fun manager(context: Context): AiConversationManager {
        return cachedManager ?: synchronized(this) {
            cachedManager ?: AiConversationManager(
                SharedPrefsAiBacking(
                    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                )
            ).also { cachedManager = it }
        }
    }

    fun loadConversations(context: Context, userId: Int): List<StoredAiConversation> =
        manager(context).loadConversations(userId)

    fun loadConversation(context: Context, userId: Int, conversationId: String): StoredAiConversation? =
        manager(context).loadConversation(userId, conversationId)

    fun appendTurn(context: Context, userId: Int, conversationId: String, message: StoredAiMessage): StoredAiConversation =
        manager(context).appendTurn(userId, conversationId, message)

    fun renameConversation(context: Context, userId: Int, conversationId: String, newTitle: String): StoredAiConversation? =
        manager(context).renameConversation(userId, conversationId, newTitle)

    fun deleteConversation(context: Context, userId: Int, conversationId: String): Boolean =
        manager(context).deleteConversation(userId, conversationId)

    fun getActiveConversationId(context: Context, userId: Int): String? =
        manager(context).getActiveConversationId(userId)

    fun setActiveConversationId(context: Context, userId: Int, conversationId: String?) =
        manager(context).setActiveConversationId(userId, conversationId)

    fun mergeRemoteSummaries(context: Context, userId: Int, summaries: List<AiConversationSummaryDto>): List<StoredAiConversation> =
        manager(context).mergeRemoteSummaries(userId, summaries)

    fun applyRemoteDetail(context: Context, userId: Int, detail: AiConversationDetailDto): StoredAiConversation =
        manager(context).applyRemoteDetail(userId, detail)

    fun formatDisplayTime(date: Date = Date()): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)

    fun formatConversationDate(epochMs: Long): String {
        val now = System.currentTimeMillis()
        val diffMin = ((now - epochMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1 -> "Just now"
            diffMin < 60 -> "${diffMin}m ago"
            diffMin < 24 * 60 -> "${diffMin / 60}h ago"
            else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(epochMs))
        }
    }
}
