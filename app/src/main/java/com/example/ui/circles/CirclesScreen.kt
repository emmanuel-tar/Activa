package com.example.ui.circles

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Circle
import com.example.model.CircleMatchResult
import com.example.model.CirclePrivacy
import com.example.model.DayOfWeekChoice
import com.example.model.GoalCategory
import com.example.model.UserProfile
import com.example.ui.components.CategoryPill

@Composable
fun CirclesScreen(
    userProfile: UserProfile?,
    myCircles: List<Circle>,
    discoverableCircles: List<Circle>,
    recommendedCircles: List<CircleMatchResult>,
    currentUserId: String,
    isBusy: Boolean,
    onOpenCircle: (String) -> Unit,
    onCreateCircle: (
        name: String,
        description: String,
        category: GoalCategory,
        goalTag: String,
        privacy: CirclePrivacy,
        memberLimit: Int,
        checkInDay: DayOfWeekChoice
    ) -> Unit,
    onJoinCircle: (Circle) -> Unit,
    onJoinByInviteCode: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingJoinCircle by remember { mutableStateOf<Circle?>(null) }
    var inviteCode by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<GoalCategory?>(null) }

    val blockedSet = remember(userProfile) { userProfile?.blockedUserIds?.toSet() ?: emptySet() }
    val browseCircles = remember(discoverableCircles, categoryFilter, currentUserId, blockedSet) {
        discoverableCircles.filter { circle ->
            currentUserId !in circle.memberUids &&
                currentUserId !in circle.blockedUids &&
                circle.memberUids.none { it in blockedSet } &&
                (categoryFilter == null || circle.goalCategory == categoryFilter?.name)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activa Circles", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "Small 2–6 member groups staying accountable together.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_circle_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create")
                    }
                }
            }

            item {
                Image(
                    painter = painterResource(id = R.drawable.img_circles_banner),
                    contentDescription = "Connected accountability circles",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            // Join via invite code
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it },
                            label = { Text("Invite code or Circle ID") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("circle_invite_input")
                        )
                        Button(
                            onClick = {
                                if (inviteCode.isNotBlank()) {
                                    onJoinByInviteCode(inviteCode)
                                    inviteCode = ""
                                }
                            },
                            enabled = inviteCode.isNotBlank() && !isBusy,
                            modifier = Modifier.testTag("join_invite_button")
                        ) {
                            Text("Join")
                        }
                    }
                }
            }

            if (myCircles.isNotEmpty()) {
                item {
                    Text("My Circles", style = MaterialTheme.typography.titleLarge)
                }
                items(myCircles, key = { it.id }) { circle ->
                    Card(
                        onClick = { onOpenCircle(circle.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_circle_${circle.id}")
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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryPill(circle.categoryEnum().label)
                                    Text(
                                        text = "${circle.memberCount}/${circle.memberLimit} members",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(circle.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "Check-ins every ${circle.checkInDayEnum().label} · Code: ${circle.inviteCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Circle")
                        }
                    }
                }
            }

            item {
                Text("Recommended Matches (75%+)", style = MaterialTheme.typography.titleLarge)
            }

            if (recommendedCircles.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No 75%+ Circle match right now", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Activa only recommends Circles that fit your goal, timeline, and pace. Start your own Circle and invite 2–5 peers!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = { showCreateDialog = true }) {
                                Text("Create a New Circle")
                            }
                        }
                    }
                }
            } else {
                items(recommendedCircles, key = { it.circle.id }) { match ->
                    CircleBrowseCard(
                        circle = match.circle,
                        matchScore = match.score,
                        matchReasons = match.reasons,
                        onJoinClick = { pendingJoinCircle = match.circle }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Browse Discoverable Circles", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = categoryFilter == null,
                                onClick = { categoryFilter = null },
                                label = { Text("All") }
                            )
                        }
                        items(GoalCategory.entries) { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }

            if (browseCircles.isEmpty()) {
                item {
                    Text(
                        text = "No discoverable Circles match this filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(browseCircles, key = { it.id }) { circle ->
                    CircleBrowseCard(
                        circle = circle,
                        matchScore = null,
                        matchReasons = emptyList(),
                        onJoinClick = { pendingJoinCircle = circle }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCircleDialog(
            defaultCategory = userProfile?.primaryCategory() ?: GoalCategory.CAREER,
            defaultCheckInDay = userProfile?.reviewDayEnum() ?: DayOfWeekChoice.SUNDAY,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, cat, tag, privacy, limit, day ->
                onCreateCircle(name, desc, cat, tag, privacy, limit, day)
                showCreateDialog = false
            }
        )
    }

    pendingJoinCircle?.let { circle ->
        CommunityGuidelinesJoinDialog(
            circle = circle,
            onDismiss = { pendingJoinCircle = null },
            onConfirmJoin = {
                onJoinCircle(circle)
                pendingJoinCircle = null
            }
        )
    }
}

@Composable
private fun CircleBrowseCard(
    circle: Circle,
    matchScore: Int?,
    matchReasons: List<String>,
    onJoinClick: () -> Unit
) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryPill(circle.categoryEnum().label)
                    if (matchScore != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "$matchScore% Match",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${circle.memberCount}/${circle.memberLimit} members",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(circle.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = circle.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (matchReasons.isNotEmpty()) {
                Text(
                    text = "Why it matches: ${matchReasons.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${circle.cityOrOnline} · ${circle.language} · ${circle.checkInDayEnum().label}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onJoinClick,
                    enabled = circle.memberCount < circle.memberLimit
                ) {
                    Text(if (circle.memberCount >= circle.memberLimit) "Full" else "Join")
                }
            }
        }
    }
}

