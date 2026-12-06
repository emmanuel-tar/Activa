package com.example.ui.circles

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.example.model.Circle
import com.example.model.CircleCheckin
import com.example.model.CircleMember
import com.example.model.EncouragementReaction
import com.example.model.GroupChallenge
import com.example.model.ReportTargetType
import com.example.model.UserProfile
import com.example.ui.components.CategoryPill
import com.example.ui.components.ReportAbuseDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CircleDetailsScreen(
    circle: Circle?,
    members: List<CircleMember>,
    checkins: List<CircleCheckin>,
    challenges: List<GroupChallenge>,
    userProfile: UserProfile?,
    currentUserId: String,
    onBack: () -> Unit,
    onLeaveCircle: (Circle) -> Unit,
    onSubmitCheckin: (Circle, String, String, String) -> Unit,
    onReactToCheckin: (String, CircleCheckin, EncouragementReaction) -> Unit,
    onCreateChallenge: (Circle, String, String, Int) -> Unit,
    onToggleChallengeOptIn: (String, GroupChallenge, Boolean) -> Unit,
    onCheckInChallengeToday: (String, GroupChallenge) -> Unit,
    onReport: (ReportTargetType, String, String?, String, String) -> Unit,
    onBlockUser: (String) -> Unit,
    onMuteUser: (String) -> Unit
) {
    var showCheckinDialog by remember { mutableStateOf(false) }
    var showChallengeDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Triple<ReportTargetType, String, String>?>(null) }

    val blockedAndMuted = remember(userProfile) {
        ((userProfile?.blockedUserIds ?: emptyList()) + (userProfile?.mutedUserIds ?: emptyList())).toSet()
    }
    val currentWeek = remember { DateUtils.currentWeekKey() }
    val todayIso = remember { DateUtils.todayIso() }
    val visibleCheckins = remember(checkins, blockedAndMuted) {
        checkins.filter { it.userId !in blockedAndMuted }
    }
    val thisWeekCheckinsCount = remember(checkins, currentWeek) {
        checkins.filter { it.weekKey == currentWeek }.map { it.userId }.distinct().size
    }
    val myThisWeekCheckin = remember(checkins, currentWeek, currentUserId) {
        checkins.firstOrNull { it.weekKey == currentWeek && it.userId == currentUserId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(circle?.name ?: "Circle") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("circle_details_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (circle != null) {
                        IconButton(
                            onClick = { reportTarget = Triple(ReportTargetType.CIRCLE, circle.id, circle.name) }
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report Circle")
                        }
                        if (circle.adminUserId != currentUserId || circle.memberCount <= 1L) {
                            IconButton(
                                onClick = {
                                    onLeaveCircle(circle)
                                    onBack()
                                },
                                modifier = Modifier.testTag("leave_circle_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Leave Circle")
                            }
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
            if (circle == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Circle unavailable.")
                }
            } else {
                val isCircleAdmin = circle.adminUserId == currentUserId
                val memberCount = circle.memberCount.coerceAtLeast(1L).toInt()
                val completionRate = ((thisWeekCheckinsCount * 100) / memberCount).coerceIn(0, 100)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Circle Summary & Completion Rate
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
                                    CategoryPill(circle.categoryEnum().label)
                                    Text(
                                        text = "Invite code: ${circle.inviteCode}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(circle.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Check-ins every ${circle.checkInDayEnum().label} · Group weekly check-in rate: $completionRate% ($thisWeekCheckinsCount/$memberCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { completionRate / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { showCheckinDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_group_checkin_button")
                                ) {
                                    Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (myThisWeekCheckin == null) "Post Weekly Check-in" else "Edit This Week's Check-in")
                                }
                            }
                        }
                    }

                    // Group Challenge Section
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Group Challenge", style = MaterialTheme.typography.titleLarge)
                            if (isCircleAdmin) {
                                TextButton(onClick = { showChallengeDialog = true }) {
                                    Text("Start Challenge")
                                }
                            }
                        }
                    }

                    val activeChallenge = challenges.firstOrNull { it.status == "ACTIVE" }
                    if (activeChallenge == null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isCircleAdmin) {
                                        "No active challenge yet. Start a 7, 14, 21, or 30-day momentum challenge for your Circle."
                                    } else {
                                        "No active group challenge right now."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        item {
                            val isParticipant = currentUserId in activeChallenge.participantUids
                            val todayDone = activeChallenge.dailyCheckins["${currentUserId}_$todayIso"] == true
                            val totalCheckins = activeChallenge.dailyCheckins.size
                            val targetMax = (activeChallenge.participantUids.size.coerceAtLeast(1) * activeChallenge.durationDays.toInt()).coerceAtLeast(1)
                            val collectivePercent = ((totalCheckins * 100) / targetMax).coerceIn(0, 100)

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                ),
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Text(activeChallenge.name, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text("${activeChallenge.durationDays}d", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text(
                                        text = "Daily target: ${activeChallenge.targetAction}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "${activeChallenge.startDate} to ${activeChallenge.endDate} · Collective progress $collectivePercent% ($totalCheckins check-ins)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LinearProgressIndicator(
                                        progress = { collectivePercent / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (isParticipant) {
                                            Button(
                                                onClick = { onCheckInChallengeToday(circle.id, activeChallenge) },
                                                enabled = !todayDone
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (todayDone) "Checked in Today" else "Mark Today Done")
                                            }
                                            OutlinedButton(
                                                onClick = { onToggleChallengeOptIn(circle.id, activeChallenge, false) }
                                            ) {
                                                Text("Opt out")
                                            }
                                        } else {
                                            Button(
                                                onClick = { onToggleChallengeOptIn(circle.id, activeChallenge, true) }
                                            ) {
                                                Text("Join Challenge")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Members Section
                    item {
                        Text("Members (${members.size}/${circle.memberLimit})", style = MaterialTheme.typography.titleLarge)
                    }
                    items(members.filter { it.userId !in blockedAndMuted }, key = { it.id }) { member ->
                        Card(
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
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${member.displayName}${if (member.role == "ADMIN") " (Host)" else ""}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (member.goalTitle.isNotBlank()) {
                                        Text(
                                            text = member.goalTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (member.shareProgress) {
                                        Text(
                                            text = "Weekly target: ${member.weeklyTarget} · Streak: ${member.streakCount}d",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (member.userId != currentUserId) {
                                    Row {
                                        IconButton(onClick = { onMuteUser(member.userId) }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Mute member")
                                        }
                                        IconButton(onClick = { onBlockUser(member.userId) }) {
                                            Icon(Icons.Filled.Block, contentDescription = "Block member")
                                        }
                                        IconButton(
                                            onClick = {
                                                reportTarget = Triple(ReportTargetType.MEMBER, member.userId, member.displayName)
                                            }
                                        ) {
                                            Icon(Icons.Filled.Flag, contentDescription = "Report member")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Check-ins Feed
                    item {
                        Text("Weekly Group Check-ins", style = MaterialTheme.typography.titleLarge)
                    }
                    if (visibleCheckins.isEmpty()) {
                        item {
                            Text(
                                text = "No check-ins yet this week. Be the first to share a quick update!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(visibleCheckins, key = { it.id }) { checkin ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(checkin.authorName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = checkin.weekKey,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("Completed: ${checkin.completedActions}", style = MaterialTheme.typography.bodyMedium)
                                    if (checkin.blockers.isNotBlank()) {
                                        Text(
                                            text = "Blocker: ${checkin.blockers}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "Next priority: ${checkin.nextPriority}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        EncouragementReaction.entries.forEach { reaction ->
                                            val count = checkin.reactions.values.count { it == reaction.name }
                                            val myReaction = checkin.reactions[currentUserId] == reaction.name
                                            FilterChip(
                                                selected = myReaction,
                                                onClick = { onReactToCheckin(circle.id, checkin, reaction) },
                                                label = {
                                                    Text(if (count > 0) "${reaction.label} ($count)" else reaction.label)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showCheckinDialog) {
                    GroupCheckinDialog(
                        existing = myThisWeekCheckin,
                        onDismiss = { showCheckinDialog = false },
                        onSubmit = { completed, blockers, priority ->
                            onSubmitCheckin(circle, completed, blockers, priority)
                            showCheckinDialog = false
                        }
                    )
                }

                if (showChallengeDialog) {
                    CreateChallengeDialog(
                        onDismiss = { showChallengeDialog = false },
                        onCreate = { name, target, days ->
                            onCreateChallenge(circle, name, target, days)
                            showChallengeDialog = false
                        }
                    )
                }

                reportTarget?.let { (type, targetId, label) ->
                    ReportAbuseDialog(
                        targetLabel = label,
                        onDismiss = { reportTarget = null },
                        onSubmit = { reason, details ->
                            onReport(type, targetId, circle.id, reason, details)
                            reportTarget = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCheckinDialog(
    existing: CircleCheckin?,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    var completed by remember { mutableStateOf(existing?.completedActions ?: "") }
    var blockers by remember { mutableStateOf(existing?.blockers ?: "") }
    var priority by remember { mutableStateOf(existing?.nextPriority ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weekly Group Check-in") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = completed,
                    onValueChange = { completed = it },
                    label = { Text("1. What did I complete this week?") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = blockers,
                    onValueChange = { blockers = it },
                    label = { Text("2. What blocked me? (optional)") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = priority,
                    onValueChange = { priority = it },
                    label = { Text("3. What is my priority for next week?") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (completed.isNotBlank() && priority.isNotBlank()) {
                        onSubmit(completed, blockers, priority)
                    }
                },
                enabled = completed.isNotBlank() && priority.isNotBlank()
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateChallengeDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("7-Day Consistency Sprint") }
    var targetAction by remember { mutableStateOf("Complete 1 daily goal action") }
    var duration by remember { mutableIntStateOf(7) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Group Challenge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Challenge name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = targetAction,
                    onValueChange = { targetAction = it },
                    label = { Text("Daily target action") }
                )
                Text("Duration", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 14, 21, 30).forEach { d ->
                        FilterChip(
                            selected = duration == d,
                            onClick = { duration = d },
                            label = { Text("${d}d") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 3 && targetAction.trim().length >= 3) {
                        onCreate(name, targetAction, duration)
                    }
                }
            ) {
                Text("Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
