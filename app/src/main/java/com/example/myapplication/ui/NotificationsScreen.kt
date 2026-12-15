package com.example.myapplication.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.notifications.AppNotificationRecord
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.LocalAppPalette

data class NotificationItem(
    val id: String = "",
    val title: String,
    val subtitle: String,
    val timeAgo: String,
    val iconEmoji: String,
    val iconBgColor: Color,
    val isUnread: Boolean
)

private fun AppNotificationRecord.toUiItem(): NotificationItem {
    val (emoji, bg) = when (category) {
        "security" -> "🔐" to Color(0x26EF4444)
        "reminder" -> "⏱️" to Color(0x26F59E0B)
        "summary" -> "📊" to Color(0x2600E5FF)
        else -> "✓" to Color(0x2610B981)
    }
    return NotificationItem(
        id = id,
        title = title,
        subtitle = subtitle,
        timeAgo = TruthLensNotificationHelper.formatRelativeTime(timestampMillis),
        iconEmoji = emoji,
        iconBgColor = bg,
        isUnread = isUnread
    )
}

@Composable
fun NotificationsScreen(
    onBackClick: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val sessionManager = remember { SessionManager(context) }
    val palette = LocalAppPalette.current

    var selectedFilterTab by remember { mutableIntStateOf(0) }
    var notificationsEnabled by remember { mutableStateOf(sessionManager.pushNotificationsEnabled) }
    var hasSystemPerm by remember {
        mutableStateOf(
            if (isPreview) true else TruthLensNotificationHelper.canPostSystemNotifications(context)
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSystemPerm = granted && TruthLensNotificationHelper.canPostSystemNotifications(context)
        if (granted) {
            notificationsEnabled = true
            sessionManager.pushNotificationsEnabled = true
            TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
            Toast.makeText(context, "Notifications enabled", Toast.LENGTH_SHORT).show()
        }
    }

    val notifications = remember { mutableStateListOf<NotificationItem>() }

    fun reloadFeed() {
        val loaded = if (isPreview) {
            listOf(
                NotificationItem(
                    id = "p1",
                    title = "Fact-Check Complete",
                    subtitle = "Your submitted claim has been analyzed.",
                    timeAgo = "5 min ago",
                    iconEmoji = "✓",
                    iconBgColor = Color(0x2610B981),
                    isUnread = true
                )
            )
        } else {
            TruthLensNotificationHelper.loadNotificationFeed(sessionManager).map { it.toUiItem() }
        }
        notifications.clear()
        notifications.addAll(loaded)
    }

    LaunchedEffect(Unit) {
        reloadFeed()
    }

    val unreadCount = notifications.count { it.isUnread }

    val filteredList = if (selectedFilterTab == 1) {
        notifications.filter { it.isUnread }
    } else {
        notifications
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
                    center = Offset(size.width * 0.15f, size.height * 0.15f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.15f),
                radius = size.width * 0.6f
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(12.dp)) }

            // 1. Top Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(42.dp)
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

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Notifications",
                                color = palette.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (unreadCount > 0) "$unreadCount new update${if (unreadCount == 1) "" else "s"}" else "All caught up",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Mark All Read Button
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceBtn,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(42.dp)
                            .clickable {
                                if (!isPreview) {
                                    TruthLensNotificationHelper.markAllNotificationsRead(sessionManager)
                                    reloadFeed()
                                }
                                Toast.makeText(context, "All notifications marked read", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(text = "🧹", fontSize = 16.sp)
                        }
                    }
                }
            }

            if (!notificationsEnabled || !hasSystemPerm) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!notificationsEnabled) "Notifications Paused" else "Android Permission Required",
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (!notificationsEnabled)
                                        "Push notifications are turned off in Settings."
                                    else
                                        "Grant notification permission to see system alerts.",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.accentSecondary,
                                modifier = Modifier.clickable {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !TruthLensNotificationHelper.hasRuntimeNotificationPermission(context)
                                    ) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notificationsEnabled = true
                                        sessionManager.pushNotificationsEnabled = true
                                        hasSystemPerm = TruthLensNotificationHelper.canPostSystemNotifications(context)
                                        TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
                                    }
                                }
                            ) {
                                Text(
                                    text = "Enable",
                                    color = palette.onAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Filter Tabs (All / Unread)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedFilterTab == 0) palette.accentSecondary else palette.cardBg,
                        border = BorderStroke(1.dp, if (selectedFilterTab == 0) palette.accentSecondary else palette.cardBorder),
                        modifier = Modifier.clickable { selectedFilterTab = 0 }
                    ) {
                        Text(
                            text = "All (${notifications.size})",
                            color = if (selectedFilterTab == 0) palette.onAccent else palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedFilterTab == 1) palette.accentSecondary else palette.cardBg,
                        border = BorderStroke(1.dp, if (selectedFilterTab == 1) palette.accentSecondary else palette.cardBorder),
                        modifier = Modifier.clickable { selectedFilterTab = 1 }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Unread ($unreadCount) ",
                                color = if (selectedFilterTab == 1) palette.onAccent else palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(CoralWarningRed, CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Notifications List
            if (filteredList.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text(text = "🔔", fontSize = 26.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (selectedFilterTab == 1) "No unread notifications" else "No notifications yet",
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fact-check results, login security alerts, and reminders appear here automatically.",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredList, key = { it.id.ifEmpty { it.title + it.timeAgo } }) { notification ->
                    NotificationRowCard(
                        item = notification,
                        onClick = {
                            if (!isPreview && notification.id.isNotBlank()) {
                                TruthLensNotificationHelper.markNotificationRead(sessionManager, notification.id)
                                reloadFeed()
                            }
                            onNotificationClick(notification)
                        }
                    )
                }
            }

            // 4. Footer All Caught Up Note
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "✓ ", color = palette.accentSecondary, fontSize = 12.sp)
                    Text(
                        text = "You're all caught up!",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun NotificationRowCard(item: NotificationItem, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        border = BorderStroke(1.dp, if (item.isUnread) palette.accent.copy(alpha = 0.45f) else palette.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.iconBgColor)
                ) {
                    Text(
                        text = item.iconEmoji,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = item.title,
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.subtitle,
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.timeAgo,
                        color = palette.textSecondary.copy(alpha = 0.8f),
                        fontSize = 10.sp
                    )
                }
            }

            if (item.isUnread) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(palette.accentSecondary, CircleShape)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationsScreenPreview() {
    NotificationsScreen()
}
