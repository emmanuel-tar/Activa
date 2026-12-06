package com.example.ui.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.ActionStatus
import com.example.model.ActionType
import com.example.model.Goal
import com.example.model.GoalAction
import com.example.model.GoalStatus
import com.example.model.WeeklyReview
import com.example.ui.components.CategoryPill
import com.example.ui.components.StreakBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    goal: Goal?,
    actions: List<GoalAction>,
    reviews: List<WeeklyReview>,
    onBack: () -> Unit,
    onEditGoal: (
        goalId: String,
        title: String,
        deadlineMillis: Long,
        successMeasure: String,
        weeklyTarget: Int,
        milestoneTitle: String
    ) -> Unit,
    onChangeStatus: (String, GoalStatus) -> Unit,
    onCompleteAction: (Goal, GoalAction) -> Unit,
    onOpenWeeklyReview: (String) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Goal Plan") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("goal_details_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (goal != null && goal.statusEnum() != GoalStatus.CLOSED && goal.statusEnum() != GoalStatus.COMPLETED) {
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_goal_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Goal")
                        }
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
                    Text("Goal not found.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryPill(goal.categoryEnum().label)
                                    StreakBadge(goal.streakCount)
                                }
                                Text(goal.title, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    text = "Success measure: ${goal.successMeasure}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Deadline: ${DateUtils.formatDateMillis(goal.deadlineMillis)} · ${goal.daysRemaining()} days left · Status: ${goal.statusEnum().label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LinearProgressIndicator(
                                    progress = { goal.progressPercent() / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (goal.statusEnum() == GoalStatus.ACTIVE || goal.statusEnum() == GoalStatus.PAUSED) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (goal.statusEnum() == GoalStatus.ACTIVE) {
                                            OutlinedButton(onClick = { onChangeStatus(goal.id, GoalStatus.PAUSED) }) {
                                                Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Pause")
                                            }
                                            Button(onClick = { onOpenWeeklyReview(goal.id) }) {
                                                Text("Weekly Review")
                                            }
                                        } else {
                                            Button(onClick = { onChangeStatus(goal.id, GoalStatus.ACTIVE) }) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Resume Goal")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Action Breakdown", style = MaterialTheme.typography.titleLarge)
                    }

                    val orderedActions = actions.sortedBy {
                        when (it.typeEnum()) {
                            ActionType.MONTHLY -> 0
                            ActionType.WEEKLY -> 1
                            ActionType.DAILY -> if (it.recoveryAction) 3 else 2
                        }
                    }

                    items(orderedActions, key = { it.id }) { action ->
                        val completed = action.statusEnum() == ActionStatus.COMPLETED
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (action.recoveryAction) "Recovery Action (I'm behind)" else action.typeEnum().label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(action.title, style = MaterialTheme.typography.bodyLarge)
                                }
                                IconButton(
                                    onClick = {
                                        if (!completed && goal.statusEnum() == GoalStatus.ACTIVE) {
                                            onCompleteAction(goal, action)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (completed) "Completed" else "Mark complete",
                                        tint = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Weekly Review History", style = MaterialTheme.typography.titleLarge)
                    }

                    if (reviews.isEmpty()) {
                        item {
                            Text(
                                text = "No weekly reviews saved yet. Complete your first review on ${goal.categoryEnum().label} to track wins and blockers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(reviews, key = { it.id }) { review ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(review.weekKey, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            review.decisionEnum().label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("Completed: ${review.completedSummary}", style = MaterialTheme.typography.bodySmall)
                                    if (review.blockers.isNotBlank()) {
                                        Text("Blocked by: ${review.blockers}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Next priority: ${review.nextPriority}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                if (showEditDialog) {
                    EditGoalDialog(
                        goal = goal,
                        onDismiss = { showEditDialog = false },
                        onSave = { newTitle, extraDays, measure, weeklyTarget, milestone ->
                            val newDeadline = if (extraDays > 0) {
                                System.currentTimeMillis() + (extraDays.toLong() * 86_400_000L)
                            } else {
                                goal.deadlineMillis
                            }
                            onEditGoal(goal.id, newTitle, newDeadline, measure, weeklyTarget, milestone)
                            showEditDialog = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditGoalDialog(
    goal: Goal,
    onDismiss: () -> Unit,
    onSave: (String, Int, String, Int, String) -> Unit
) {
    var title by remember { mutableStateOf(goal.title) }
    var measure by remember { mutableStateOf(goal.successMeasure) }
    var milestone by remember { mutableStateOf(goal.milestoneTitle) }
    var target by remember { mutableIntStateOf(goal.weeklyTarget.toInt()) }
    var days by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = measure,
                    onValueChange = { measure = it },
                    label = { Text("Success measure") }
                )
                OutlinedTextField(
                    value = milestone,
                    onValueChange = { milestone = it },
                    label = { Text("Month 1 Milestone") }
                )
                OutlinedTextField(
                    value = target.toString(),
                    onValueChange = { v -> target = v.toIntOrNull()?.coerceIn(1, 10) ?: target },
                    label = { Text("Weekly target (1–10)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = if (days == 0) "" else days.toString(),
                    onValueChange = { v -> days = v.toIntOrNull()?.coerceIn(1, 365) ?: 0 },
                    label = { Text("Reset deadline days from today (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, days, measure, target, milestone)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
