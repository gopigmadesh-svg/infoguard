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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.LocalAppPalette
import org.json.JSONArray
import org.json.JSONObject

data class ReminderItem(
    val title: String,
    val schedule: String,
    val iconEmoji: String,
    val iconBgColor: Color = Color(0x2600E5FF),
    val enabled: Boolean
)

private fun defaultReminderItems(): List<ReminderItem> = listOf(
    ReminderItem("Verify Before Sharing", "Daily", "📲", Color(0x2600E5FF), true),
    ReminderItem("Review Saved Claims", "2:00 PM", "🔖", Color(0x267C3AED), true),
    ReminderItem("Check Breaking News", "Every morning", "🌐", Color(0x2610B981), false),
    ReminderItem("Weekly Information Summary", "Sunday", "📅", Color(0x26F59E0B), true)
)

private fun loadPersistedReminders(sessionManager: SessionManager): List<ReminderItem> {
    val raw = sessionManager.reminderStatesJson
    if (raw.isBlank()) return defaultReminderItems()
    return try {
        val arr = JSONArray(raw)
        if (arr.length() == 0) return defaultReminderItems()
        val defaults = defaultReminderItems()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) continue
                val fallbackColor = defaults.getOrNull(i)?.iconBgColor ?: Color(0x2600E5FF)
                add(
                    ReminderItem(
                        title = title,
                        schedule = obj.optString("schedule", "Daily"),
                        iconEmoji = obj.optString("emoji", "🔔"),
                        iconBgColor = fallbackColor,
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
        }.ifEmpty { defaultReminderItems() }
    } catch (_: Exception) {
        defaultReminderItems()
    }
}

private fun savePersistedReminders(sessionManager: SessionManager, items: List<ReminderItem>) {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("title", item.title)
                put("schedule", item.schedule)
                put("emoji", item.iconEmoji)
                put("enabled", item.enabled)
            }
        )
    }
    sessionManager.reminderStatesJson = arr.toString()
}

@Composable
fun RemindersScreen(
    onBackClick: () -> Unit = {},
    onAddReminderClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val sessionManager = remember { SessionManager(context) }
    val palette = LocalAppPalette.current

    val reminderItems = remember {
        mutableStateListOf<ReminderItem>().apply {
            addAll(if (isPreview) defaultReminderItems() else loadPersistedReminders(sessionManager))
        }
    }
    var quietHoursEnabled by remember { mutableStateOf(if (isPreview) true else sessionManager.quietHoursEnabled) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newSchedule by remember { mutableStateOf("Daily • 9:00 AM") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
        } else {
            Toast.makeText(
                context,
                "Notification permission denied. Reminders saved locally only.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun persistAndSync() {
        if (isPreview) return
        savePersistedReminders(sessionManager, reminderItems)
        val anyEnabled = reminderItems.any { it.enabled }
        sessionManager.factCheckRemindersEnabled = anyEnabled
        if (anyEnabled && !sessionManager.pushNotificationsEnabled) {
            sessionManager.pushNotificationsEnabled = true
        }
        TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            text = "Fact-Check Reminders",
                            color = palette.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Build healthier information habits.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 2. Pause. Check. Share Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.accent.copy(alpha = 0.16f))
                        ) {
                            Text(text = "🔔", fontSize = 22.sp)
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Pause. Check. Share.",
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Smart reminders help prevent misinformation from spreading.",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            // 3. YOUR REMINDERS Section
            item {
                Text(
                    text = "YOUR REMINDERS",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            // Reminder Items
            itemsIndexed(reminderItems) { index, item ->
                ReminderRowCard(
                    title = item.title,
                    schedule = item.schedule,
                    iconEmoji = item.iconEmoji,
                    iconBgColor = item.iconBgColor,
                    checked = item.enabled,
                    onCheckedChange = { enabled ->
                        reminderItems[index] = item.copy(enabled = enabled)
                        persistAndSync()
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !TruthLensNotificationHelper.hasRuntimeNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }

            // 4. Add Reminder Button
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🔔 ", fontSize = 16.sp)
                        Text(
                            text = "+ Add Reminder",
                            color = palette.onAccent,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 5. Quiet Hours Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x267C3AED))
                            ) {
                                Text(text = "🌙", fontSize = 18.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "Quiet Hours",
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "10:00 PM - 7:00 AM",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = quietHoursEnabled,
                            onCheckedChange = { enabled ->
                                quietHoursEnabled = enabled
                                if (!isPreview) {
                                    sessionManager.quietHoursEnabled = enabled
                                }
                                Toast.makeText(
                                    context,
                                    if (enabled) "Quiet Hours enabled (10 PM - 7 AM)" else "Quiet Hours disabled",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accentSecondary,
                                uncheckedThumbColor = Color(0xFF94A3B8),
                                uncheckedTrackColor = palette.inputBg
                            )
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = "Add Fact-Check Reminder",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Reminder Title") },
                        placeholder = { Text("e.g., Verify morning headlines") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    OutlinedTextField(
                        value = newSchedule,
                        onValueChange = { newSchedule = it },
                        label = { Text("Schedule") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = newTitle.trim()
                        if (title.isNotEmpty()) {
                            reminderItems.add(
                                ReminderItem(
                                    title = title,
                                    schedule = newSchedule.trim().ifEmpty { "Daily" },
                                    iconEmoji = "⏰",
                                    iconBgColor = Color(0x2600E5FF),
                                    enabled = true
                                )
                            )
                            persistAndSync()
                            newTitle = ""
                            showAddDialog = false
                            Toast.makeText(context, "Reminder added", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Please enter a reminder title.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary)
                ) {
                    Text("Save", color = palette.onAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
fun ReminderRowCard(
    title: String,
    schedule: String,
    iconEmoji: String,
    iconBgColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalAppPalette.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBgColor)
                ) {
                    Text(text = iconEmoji, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = schedule,
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accentSecondary,
                    uncheckedThumbColor = Color(0xFF94A3B8),
                    uncheckedTrackColor = palette.inputBg
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RemindersScreenPreview() {
    RemindersScreen()
}