@Composable
private fun CommunityGuidelinesJoinDialog(
    circle: Circle,
    onDismiss: () -> Unit,
    onConfirmJoin: () -> Unit
) {
    var agreed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null) },
        title = { Text("Community Guidelines") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Before joining \"${circle.name}\", please agree to Activa's safety standards:")
                Text("• Be respectful, encouraging, and constructive.", style = MaterialTheme.typography.bodySmall)
                Text("• Never share sensitive personal details or spam links.", style = MaterialTheme.typography.bodySmall)
                Text("• You can mute, block, report, or leave any Circle at any time.", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                    Text("I agree to these guidelines", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirmJoin, enabled = agreed) {
                Text("Join Circle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCircleDialog(
    defaultCategory: GoalCategory,
    defaultCheckInDay: DayOfWeekChoice,
    onDismiss: () -> Unit,
    onCreate: (String, String, GoalCategory, String, CirclePrivacy, Int, DayOfWeekChoice) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(defaultCategory) }
    var goalTag by remember { mutableStateOf(defaultCategory.defaultTag) }
    var privacy by remember { mutableStateOf(CirclePrivacy.PRIVATE) }
    var memberLimit by remember { mutableIntStateOf(6) }
    var checkInDay by remember { mutableStateOf(defaultCheckInDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Accountability Circle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Circle name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                goalTag = cat.defaultTag
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = goalTag,
                    onValueChange = { goalTag = it },
                    label = { Text("Specific focus tag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Privacy (Private by default)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CirclePrivacy.entries.forEach { p ->
                        FilterChip(
                            selected = privacy == p,
                            onClick = { privacy = p },
                            label = { Text(if (p == CirclePrivacy.PRIVATE) "Private" else "Discoverable") },
                            leadingIcon = if (p == CirclePrivacy.PRIVATE) {
                                { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }
                }
                Text("Member limit (2–6): $memberLimit", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 4, 6).forEach { lim ->
                        FilterChip(
                            selected = memberLimit == lim,
                            onClick = { memberLimit = lim },
                            label = { Text("$lim") }
                        )
                    }
                }
                Text("Weekly check-in day", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(DayOfWeekChoice.SUNDAY, DayOfWeekChoice.SATURDAY, DayOfWeekChoice.WEDNESDAY).forEach { day ->
                        FilterChip(
                            selected = checkInDay == day,
                            onClick = { checkInDay = day },
                            label = { Text(day.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 3) {
                        onCreate(name, description, category, goalTag, privacy, memberLimit, checkInDay)
                    }
                },
                enabled = name.trim().length >= 3
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
