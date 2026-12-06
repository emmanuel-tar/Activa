package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.UiState
import com.example.model.ActionStatus
import com.example.model.ActionType
import com.example.model.Circle
import com.example.model.CircleMatchResult
import com.example.model.Goal
import com.example.model.GoalAction
import com.example.model.GoalStatus
import com.example.model.UserProfile
import com.example.notifications.ReminderScheduler
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SevenDayActivityStrip
import com.example.ui.components.StreakBadge

@Composable
fun HomeTodayScreen(
    userProfile: UserProfile?,
    goalsState: UiState<List<Goal>>,
    activeGoal: Goal?,
    actions: List<GoalAction>,
    myCircles: List<Circle>,
    recommendedCircles: List<CircleMatchResult>,
    onSelectGoal: (String) -> Unit,
    onCreateGoalClick: () -> Unit,
    onOpenGoalDetails: (String) -> Unit,
    onOpenWeeklyReview: (String) -> Unit,
    onCompleteAction: (Goal, GoalAction) -> Unit,
    onSnoozeReminder: (String, Int, Long) -> Unit,
    onJoinRecommendedCircle: (Circle) -> Unit,
    onOpenCirclesTab: () -> Unit
) {
    val context = LocalContext.current
    var showRecoveryMode by remember { mutableStateOf(false) }
    var showSnoozeOptions by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (goalsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Filled.Flag,
                        title = "Unable to load goals",
                        subtitle = goalsState.message
                    )
                }
            }
            is UiState.Success -> {
                val goals = goalsState.data
                val activeCount = goals.count { it.statusEnum() == GoalStatus.ACTIVE }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Hi ${userProfile?.name?.ifBlank { "there" } ?: "there"},",
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Text(
                                    text = "One clear action moves you forward today.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (activeCount < 3) {
                                OutlinedButton(
                                    onClick = onCreateGoalClick,
                                    modifier = Modifier.testTag("home_new_goal_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Goal")
                                }
                            }
                        }
                    }

                    if (goals.isEmpty() || activeGoal == null) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Flag,
                                title = "Create your first goal",
                                subtitle = "Pick a category, set a deadline, and Activa will map out your monthly milestone, weekly tasks, and daily action.",
                                actionLabel = "Create First Goal",
                                onAction = onCreateGoalClick,
                                modifier = Modifier.testTag("empty_create_goal_card")
                            )
                        }
                    } else {
                        if (goals.size > 1) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(goals, key = { it.id }) { goal ->
                                        FilterChip(
                                            selected = goal.id == activeGoal.id,
                                            onClick = { onSelectGoal(goal.id) },
                                            label = { Text(goal.title, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }

                        // Today's Action Card
                        item {
                            val today = DateUtils.todayIso()
                            val primaryDaily = actions.firstOrNull {
                                it.typeEnum() == ActionType.DAILY && !it.recoveryAction
                            }
                            val recoveryDaily = actions.firstOrNull {
                                it.typeEnum() == ActionType.DAILY && it.recoveryAction
                            }
                            val displayedAction = if (showRecoveryMode && recoveryDaily != null) {
                                recoveryDaily
                            } else {
                                primaryDaily ?: recoveryDaily
                            }
                            val completedToday = primaryDaily?.let {
                                it.statusEnum() == ActionStatus.COMPLETED && it.completedDate == today
                            } == true || activeGoal.lastActionDate == today

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (showRecoveryMode) "RECOVERY ACTION" else "TODAY'S ACTION",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${activeGoal.daysRemaining()} days left",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = displayedAction?.title ?: "Take 1 focused step on ${activeGoal.title}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CategoryPill(label = activeGoal.categoryEnum().label)
                                        Text(
                                            text = activeGoal.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }

                                    if (completedToday) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                                Text(
                                                    text = "Completed today! Streak protected.",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    } else if (displayedAction != null && activeGoal.statusEnum() == GoalStatus.ACTIVE) {
                                        Button(
                                            onClick = { onCompleteAction(activeGoal, displayedAction) },
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("mark_complete_button")
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Mark Complete")
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { showSnoozeOptions = !showSnoozeOptions },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("snooze_toggle_button")
                                            ) {
                                                Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Snooze")
                                            }
                                            OutlinedButton(
                                                onClick = { showRecoveryMode = !showRecoveryMode },
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.secondary
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("im_behind_button")
                                            ) {
                                                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (showRecoveryMode) "Full action" else "I'm behind")
                                            }
                                        }

                                        AnimatedVisibility(visible = showSnoozeOptions) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(1, 3, 24).forEach { hrs ->
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = {
                                                            val until = ReminderScheduler.scheduleSnoozeReminder(
                                                                context,
                                                                hrs,
                                                                displayedAction.title
                                                            )
                                                            onSnoozeReminder(activeGoal.id, hrs, until)
                                                            showSnoozeOptions = false
                                                        },
                                                        label = { Text("${hrs}h") },
                                                        modifier = Modifier.testTag("snooze_${hrs}h_chip")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Progress & 7-Day Activity Card
                        item {
                            val progress = activeGoal.progressPercent()
                            val weeklyTasksDone = actions.count {
                                it.typeEnum() == ActionType.WEEKLY && it.statusEnum() == ActionStatus.COMPLETED
                            }
                            val weeklyTotal = actions.count { it.typeEnum() == ActionType.WEEKLY }.coerceAtLeast(1)

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Progress", style = MaterialTheme.typography.titleLarge)
                                        StreakBadge(streakCount = activeGoal.streakCount)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "$progress%",
                                                style = MaterialTheme.typography.displaySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${activeGoal.completedActionsCount} actions done",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${(weeklyTasksDone * 100 / weeklyTotal)}%",
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                            Text(
                                                text = "Weekly tasks ($weeklyTasksDone/$weeklyTotal)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progress / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                    )

                                    Text(
                                        text = "7-Day Activity",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SevenDayActivityStrip(
                                        actions = actions,
                                        lastActionDate = activeGoal.lastActionDate
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (activeGoal.milestoneCompleted) {
                                                "Milestone complete: ${activeGoal.milestoneTitle}"
                                            } else {
                                                "Milestone: ${activeGoal.milestoneTitle}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (activeGoal.milestoneCompleted) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { onOpenGoalDetails(activeGoal.id) },
                                            modifier = Modifier.testTag("open_goal_details_button")
                                        ) {
                                            Text("View Plan")
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Weekly Review Card
                        item {
                            val reviewDayLabel = userProfile?.reviewDayEnum()?.label ?: "Sunday"
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                ),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "$reviewDayLabel Weekly Review",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Reflect on wins, spot blockers, and adjust next week's plan in under 3 minutes.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Button(
                                        onClick = { onOpenWeeklyReview(activeGoal.id) },
                                        modifier = Modifier.testTag("open_weekly_review_button")
                                    ) {
                                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Review")
                                    }
                                }
                            }
                        }

                        // Recommended Circle spotlight if not yet in one for this goal category
                        val topMatch = recommendedCircles.firstOrNull()
                        if (myCircles.none { it.goalCategory == activeGoal.category } && topMatch != null) {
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
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${topMatch.score}% Circle Match",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(topMatch.circle.name, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = topMatch.reasons.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onJoinRecommendedCircle(topMatch.circle) }) {
                                                Text("Join Circle")
                                            }
                                            TextButton(onClick = onOpenCirclesTab) {
                                                Text("Browse All")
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
    }
}
