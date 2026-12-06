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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CuratedCatalog
import com.example.data.DateUtils
import com.example.model.GoalCategory

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateGoalScreen(
    initialCategory: GoalCategory,
    activeGoalCount: Int,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateGoal: (
        title: String,
        category: GoalCategory,
        goalTag: String,
        deadlineMillis: Long,
        successMeasure: String,
        weeklyTarget: Int,
        milestoneTitle: String,
        weeklyTasks: List<String>,
        dailyActionTitle: String,
        recoveryActionTitle: String
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val initialPlan = remember(initialCategory) { CuratedCatalog.templateFor(initialCategory) }

    var title by remember { mutableStateOf(initialPlan.sampleTitle) }
    var goalTag by remember { mutableStateOf(initialPlan.goalTag) }
    var successMeasure by remember { mutableStateOf(initialPlan.successMeasure) }
    var deadlineDays by remember { mutableIntStateOf(90) }
    var weeklyTarget by remember { mutableIntStateOf(5) }
    var milestoneTitle by remember { mutableStateOf(initialPlan.monthlyMilestone) }
    var weeklyTaskOne by remember { mutableStateOf(initialPlan.weeklyTasks.getOrElse(0) { "" }) }
    var weeklyTaskTwo by remember { mutableStateOf(initialPlan.weeklyTasks.getOrElse(1) { "" }) }
    var dailyAction by remember { mutableStateOf(initialPlan.dailyAction) }
    var recoveryAction by remember { mutableStateOf(initialPlan.recoveryAction) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val deadlineMillis = remember(deadlineDays) {
        System.currentTimeMillis() + (deadlineDays.toLong() * 86_400_000L)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Goal") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("create_goal_back")) {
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (activeGoalCount >= 3) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "You already have 3 active goals (the MVP maximum). Pause or close an existing goal before creating a new one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Text("1. Choose a goal template", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoalCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = category
                                val plan = CuratedCatalog.templateFor(category)
                                title = plan.sampleTitle
                                goalTag = plan.goalTag
                                successMeasure = plan.successMeasure
                                milestoneTitle = plan.monthlyMilestone
                                weeklyTaskOne = plan.weeklyTasks.getOrElse(0) { "" }
                                weeklyTaskTwo = plan.weeklyTasks.getOrElse(1) { "" }
                                dailyAction = plan.dailyAction
                                recoveryAction = plan.recoveryAction
                            },
                            label = { Text(category.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal title") },
                    placeholder = { Text("e.g. Land an IT Support role") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_title_input")
                )

                OutlinedTextField(
                    value = goalTag,
                    onValueChange = { goalTag = it },
                    label = { Text("Specific goal tag (used for Circle matching)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = successMeasure,
                    onValueChange = { successMeasure = it },
                    label = { Text("Success measure") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Deadline: ${DateUtils.formatDateMillis(deadlineMillis)} ($deadlineDays days)",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30 to "1 mo", 60 to "2 mo", 90 to "3 mo", 180 to "6 mo").forEach { (days, label) ->
                        FilterChip(
                            selected = deadlineDays == days,
                            onClick = { deadlineDays = days },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Weekly action target: $weeklyTarget days/week", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5, 6, 7).forEach { target ->
                        FilterChip(
                            selected = weeklyTarget == target,
                            onClick = { weeklyTarget = target },
                            label = { Text("$target") }
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("2. Auto-generated Action Plan", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = milestoneTitle,
                            onValueChange = { milestoneTitle = it },
                            label = { Text("Month 1 Milestone") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = weeklyTaskOne,
                            onValueChange = { weeklyTaskOne = it },
                            label = { Text("Weekly Task 1 (required)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = weeklyTaskTwo,
                            onValueChange = { weeklyTaskTwo = it },
                            label = { Text("Weekly Task 2 (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dailyAction,
                            onValueChange = { dailyAction = it },
                            label = { Text("Daily Action (required)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_daily_action_input")
                        )
                        OutlinedTextField(
                            value = recoveryAction,
                            onValueChange = { recoveryAction = it },
                            label = { Text("\"I'm behind\" Recovery Action") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                validationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        when {
                            activeGoalCount >= 3 -> validationError = "Maximum 3 active goals reached."
                            title.isBlank() -> validationError = "Please enter a goal title."
                            weeklyTaskOne.isBlank() && weeklyTaskTwo.isBlank() ->
                                validationError = "Please provide at least one weekly task."
                            dailyAction.isBlank() -> validationError = "Please provide a daily action."
                            else -> {
                                validationError = null
                                onCreateGoal(
                                    title,
                                    selectedCategory,
                                    goalTag,
                                    deadlineMillis,
                                    successMeasure,
                                    weeklyTarget,
                                    milestoneTitle,
                                    listOf(weeklyTaskOne, weeklyTaskTwo).filter { it.isNotBlank() },
                                    dailyAction,
                                    recoveryAction
                                )
                            }
                        }
                    },
                    enabled = activeGoalCount < 3 && !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_goal_button")
                ) {
                    Text(if (isBusy) "Creating Goal..." else "Create Goal & Action Plan")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
