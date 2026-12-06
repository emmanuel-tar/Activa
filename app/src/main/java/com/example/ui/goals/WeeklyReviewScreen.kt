package com.example.ui.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ActionType
import com.example.model.Goal
import com.example.model.GoalAction
import com.example.model.GoalDecision
import com.example.ui.components.StreakBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeeklyReviewScreen(
    goal: Goal?,
    actions: List<GoalAction>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitReview: (
        goal: Goal,
        completedSummary: String,
        blockers: String,
        nextPriority: String,
        decision: GoalDecision,
        actionsCompletedThisWeek: Long,
        updatedWeeklyTaskId: String?,
        updatedWeeklyTaskTitle: String?
    ) -> Unit
) {
    val firstWeeklyTask = remember(actions) {
        actions.firstOrNull { it.typeEnum() == ActionType.WEEKLY }
    }

    var completedSummary by remember { mutableStateOf("") }
    var blockers by remember { mutableStateOf("") }
    var nextPriority by remember { mutableStateOf("") }
    var decision by remember { mutableStateOf(GoalDecision.KEEP) }
    var weeklyTaskTitle by remember(firstWeeklyTask) {
        mutableStateOf(firstWeeklyTask?.title ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Weekly Review") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("weekly_review_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (goal == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Create a goal first to complete a weekly review.")
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${goal.completedActionsCount} total actions · ${goal.progressPercent()}% progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StreakBadge(goal.streakCount)
                        }
                    }

                    OutlinedTextField(
                        value = completedSummary,
                        onValueChange = { completedSummary = it },
                        label = { Text("1. What did I complete this week?") },
                        placeholder = { Text("e.g. Completed 4 troubleshooting labs and updated my CV") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_completed_input")
                    )

                    OutlinedTextField(
                        value = blockers,
                        onValueChange = { blockers = it },
                        label = { Text("2. What blocked me? (optional)") },
                        placeholder = { Text("e.g. Busy work shifts on Wednesday") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = nextPriority,
                        onValueChange = { nextPriority = it },
                        label = { Text("3. What is my priority for next week?") },
                        placeholder = { Text("e.g. Apply to 3 IT support roles before Friday") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_priority_input")
                    )

                    if (firstWeeklyTask != null) {
                        OutlinedTextField(
                            value = weeklyTaskTitle,
                            onValueChange = { weeklyTaskTitle = it },
                            label = { Text("Update next week's key weekly task (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Goal decision", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoalDecision.entries.forEach { option ->
                            FilterChip(
                                selected = decision == option,
                                onClick = { decision = option },
                                label = { Text(option.label) }
                            )
                        }
                    }

                    validationError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            if (completedSummary.isBlank() || nextPriority.isBlank()) {
                                validationError = "Please share what you completed and your priority for next week."
                            } else {
                                validationError = null
                                val taskChanged = firstWeeklyTask != null &&
                                    weeklyTaskTitle.isNotBlank() &&
                                    weeklyTaskTitle != firstWeeklyTask.title
                                onSubmitReview(
                                    goal,
                                    completedSummary,
                                    blockers,
                                    nextPriority,
                                    decision,
                                    goal.completedActionsCount,
                                    if (taskChanged) firstWeeklyTask.id else null,
                                    if (taskChanged) weeklyTaskTitle else null
                                )
                                onBack()
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_weekly_review_button")
                    ) {
                        Text(if (isBusy) "Saving Review..." else "Save Weekly Review")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
