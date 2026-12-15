package com.example.myapplication.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.myapplication.R
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.myapplication.data.AiConversationStore
import com.example.myapplication.data.StoredAiConversation
import com.example.myapplication.data.StoredAiMessage
import com.example.myapplication.data.network.repository.SessionManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.myapplication.data.AiChatRepository
import com.example.myapplication.data.AiModelOption
import com.example.myapplication.data.AiVerificationFocus
import com.example.myapplication.data.ChatHistoryMessage
import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.client.RetrofitClient
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val timestamp: String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    currentTheme: String = "Dark Cyan",
    onBackClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val palette = LocalAppPalette.current
    var inputText by remember { mutableStateOf("") }
    var isTyping by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var isDrawerOpen by remember { mutableStateOf(false) }
    var drawerSearchQuery by remember { mutableStateOf("") }
    var renamingConversation by remember { mutableStateOf<StoredAiConversation?>(null) }
    var renameDraftText by remember { mutableStateOf("") }
    var deletingConversation by remember { mutableStateOf<StoredAiConversation?>(null) }
    var isLoadingRemoteDetail by remember { mutableStateOf(false) }

    var currentModel by remember { mutableStateOf(AiChatRepository.selectedModel) }
    var currentFocus by remember { mutableStateOf(AiChatRepository.selectedFocus) }

    val sessionManager = remember { SessionManager(context) }
    val currentUserId = remember(sessionManager.currentUserId) { sessionManager.currentUserId }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var activeSendJob by remember { mutableStateOf<Job?>(null) }

    fun newConversationId(): String =
        "conv_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    var activeConversationId by remember { mutableStateOf(newConversationId()) }
    var activeConversationTitle by remember { mutableStateOf("New Chat") }
    val savedConversations = remember { mutableStateListOf<StoredAiConversation>() }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                text = "Hi! I'm TruthLens AI, your fact-checking assistant. How can I help you analyze a headline, verify a claim, or detect misinformation today?",
                isUser = false,
                timestamp = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            )
        )
    }

    fun refreshLocalConversationsList() {
        val loaded = AiConversationStore.loadConversations(context, currentUserId)
        savedConversations.clear()
        savedConversations.addAll(loaded)
    }

    fun populateMessagesFromStored(conv: StoredAiConversation) {
        messages.clear()
        if (conv.messages.isEmpty()) {
            messages.add(
                ChatMessage(
                    text = "Hi! I'm TruthLens AI, your fact-checking assistant. How can I help you verify claims in \"${conv.title}\"?",
                    isUser = false
                )
            )
        } else {
            conv.messages.forEach { m ->
                messages.add(
                    ChatMessage(
                        id = m.id,
                        text = m.text,
                        isUser = m.isUser,
                        isError = m.isError,
                        timestamp = m.timestamp.ifBlank { AiConversationStore.formatDisplayTime() }
                    )
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        AiChatRepository.loadPreferences(context)
        currentModel = AiChatRepository.selectedModel
        currentFocus = AiChatRepository.selectedFocus
    }

    LaunchedEffect(currentUserId) {
        if (!isPreview) {
            refreshLocalConversationsList()
            val savedActiveId = AiConversationStore.getActiveConversationId(context, currentUserId)
            val activeStored = savedActiveId?.let { AiConversationStore.loadConversation(context, currentUserId, it) }
            if (activeStored != null && activeStored.messages.isNotEmpty()) {
                activeConversationId = activeStored.id
                activeConversationTitle = activeStored.title
                populateMessagesFromStored(activeStored)
            }

            if (currentUserId > 0) {
                AiChatRepository.fetchConversations(currentUserId).onSuccess { remoteList ->
                    val merged = AiConversationStore.mergeRemoteSummaries(context, currentUserId, remoteList)
                    savedConversations.clear()
                    savedConversations.addAll(merged)

                    // If currently reopened active conversation had metadata synced without local turns, fetch full turns
                    val currentActive = savedConversations.firstOrNull { it.id == activeConversationId }
                    if (currentActive != null && currentActive.messages.isEmpty() && currentActive.remoteMessageCount > 0) {
                        AiChatRepository.fetchConversationDetail(currentUserId, currentActive.id).onSuccess { detail ->
                            val hydrated = AiConversationStore.applyRemoteDetail(context, currentUserId, detail)
                            if (activeConversationId == hydrated.id) {
                                activeConversationTitle = hydrated.title
                                populateMessagesFromStored(hydrated)
                            }
                            refreshLocalConversationsList()
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(isTyping) {
        if (isTyping) {
            elapsedSeconds = 0
            while (isTyping) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    val suggestedQuestions = listOf(
        "How do I spot fake news?",
        "Why was this claim flagged?",
        "How to verify health claims?",
        "How to detect AI generated content?"
    )

    fun startNewChat() {
        if (isTyping || activeSendJob?.isActive == true) {
            activeSendJob?.cancel()
            isTyping = false
        }
        activeConversationId = newConversationId()
        activeConversationTitle = "New Chat"
        AiConversationStore.setActiveConversationId(context, currentUserId, null)
        messages.clear()
        messages.add(
            ChatMessage(
                text = "Fresh conversation started. How can I help you today?",
                isUser = false
            )
        )
        isDrawerOpen = false
    }

    fun openConversation(conv: StoredAiConversation) {
        if (isTyping || activeSendJob?.isActive == true) {
            activeSendJob?.cancel()
            isTyping = false
        }
        val latestLocal = AiConversationStore.loadConversation(context, currentUserId, conv.id) ?: conv
        activeConversationId = latestLocal.id
        activeConversationTitle = latestLocal.title
        AiConversationStore.setActiveConversationId(context, currentUserId, latestLocal.id)
        populateMessagesFromStored(latestLocal)
        isDrawerOpen = false

        coroutineScope.launch {
            if (!isPreview && currentUserId > 0 && latestLocal.messages.isEmpty() && latestLocal.remoteMessageCount > 0) {
                isLoadingRemoteDetail = true
                AiChatRepository.fetchConversationDetail(currentUserId, latestLocal.id).onSuccess { detail ->
                    val hydrated = AiConversationStore.applyRemoteDetail(context, currentUserId, detail)
                    if (activeConversationId == hydrated.id) {
                        activeConversationTitle = hydrated.title
                        populateMessagesFromStored(hydrated)
                    }
                    refreshLocalConversationsList()
                }
                isLoadingRemoteDetail = false
            }
            listState.animateScrollToItem((4 + messages.size - 1).coerceAtLeast(0))
        }
    }

    fun sendMessage(msgText: String, clearConversationFirst: Boolean = false) {
        val trimmed = msgText.trim()
        if (trimmed.isEmpty() || isTyping || activeSendJob?.isActive == true) return

        if (clearConversationFirst) {
            messages.clear()
        }

        val targetConvId = activeConversationId
        val userMsg = ChatMessage(text = trimmed, isUser = true)
        messages.add(userMsg)
        inputText = ""
        isTyping = true

        // Immediately save user turn in isolated AI Assistant storage
        val storedAfterUser = AiConversationStore.appendTurn(
            context = context,
            userId = currentUserId,
            conversationId = targetConvId,
            message = StoredAiMessage(
                id = userMsg.id,
                text = userMsg.text,
                isUser = true,
                isError = false,
                timestamp = userMsg.timestamp
            )
        )
        activeConversationTitle = storedAfterUser.title
        AiConversationStore.setActiveConversationId(context, currentUserId, targetConvId)
        refreshLocalConversationsList()

        val assistantMsgId = UUID.randomUUID().toString()

        activeSendJob = coroutineScope.launch {
            try {
                listState.animateScrollToItem((4 + messages.size - 1).coerceAtLeast(0))

                // Pass previous conversation turns ONLY from this conversation excluding the current prompt
                val history = messages
                    .dropLast(1)
                    .filter { !it.isError }
                    .map { ChatHistoryMessage(it.text, it.isUser) }

                val chatUserId = currentUserId.takeIf { it > 0 }
                val responseText = AiChatRepository.fetchAiResponse(
                    history = history,
                    userMessage = trimmed,
                    userId = chatUserId,
                    conversationId = targetConvId,
                    conversationTitle = activeConversationTitle,
                    userMsgId = userMsg.id,
                    assistantMsgId = assistantMsgId,
                    userTimestamp = userMsg.timestamp
                )
                val isErrorResponse = responseText.startsWith("⚠️") || responseText.startsWith("Could not establish")
                val assistantMsg = ChatMessage(
                    id = assistantMsgId,
                    text = responseText,
                    isUser = false,
                    isError = isErrorResponse
                )

                if (activeConversationId == targetConvId) {
                    messages.add(assistantMsg)
                }

                AiConversationStore.appendTurn(
                    context = context,
                    userId = currentUserId,
                    conversationId = targetConvId,
                    message = StoredAiMessage(
                        id = assistantMsg.id,
                        text = assistantMsg.text,
                        isUser = false,
                        isError = isErrorResponse,
                        timestamp = assistantMsg.timestamp
                    )
                )
                refreshLocalConversationsList()
                isTyping = false

                if (activeConversationId == targetConvId) {
                    listState.animateScrollToItem((4 + messages.size - 1).coerceAtLeast(0))
                }
            } finally {
                isTyping = false
            }
        }
    }

    if (isDrawerOpen) {
        BackHandler { isDrawerOpen = false }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = palette.bgColors
                )
            )
    ) {
        // Ambient background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.width * 0.6f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(36.dp)) }

                // 1. Top Header Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceBtn,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { onBackClick() }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawBackArrowIcon(color = palette.textPrimary, strokeWidth = 3.5f)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Image(
                                painter = painterResource(id = R.drawable.ic_cute_robot_avatar),
                                contentDescription = "TruthLens AI Assistant Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, palette.accent, CircleShape)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TruthLens AI",
                                    color = palette.textPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(HighTrustGreen, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (activeConversationTitle != "New Chat") {
                                            activeConversationTitle
                                        } else {
                                            "Online • ${currentModel.displayName}"
                                        },
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Top-Right Corner Controls: AI Chat History Menu, New Chat, & AI Config
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            // ChatGPT-style Conversation History / Menu Icon
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = palette.surfaceBtn,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable {
                                        refreshLocalConversationsList()
                                        isDrawerOpen = true
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val w = size.width
                                        val h = size.height
                                        val sw = 2.6.dp.toPx()
                                        drawLine(palette.textPrimary, Offset(0f, h * 0.2f), Offset(w, h * 0.2f), strokeWidth = sw, cap = StrokeCap.Round)
                                        drawLine(palette.textPrimary, Offset(0f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
                                        drawLine(palette.textPrimary, Offset(0f, h * 0.8f), Offset(w * 0.92f, h * 0.8f), strokeWidth = sw, cap = StrokeCap.Round)
                                    }
                                }
                            }

                            // Start New Chat Icon
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = palette.surfaceBtn,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { startNewChat() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "✚",
                                        color = palette.accent,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // AI Config Settings Button
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = palette.surfaceBtn,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { showConfigDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "⚙️", fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                // 2. AI Assistant Welcome Banner Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0xFF00E5FF), Color(0xFF0F766E))
                                        )
                                    )
                            ) {
                                Text(text = "✨", fontSize = 20.sp)
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "TruthLens Verification Assistant",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Powered by TruthLens Local Qwen 2.5 1.5B SLM & live evidence synthesis.",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // 3. Suggested Questions Chips
                item {
                    Column {
                        Text(
                            text = "SUGGESTED QUESTIONS",
                            color = palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            suggestedQuestions.forEach { question ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.cardBg,
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier.clickable(enabled = !isTyping) { sendMessage(question) }
                                ) {
                                    Text(
                                        text = question,
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Chat Messages List
                if (isLoadingRemoteDetail) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Loading conversation...",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { message ->
                    ChatMessageBubble(message = message)
                }

                // 5. Typing / Loading Indicator
                item {
                    AnimatedVisibility(
                        visible = isTyping,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_cute_robot_avatar),
                                contentDescription = "TruthLens AI Robot Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, palette.accent, CircleShape)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = palette.accentSecondary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (elapsedSeconds > 0) {
                                            "TruthLens AI is generating answer (${elapsedSeconds}s)..."
                                        } else {
                                            "TruthLens AI is thinking..."
                                        },
                                        color = palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }

            // 6. Disclaimer & Input Bar Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "AI generated information may be inaccurate. Verify important claims using reliable sources.",
                    color = Color(0xFF64748B),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = "Ask anything about news or fact-checking...",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp
                            )
                        },
                        singleLine = false,
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() && !isTyping) {
                                    sendMessage(inputText)
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedContainerColor = palette.cardBg,
                            unfocusedContainerColor = palette.cardBg,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = CircleShape,
                        color = if (inputText.isNotBlank() && !isTyping) palette.accentSecondary else palette.surfaceBtn,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(enabled = inputText.isNotBlank() && !isTyping) {
                                sendMessage(inputText)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "➤",
                                color = if (inputText.isNotBlank() && !isTyping) palette.onAccent else palette.textSecondary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Fixed 5-Item Bottom Navigation Bar (AI Assistant Active - Index 2)
            TruthLensBottomNavBar(
                selectedTabIndex = 2,
                onTabSelected = onTabSelected
            )
        }

        // ChatGPT-style Conversations Side Drawer (inside AI Assistant only)
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isDrawerOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                color = palette.bgColors.first(),
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 360.dp)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Consume backdrop clicks inside drawer */ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 42.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "AI Conversations",
                                color = palette.textPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Saved privately in TruthLens AI",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { isDrawerOpen = false }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "✕",
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Prominent "+ New Chat" Button
                    Button(
                        onClick = { startNewChat() },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = "✚  New Chat",
                            color = palette.onAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (savedConversations.size > 3) {
                        OutlinedTextField(
                            value = drawerSearchQuery,
                            onValueChange = { drawerSearchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search conversations...",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.cardBorder,
                                focusedContainerColor = palette.inputBg,
                                unfocusedContainerColor = palette.inputBg,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    val visibleConversations = savedConversations.filter { conv ->
                        val q = drawerSearchQuery.trim()
                        q.isEmpty() || conv.title.contains(q, ignoreCase = true) ||
                            conv.lastPreview.contains(q, ignoreCase = true)
                    }

                    if (visibleConversations.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = "💬", fontSize = 28.sp)
                                Text(
                                    text = if (savedConversations.isEmpty()) "No saved conversations yet" else "No matching chats",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Start asking TruthLens AI and each chat will be saved automatically here.",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visibleConversations, key = { it.id }) { conv ->
                                val isActive = conv.id == activeConversationId
                                val msgCount = maxOf(conv.messages.size, conv.remoteMessageCount)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) palette.accent.copy(alpha = 0.14f) else palette.cardBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) palette.accent else palette.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openConversation(conv) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = conv.title,
                                                color = palette.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (conv.lastPreview.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = conv.lastPreview,
                                                    color = palette.textSecondary,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "${AiConversationStore.formatConversationDate(conv.updatedAt)} • $msgCount msgs",
                                                color = if (isActive) palette.accent else palette.textSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = CircleShape,
                                                color = palette.surfaceBtn,
                                                border = BorderStroke(1.dp, palette.cardBorder),
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clickable {
                                                        renameDraftText = conv.title
                                                        renamingConversation = conv
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(text = "✏️", fontSize = 12.sp)
                                                }
                                            }

                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0x1FF87171),
                                                border = BorderStroke(1.dp, Color(0x4DF87171)),
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clickable { deletingConversation = conv }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(text = "🗑️", fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "AI conversations are separate from Scan History.",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Rename Conversation Dialog
    renamingConversation?.let { targetConv ->
        AlertDialog(
            onDismissRequest = { renamingConversation = null },
            title = {
                Text(
                    text = "Rename Conversation",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                OutlinedTextField(
                    value = renameDraftText,
                    onValueChange = { if (it.length <= 120) renameDraftText = it },
                    placeholder = { Text("Conversation title", color = palette.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedContainerColor = palette.inputBg,
                        unfocusedContainerColor = palette.inputBg,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameDraftText.trim()
                        if (trimmed.isEmpty()) {
                            Toast.makeText(context, "Title cannot be empty.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val updated = AiConversationStore.renameConversation(context, currentUserId, targetConv.id, trimmed)
                        if (updated != null && activeConversationId == updated.id) {
                            activeConversationTitle = updated.title
                        }
                        refreshLocalConversationsList()
                        renamingConversation = null
                        if (!isPreview && currentUserId > 0) {
                            coroutineScope.launch {
                                AiChatRepository.renameConversation(currentUserId, targetConv.id, trimmed)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Save", color = palette.onAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { renamingConversation = null },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceBtn)
                ) {
                    Text("Cancel", color = palette.textPrimary)
                }
            },
            containerColor = palette.cardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Delete Conversation Confirmation Dialog
    deletingConversation?.let { targetConv ->
        AlertDialog(
            onDismissRequest = { deletingConversation = null },
            title = {
                Text(
                    text = "Delete Conversation?",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "\"${targetConv.title}\" will be permanently deleted from your AI Assistant conversations. Your main Scan History will not be affected.",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val removedId = targetConv.id
                        AiConversationStore.deleteConversation(context, currentUserId, removedId)
                        refreshLocalConversationsList()
                        deletingConversation = null
                        if (activeConversationId == removedId) {
                            startNewChat()
                        }
                        if (!isPreview && currentUserId > 0) {
                            coroutineScope.launch {
                                AiChatRepository.deleteConversation(currentUserId, removedId)
                            }
                        }
                        Toast.makeText(context, "Conversation deleted.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LowTrustRed)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { deletingConversation = null },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceBtn)
                ) {
                    Text("Cancel", color = palette.textPrimary)
                }
            },
            containerColor = palette.cardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // AI Config Dialog
    if (showConfigDialog) {
        AiConfigDialog(
            onDismiss = { showConfigDialog = false },
            onConfigUpdated = { newModel, newFocus ->
                currentModel = newModel
                currentFocus = newFocus
            }
        )
    }
}

/**
 * Lightweight, formatted Markdown text parser for structured AI responses.
 * Highlights headings, bullet points, and bold tokens cleanly in Compose.
 */
fun formatMarkdownText(
    rawText: String,
    boldColor: Color = Color.White,
    accentColor: Color = CyanAccent,
    secondaryAccent: Color = TealBright
): AnnotatedString {
    return buildAnnotatedString {
        val lines = rawText.lines()
        lines.forEachIndexed { index, line ->
            val trimmedLine = line.trim()
            when {
                trimmedLine.startsWith("### ") -> {
                    val headerText = trimmedLine.removePrefix("### ").trim()
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor, fontSize = 14.sp)) {
                        append(headerText)
                    }
                }
                trimmedLine.startsWith("## ") -> {
                    val headerText = trimmedLine.removePrefix("## ").trim()
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = accentColor, fontSize = 15.sp)) {
                        append(headerText)
                    }
                }
                trimmedLine.startsWith("# ") -> {
                    val headerText = trimmedLine.removePrefix("# ").trim()
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = boldColor, fontSize = 16.sp)) {
                        append(headerText)
                    }
                }
                trimmedLine.startsWith("* ") || trimmedLine.startsWith("- ") -> {
                    val bulletBody = trimmedLine.substring(2)
                    withStyle(SpanStyle(color = secondaryAccent, fontWeight = FontWeight.Bold)) {
                        append("• ")
                    }
                    appendFormattedSpans(bulletBody, boldColor = boldColor, accentColor = accentColor)
                }
                trimmedLine.startsWith("---") -> {
                    withStyle(SpanStyle(color = boldColor.copy(alpha = 0.25f))) {
                        append("────────────────────")
                    }
                }
                else -> {
                    appendFormattedSpans(line, boldColor = boldColor, accentColor = accentColor)
                }
            }
            if (index < lines.size - 1) {
                append("\n")
            }
        }
    }
}

private fun AnnotatedString.Builder.appendFormattedSpans(
    text: String,
    boldColor: Color = Color.White,
    accentColor: Color = CyanAccent
) {
    val boldTokens = text.split("**")
    boldTokens.forEachIndexed { i, token ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                append(token)
            }
        } else {
            val codeTokens = token.split("`")
            codeTokens.forEachIndexed { j, codeToken ->
                if (j % 2 == 1) {
                    withStyle(SpanStyle(color = accentColor, background = accentColor.copy(alpha = 0.14f))) {
                        append(codeToken)
                    }
                } else {
                    append(codeToken)
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(message: ChatMessage) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        if (message.isUser) {
            // User Message Bubble (Gradient Right-Aligned)
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp),
                color = Color.Unspecified,
                border = BorderStroke(1.dp, Color(0x665EEAD4)),
                modifier = Modifier.fillMaxWidth(0.82f)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = message.text,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = message.timestamp,
                            color = Color(0xCCFFFFFF),
                            fontSize = 9.sp,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        } else {
            // AI Response Message Bubble (Left-Aligned with Avatar)
            val bubbleBorderColor = if (message.isError) Color(0xFFEF4444) else palette.accent.copy(alpha = 0.35f)
            val avatarBgColor = if (message.isError) Color(0x33EF4444) else palette.cardBg
            val avatarBorderColor = if (message.isError) Color(0xFFEF4444) else palette.accent

            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(0.95f)
            ) {
                if (message.isError) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(avatarBgColor)
                            .border(1.dp, avatarBorderColor, CircleShape)
                    ) {
                        Text(text = "⚠️", fontSize = 14.sp)
                    }
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cute_robot_avatar),
                        contentDescription = "TruthLens AI Robot Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, avatarBorderColor, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
                    color = palette.cardBg,
                    border = BorderStroke(1.dp, bubbleBorderColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = formatMarkdownText(
                                rawText = message.text,
                                boldColor = palette.textPrimary,
                                accentColor = palette.accent,
                                secondaryAccent = palette.accentSecondary
                            ),
                            color = if (message.isError) LowTrustRed else palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message.timestamp,
                                color = palette.textSecondary,
                                fontSize = 9.sp
                            )
                            if (message.isError) {
                                Text(
                                    text = "Connection / System Alert",
                                    color = Color(0xFFF87171),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiConfigDialog(
    onDismiss: () -> Unit,
    onConfigUpdated: (AiModelOption, AiVerificationFocus) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var selectedModel by remember { mutableStateOf(AiChatRepository.selectedModel) }
    var selectedFocus by remember { mutableStateOf(AiChatRepository.selectedFocus) }
    var serverUrlText by remember { mutableStateOf(NetworkConfig.currentBaseUrl) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.dp, CyanAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Text(
                    text = "⚙️ AI Model Configuration",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = "TruthLens fact-checking is powered by server-side AI reasoning. Choose your preferred AI model engine and verification focus below.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                // Select AI Model
                Text(
                    text = "SELECT AI MODEL",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiModelOption.entries.forEach { option ->
                        val isSelected = selectedModel == option
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) Color(0x3300E5FF) else Color(0x1F1E293B),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) CyanAccent else Color(0x33FFFFFF)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedModel = option }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = option.displayName,
                                            color = if (isSelected) CyanAccent else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) TealBright else Color(0x3394A3B8)
                                        ) {
                                            Text(
                                                text = option.badge,
                                                color = if (isSelected) DarkNavyStart else Color(0xFFCBD5E1),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = option.description,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp
                                    )
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(TealBright, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "✓",
                                            color = DarkNavyStart,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Fact-Checking Verification Focus
                Text(
                    text = "VERIFICATION FOCUS",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AiVerificationFocus.entries.forEach { focus ->
                        val isFocusSelected = selectedFocus == focus
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isFocusSelected) TealBright else Color(0x1F1E293B),
                            border = BorderStroke(
                                1.dp,
                                if (isFocusSelected) TealBright else Color(0x33FFFFFF)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedFocus = focus }
                        ) {
                            Text(
                                text = focus.title,
                                color = if (isFocusSelected) DarkNavyStart else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // Backend Server Connection & Address Switcher
                Text(
                    text = "BACKEND SERVER CONNECTION",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                OutlinedTextField(
                    value = serverUrlText,
                    onValueChange = { serverUrlText = it },
                    label = { Text("Server Base URL", fontSize = 11.sp, color = Color(0xFF94A3B8)) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = Color(0x40FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val lanHost = NetworkConfig.getHostLabel(NetworkConfig.DEFAULT_LAN_BASE_URL)
                    val isUsb = serverUrlText.contains("127.0.0.1")
                    val isLan = serverUrlText.contains(lanHost)

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUsb) Color(0x3300E5FF) else Color(0x1F1E293B),
                        border = BorderStroke(1.dp, if (isUsb) CyanAccent else Color(0x33FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                serverUrlText = NetworkConfig.DEFAULT_USB_BASE_URL
                            }
                    ) {
                        Text(
                            text = "🔌 USB\n(127.0.0.1)",
                            color = if (isUsb) CyanAccent else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isLan) Color(0x3300E5FF) else Color(0x1F1E293B),
                        border = BorderStroke(1.dp, if (isLan) CyanAccent else Color(0x33FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                serverUrlText = NetworkConfig.DEFAULT_LAN_BASE_URL
                            }
                    ) {
                        Text(
                            text = "📶 Wi-Fi LAN\n($lanHost)",
                            color = if (isLan) CyanAccent else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                // Security & Server Status Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x1A00E5FF),
                    border = BorderStroke(1.dp, Color(0x3300E5FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🛡️", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Zero Client-Side Key Exposure",
                                color = CyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "API keys are safely held on your PHP backend server (config/ai_config.php). Your Android client never exposes secret credentials.",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Active Server: " + serverUrlText.trimEnd('/') + "/ai_chat.php",
                            color = Color(0xFF64748B),
                            fontSize = 9.sp
                        )
                    }
                }

                // Action Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            if (serverUrlText.isNotBlank() && !com.example.myapplication.data.network.client.NetworkConfig.isValidBackendUrl(serverUrlText)) {
                                android.widget.Toast.makeText(
                                    context,
                                    "Invalid server URL. Please enter a valid http:// or https:// address.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            AiChatRepository.savePreferences(context, selectedModel, selectedFocus, serverUrlText)
                            onConfigUpdated(selectedModel, selectedFocus)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Config", color = DarkNavyStart, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x261E293B),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDismiss() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text("Cancel", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChatScreenPreview() {
    ChatScreen()
}
