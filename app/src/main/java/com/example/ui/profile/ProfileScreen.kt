package com.example.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.DayOfWeekChoice
import com.example.model.Goal
import com.example.model.GoalCategory
import com.example.model.ReportStatus
import com.example.model.ResourceKind
import com.example.model.SafetyReport
import com.example.model.UserProfile
import com.example.notifications.ReminderScheduler

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    goals: List<Goal>,
    isPlatformAdmin: Boolean,
    adminReports: List<SafetyReport>,
    onUpdateSettings: (
        reminderHour: Int,
        reminderMinute: Int,
        reviewDay: DayOfWeekChoice,
        cityOrOnline: String,
        language: String,
        shareGoalWithCircle: Boolean,
        shareProgressWithCircle: Boolean
    ) -> Unit,
    onOpenGoalDetails: (String) -> Unit,
    onAdminPublishResource: (
        title: String,
        description: String,
        category: GoalCategory,
        resourceType: String,
        kind: ResourceKind,
        link: String,
        locationRelevance: String
    ) -> Unit,
    onAdminResolveReport: (String, ReportStatus) -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    var reminderHour by remember(userProfile) { mutableIntStateOf((userProfile?.reminderHour ?: 8L).toInt()) }
    var reminderMinute by remember(userProfile) { mutableIntStateOf((userProfile?.reminderMinute ?: 0L).toInt()) }
    var reviewDay by remember(userProfile) {
        mutableStateOf(userProfile?.reviewDayEnum() ?: DayOfWeekChoice.SUNDAY)
    }
    var cityOrOnline by remember(userProfile) { mutableStateOf(userProfile?.cityOrOnline ?: "Online only") }
    var language by remember(userProfile) { mutableStateOf(userProfile?.language ?: "English") }
    var shareGoal by remember(userProfile) { mutableStateOf(userProfile?.shareGoalWithCircle ?: true) }
    var shareProgress by remember(userProfile) { mutableStateOf(userProfile?.shareProgressWithCircle ?: true) }
    var showAdminPublishDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(userProfile?.name ?: "Activa Member", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = userProfile?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${userProfile?.cityOrOnline ?: "Online only"} · ${userProfile?.language ?: "English"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Reminders & Preferences
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Daily Reminder & Review Day", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Reminder set for ${DateUtils.formatTime(reminderHour, reminderMinute)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7 to 0, 8 to 0, 12 to 30, 18 to 0, 20 to 30).forEach { (h, m) ->
                                FilterChip(
                                    selected = reminderHour == h && reminderMinute == m,
                                    onClick = {
                                        reminderHour = h
                                        reminderMinute = m
                                    },
                                    label = { Text(DateUtils.formatTime(h, m)) }
                                )
                            }
                        }

                        Text("Weekly review day", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                DayOfWeekChoice.SUNDAY,
                                DayOfWeekChoice.SATURDAY,
                                DayOfWeekChoice.FRIDAY,
                                DayOfWeekChoice.WEDNESDAY
                            ).forEach { day ->
                                FilterChip(
                                    selected = reviewDay == day,
                                    onClick = { reviewDay = day },
                                    label = { Text(day.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = cityOrOnline,
                            onValueChange = { cityOrOnline = it },
                            label = { Text("City or Online only") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = language,
                            onValueChange = { language = it },
                            label = { Text("Preferred language") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Share goal title with Circle", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = shareGoal, onCheckedChange = { shareGoal = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Share weekly progress & streak", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = shareProgress, onCheckedChange = { shareProgress = it })
                        }

                        Button(
                            onClick = {
                                ReminderScheduler.scheduleDailyReminder(
                                    context,
                                    reminderHour,
                                    reminderMinute,
                                    goals.firstOrNull()?.title
                                )
                                onUpdateSettings(
                                    reminderHour,
                                    reminderMinute,
                                    reviewDay,
                                    cityOrOnline,
                                    language,
                                    shareGoal,
                                    shareProgress
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_settings_button")
                        ) {
                            Text("Save Preferences")
                        }
                    }
                }
            }

            // Goals Summary
            if (goals.isNotEmpty()) {
                item {
                    Text("Your Goals (${goals.size})", style = MaterialTheme.typography.titleLarge)
                }
                items(goals, key = { it.id }) { goal ->
                    Card(
                        onClick = { onOpenGoalDetails(goal.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                Text(goal.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${goal.categoryEnum().label} · ${goal.statusEnum().label} · ${goal.progressPercent()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("View", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Admin Dashboard (Curated Library & Moderation Queue)
            if (isPlatformAdmin) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                                Text("Admin Curated Library & Moderation", style = MaterialTheme.typography.titleMedium)
                            }
                            Button(onClick = { showAdminPublishDialog = true }) {
                                Text("Add Curated Resource / Event")
                            }
                            Text(
                                text = "Moderation Queue (${adminReports.count { it.status == "OPEN" }} open)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            adminReports.take(5).forEach { report ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${report.targetType}: ${report.reason} (${report.status})", style = MaterialTheme.typography.labelLarge)
                                        if (report.details.isNotBlank()) {
                                            Text(report.details, style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (report.status == "OPEN") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(onClick = { onAdminResolveReport(report.id, ReportStatus.RESOLVED) }) {
                                                    Text("Resolve")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOutClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showAdminPublishDialog) {
        AdminPublishResourceDialog(
            onDismiss = { showAdminPublishDialog = false },
            onPublish = { title, desc, cat, type, kind, link, loc ->
                onAdminPublishResource(title, desc, cat, type, kind, link, loc)
                showAdminPublishDialog = false
            }
        )
    }
}

@Composable
private fun AdminPublishResourceDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, GoalCategory, String, ResourceKind, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GoalCategory.CAREER) }
    var resourceType by remember { mutableStateOf("WORKSHOP") }
    var kind by remember { mutableStateOf(ResourceKind.OPPORTUNITY) }
    var link by remember { mutableStateOf("https://") }
    var location by remember { mutableStateOf("Lagos") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Curated Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResourceKind.entries.forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
                    }
                }
                OutlinedTextField(value = resourceType, onValueChange = { resourceType = it }, label = { Text("Type (GUIDE, EVENT, JOB...)") }, singleLine = true)
                OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("HTTPS Link") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (Lagos, Online)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 3 && description.trim().length >= 3) {
                        onPublish(title, description, category, resourceType, kind, link, location)
                    }
                }
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
