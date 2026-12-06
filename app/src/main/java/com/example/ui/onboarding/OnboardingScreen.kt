package com.example.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.CommitmentLevel
import com.example.model.DayOfWeekChoice
import com.example.model.GoalCategory
import com.example.notifications.ReminderScheduler

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    isBusy: Boolean,
    onCompleteOnboarding: (
        name: String,
        categories: List<GoalCategory>,
        cityOrOnline: String,
        language: String,
        reminderHour: Int,
        reminderMinute: Int,
        reviewDay: DayOfWeekChoice,
        commitmentLevel: CommitmentLevel
    ) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf(initialName.substringBefore(" ").ifBlank { "" }) }
    val selectedCategories = remember { mutableStateListOf(GoalCategory.CAREER) }
    var cityOrOnline by remember { mutableStateOf("Lagos") }
    var language by remember { mutableStateOf("English") }
    var commitment by remember { mutableStateOf(CommitmentLevel.STEADY) }
    var reminderHour by remember { mutableIntStateOf(8) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var reviewDay by remember { mutableStateOf(DayOfWeekChoice.SUNDAY) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        ReminderScheduler.scheduleDailyReminder(context, reminderHour, reminderMinute)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Step $step of 2 · Takes under 2 minutes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { if (step == 1) 0.5f else 1f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (step == 1) "Tell us your focus" else "Set your daily rhythm",
                        style = MaterialTheme.typography.headlineLarge
                    )
                }

                if (step == 1) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("First name") },
                        placeholder = { Text("e.g. Ada") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    Text(
                        text = "Select at least one goal category",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoalCategory.entries.forEach { category ->
                            val selected = category in selectedCategories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected && selectedCategories.size > 1) {
                                        selectedCategories.remove(category)
                                    } else if (!selected) {
                                        selectedCategories.add(category)
                                    }
                                },
                                label = { Text(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Location or online preference (optional)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Lagos", "Abuja", "London", "Online only").forEach { city ->
                            FilterChip(
                                selected = cityOrOnline.equals(city, ignoreCase = true),
                                onClick = { cityOrOnline = city },
                                label = { Text(city) }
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
                        label = { Text("Preferred language (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Commitment level",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommitmentLevel.entries.forEach { level ->
                            val selected = commitment == level
                            Card(
                                onClick = { commitment = level },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = level.label,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Suggested: ${level.weeklyActionsSuggested} actions per week",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "One daily reminder at ${DateUtils.formatTime(reminderHour, reminderMinute)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(7 to 0, 8 to 0, 12 to 30, 18 to 0, 20 to 30).forEach { (h, m) ->
                            FilterChip(
                                selected = reminderHour == h && reminderMinute == m,
                                onClick = {
                                    reminderHour = h
                                    reminderMinute = m
                                },
                                label = { Text(DateUtils.formatTime(h, m)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    }

                    Text(
                        text = "Weekly reflection day",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Privacy notice: Your private notes and personal reviews stay visible only to you. Circles are private by default and you control what progress is shared.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                validationError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step == 2) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Back")
                        }
                    } else {
                        TextButton(
                            onClick = {
                                if (selectedCategories.isEmpty()) {
                                    selectedCategories.add(GoalCategory.CAREER)
                                }
                                step = 2
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Skip optional")
                        }
                    }

                    Button(
                        onClick = {
                            if (step == 1) {
                                if (selectedCategories.isEmpty()) {
                                    validationError = "Please choose at least one goal category."
                                } else {
                                    validationError = null
                                    step = 2
                                }
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderScheduler.scheduleDailyReminder(context, reminderHour, reminderMinute)
                                }
                                onCompleteOnboarding(
                                    name.ifBlank { initialName.ifBlank { "Friend" } },
                                    selectedCategories.toList(),
                                    cityOrOnline.ifBlank { "Online only" },
                                    language.ifBlank { "English" },
                                    reminderHour,
                                    reminderMinute,
                                    reviewDay,
                                    commitment
                                )
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("onboarding_continue_button")
                    ) {
                        Text(if (step == 1) "Continue" else if (isBusy) "Saving..." else "Finish Setup")
                    }
                }
            }
        }
    }
}
