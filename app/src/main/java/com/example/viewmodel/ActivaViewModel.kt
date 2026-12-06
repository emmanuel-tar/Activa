package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivaCirclesResourcesRepository
import com.example.data.ActivaUserGoalsRepository
import com.example.data.CuratedCatalog
import com.example.data.UiState
import com.example.data.unwrapFirestoreError
import com.example.model.Circle
import com.example.model.CircleCheckin
import com.example.model.CircleMatchResult
import com.example.model.CircleMatcher
import com.example.model.CircleMember
import com.example.model.CirclePrivacy
import com.example.model.CommitmentLevel
import com.example.model.DayOfWeekChoice
import com.example.model.EncouragementReaction
import com.example.model.Goal
import com.example.model.GoalAction
import com.example.model.GoalCategory
import com.example.model.GoalDecision
import com.example.model.GoalStatus
import com.example.model.GroupChallenge
import com.example.model.ReportStatus
import com.example.model.ReportTargetType
import com.example.model.ResourceItem
import com.example.model.ResourceKind
import com.example.model.SafetyReport
import com.example.model.UserProfile
import com.example.model.WeeklyReview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ActivaEvent {
    data class Snackbar(val message: String) : ActivaEvent
    data class MilestoneCelebration(val milestoneTitle: String) : ActivaEvent
    data class GoalCreated(val goalId: String) : ActivaEvent
    data class CircleJoined(val circleId: String) : ActivaEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ActivaViewModel(
    private val userRepo: ActivaUserGoalsRepository,
    private val circleRepo: ActivaCirclesResourcesRepository,
    val currentUserId: String,
    val userEmail: String,
    val initialDisplayName: String,
    val isPlatformAdmin: Boolean
) : ViewModel() {

    private val _events = MutableSharedFlow<ActivaEvent>()
    val events = _events.asSharedFlow()

    private val _selectedGoalId = MutableStateFlow<String?>(null)
    val selectedGoalId: StateFlow<String?> = _selectedGoalId.asStateFlow()

    private val _selectedCircleId = MutableStateFlow<String?>(null)
    val selectedCircleId: StateFlow<String?> = _selectedCircleId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        userRepo.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val goalsState: StateFlow<UiState<List<Goal>>> =
        userRepo.observeGoals(currentUserId)
            .map<List<Goal>, UiState<List<Goal>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load goals"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeGoal: StateFlow<Goal?> = combine(goalsState, _selectedGoalId) { state, selectedId ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        list.firstOrNull { it.id == selectedId }
            ?: list.firstOrNull { it.statusEnum() == GoalStatus.ACTIVE }
            ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeGoalActions: StateFlow<List<GoalAction>> = activeGoal
        .flatMapLatest { goal ->
            if (goal == null) flowOf(emptyList())
            else userRepo.observeGoalActions(currentUserId, goal.id).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeGoalReviews: StateFlow<List<WeeklyReview>> = activeGoal
        .flatMapLatest { goal ->
            if (goal == null) flowOf(emptyList())
            else userRepo.observeWeeklyReviews(currentUserId, goal.id).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myCircles: StateFlow<List<Circle>> =
        circleRepo.observeMyCircles(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val discoverableCircles: StateFlow<List<Circle>> =
        circleRepo.observeDiscoverableCircles()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recommendedCircles: StateFlow<List<CircleMatchResult>> = combine(
        discoverableCircles,
        userProfileState,
        activeGoal
    ) { circles, profileState, goal ->
        val profile = (profileState as? UiState.Success)?.data ?: return@combine emptyList()
        CircleMatcher.recommendCircles(circles, profile, goal, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedCircle: StateFlow<Circle?> = combine(myCircles, discoverableCircles, _selectedCircleId) { mine, disc, id ->
        if (id == null) null
        else mine.firstOrNull { it.id == id } ?: disc.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val selectedCircleMembers: StateFlow<List<CircleMember>> = selectedCircle
        .flatMapLatest { circle ->
            if (circle == null || currentUserId !in circle.memberUids) flowOf(emptyList())
            else circleRepo.observeCircleMembers(circle.id).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedCircleCheckins: StateFlow<List<CircleCheckin>> = selectedCircle
        .flatMapLatest { circle ->
            if (circle == null || currentUserId !in circle.memberUids) flowOf(emptyList())
            else circleRepo.observeCircleCheckins(circle.id).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedCircleChallenges: StateFlow<List<GroupChallenge>> = selectedCircle
        .flatMapLatest { circle ->
            if (circle == null || currentUserId !in circle.memberUids) flowOf(emptyList())
            else circleRepo.observeCircleChallenges(circle.id).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val resourcesFeed: StateFlow<List<ResourceItem>> =
        circleRepo.observeResources()
            .map { remote ->
                val remoteIds = remote.map { it.title.lowercase() }.toSet()
                remote + CuratedCatalog.starterResources.filter { it.title.lowercase() !in remoteIds }
            }
            .catch { emit(CuratedCatalog.starterResources) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CuratedCatalog.starterResources)

    val adminReports: StateFlow<List<SafetyReport>> =
        if (isPlatformAdmin) {
            circleRepo.observeAdminReports()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    fun selectGoal(goalId: String) {
        _selectedGoalId.value = goalId
    }

    fun selectCircle(circleId: String) {
        _selectedCircleId.value = circleId
    }

    fun completeOnboarding(
        name: String,
        categories: List<GoalCategory>,
        cityOrOnline: String,
        language: String,
        reminderHour: Int,
        reminderMinute: Int,
        reviewDay: DayOfWeekChoice,
        commitmentLevel: CommitmentLevel
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            userRepo.saveOnboardingProfile(
                name = name,
                email = userEmail,
                categories = categories,
                cityOrOnline = cityOrOnline,
                language = language,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                reviewDay = reviewDay,
                commitmentLevel = commitmentLevel
            ).onSuccess {
                circleRepo.logAnalyticsEvent("ONBOARDING_COMPLETED", categories.joinToString(",") { it.name })
                _events.emit(ActivaEvent.Snackbar("Profile ready! Create your first goal."))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Failed to save profile"))
            }
            _isBusy.value = false
        }
    }

    fun updateSettings(
        reminderHour: Int,
        reminderMinute: Int,
        reviewDay: DayOfWeekChoice,
        cityOrOnline: String,
        language: String,
        shareGoalWithCircle: Boolean,
        shareProgressWithCircle: Boolean
    ) {
        viewModelScope.launch {
            userRepo.updateProfileSettings(
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                reviewDay = reviewDay,
                cityOrOnline = cityOrOnline,
                language = language,
                shareGoalWithCircle = shareGoalWithCircle,
                shareProgressWithCircle = shareProgressWithCircle
            ).onSuccess {
                _events.emit(ActivaEvent.Snackbar("Preferences updated"))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Failed to update settings"))
            }
        }
    }

    fun createGoal(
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
    ) {
        viewModelScope.launch {
            val existingActive = ((goalsState.value as? UiState.Success)?.data ?: emptyList())
                .count { it.statusEnum() == GoalStatus.ACTIVE }
            _isBusy.value = true
            userRepo.createGoalWithPlan(
                title = title,
                category = category,
                goalTag = goalTag,
                deadlineMillis = deadlineMillis,
                successMeasure = successMeasure,
                weeklyTarget = weeklyTarget,
                milestoneTitle = milestoneTitle,
                weeklyTasks = weeklyTasks,
                dailyActionTitle = dailyActionTitle,
                recoveryActionTitle = recoveryActionTitle,
                existingActiveCount = existingActive
            ).onSuccess { newGoalId ->
                _selectedGoalId.value = newGoalId
                circleRepo.logAnalyticsEvent("GOAL_CREATED", category.name)
                _events.emit(ActivaEvent.GoalCreated(newGoalId))
                _events.emit(ActivaEvent.Snackbar("Goal & action plan created!"))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Could not create goal"))
            }
            _isBusy.value = false
        }
    }

    fun editGoal(
        goalId: String,
        title: String,
        deadlineMillis: Long,
        successMeasure: String,
        weeklyTarget: Int,
        milestoneTitle: String
    ) {
        viewModelScope.launch {
            userRepo.updateGoalDetails(goalId, title, deadlineMillis, successMeasure, weeklyTarget, milestoneTitle)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("Goal updated")) }
                .onFailure { _events.emit(ActivaEvent.Snackbar(it.localizedMessage ?: "Update failed")) }
        }
    }

    fun changeGoalStatus(goalId: String, status: GoalStatus) {
        viewModelScope.launch {
            userRepo.updateGoalStatus(goalId, status)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("Goal marked ${status.label}")) }
                .onFailure { _events.emit(ActivaEvent.Snackbar(it.localizedMessage ?: "Failed to update status")) }
        }
    }

    fun completeAction(goal: Goal, action: GoalAction) {
        viewModelScope.launch {
            userRepo.completeActionAndAdvanceGoal(goal, action)
                .onSuccess { milestoneCompleted ->
                    circleRepo.logAnalyticsEvent("ACTION_COMPLETED", action.actionType)
                    if (milestoneCompleted) {
                        _events.emit(ActivaEvent.MilestoneCelebration(goal.milestoneTitle))
                    } else {
                        _events.emit(ActivaEvent.Snackbar("Action completed! Momentum kept."))
                    }
                }
                .onFailure { err ->
                    _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Could not complete action"))
                }
        }
    }

    fun snoozeReminder(goalId: String, hours: Int, snoozeUntilMillis: Long) {
        viewModelScope.launch {
            userRepo.snoozeGoalReminder(goalId, snoozeUntilMillis)
                .onSuccess {
                    circleRepo.logAnalyticsEvent("REMINDER_SNOOZED", "${hours}h")
                    _events.emit(ActivaEvent.Snackbar("Reminder snoozed for ${hours}h"))
                }
                .onFailure { _events.emit(ActivaEvent.Snackbar(it.localizedMessage ?: "Snooze failed")) }
        }
    }

    fun submitWeeklyReview(
        goal: Goal,
        completedSummary: String,
        blockers: String,
        nextPriority: String,
        decision: GoalDecision,
        actionsCompletedThisWeek: Long,
        updatedWeeklyTaskId: String?,
        updatedWeeklyTaskTitle: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            userRepo.submitWeeklyReview(
                goalId = goal.id,
                completedSummary = completedSummary,
                blockers = blockers,
                nextPriority = nextPriority,
                decision = decision,
                actionsCompletedThisWeek = actionsCompletedThisWeek,
                updatedWeeklyTaskId = updatedWeeklyTaskId,
                updatedWeeklyTaskTitle = updatedWeeklyTaskTitle
            ).onSuccess {
                circleRepo.logAnalyticsEvent("WEEKLY_REVIEW_COMPLETED", decision.name)
                _events.emit(ActivaEvent.Snackbar("Weekly review saved! Next review scheduled."))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Review save failed"))
            }
            _isBusy.value = false
        }
    }

    fun toggleSavedResource(resource: ResourceItem) {
        viewModelScope.launch {
            val saved = ((userProfileState.value as? UiState.Success)?.data?.savedResourceIds ?: emptyList())
            val currentlySaved = resource.id in saved
            userRepo.toggleSavedResource(resource.id, currentlySaved)
                .onSuccess {
                    _events.emit(
                        ActivaEvent.Snackbar(
                            if (currentlySaved) "Removed from My Resources" else "Saved to My Resources"
                        )
                    )
                }
        }
    }

    fun trackResourceClick(resource: ResourceItem) {
        viewModelScope.launch {
            circleRepo.logAnalyticsEvent("RESOURCE_CLICKED", resource.id)
        }
    }

    fun createCircle(
        name: String,
        description: String,
        category: GoalCategory,
        goalTag: String,
        privacy: CirclePrivacy,
        memberLimit: Int,
        checkInDay: DayOfWeekChoice
    ) {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val goal = activeGoal.value
            val existingCats = myCircles.value.map { it.goalCategory }.toSet()
            _isBusy.value = true
            circleRepo.createCircle(
                name = name,
                description = description,
                category = category,
                goalTag = goalTag,
                privacy = privacy,
                memberLimit = memberLimit,
                checkInDay = checkInDay,
                commitmentLevel = profile?.commitmentEnum() ?: CommitmentLevel.STEADY,
                cityOrOnline = profile?.cityOrOnline ?: "Online only",
                language = profile?.language ?: "English",
                displayName = profile?.name ?: initialDisplayName,
                goalTitle = if (profile?.shareGoalWithCircle != false) goal?.title ?: "" else "Private goal",
                weeklyTarget = (goal?.weeklyTarget ?: 5L).toInt(),
                shareProgress = profile?.shareProgressWithCircle ?: true,
                existingCircleCategories = existingCats
            ).onSuccess { id ->
                _selectedCircleId.value = id
                circleRepo.logAnalyticsEvent("CIRCLE_JOINED", category.name)
                _events.emit(ActivaEvent.CircleJoined(id))
                _events.emit(ActivaEvent.Snackbar("Circle created! Share the invite code with peers."))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Failed to create Circle"))
            }
            _isBusy.value = false
        }
    }

    fun joinCircle(circle: Circle) {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val goal = activeGoal.value
            val existingCats = myCircles.value.map { it.goalCategory }.toSet()
            _isBusy.value = true
            circleRepo.joinCircle(
                circle = circle,
                displayName = profile?.name ?: initialDisplayName,
                goalTitle = if (profile?.shareGoalWithCircle != false) goal?.title ?: "" else "Private goal",
                weeklyTarget = (goal?.weeklyTarget ?: 5L).toInt(),
                weeklyCompleted = goal?.completedActionsCount ?: 0L,
                streakCount = goal?.streakCount ?: 0L,
                shareProgress = profile?.shareProgressWithCircle ?: true,
                existingCircleCategories = existingCats
            ).onSuccess {
                _selectedCircleId.value = circle.id
                circleRepo.logAnalyticsEvent("CIRCLE_JOINED", circle.goalCategory)
                _events.emit(ActivaEvent.CircleJoined(circle.id))
                _events.emit(ActivaEvent.Snackbar("Joined ${circle.name}!"))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Could not join Circle"))
            }
            _isBusy.value = false
        }
    }

    fun joinByInviteCode(code: String) {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val goal = activeGoal.value
            val existingCats = myCircles.value.map { it.goalCategory }.toSet()
            _isBusy.value = true
            circleRepo.joinCircleByIdOrInvite(
                circleIdOrCode = code,
                displayName = profile?.name ?: initialDisplayName,
                goalTitle = if (profile?.shareGoalWithCircle != false) goal?.title ?: "" else "Private goal",
                weeklyTarget = (goal?.weeklyTarget ?: 5L).toInt(),
                weeklyCompleted = goal?.completedActionsCount ?: 0L,
                streakCount = goal?.streakCount ?: 0L,
                shareProgress = profile?.shareProgressWithCircle ?: true,
                existingCircleCategories = existingCats
            ).onSuccess { id ->
                _selectedCircleId.value = id
                circleRepo.logAnalyticsEvent("CIRCLE_JOINED", "invite_code")
                _events.emit(ActivaEvent.CircleJoined(id))
                _events.emit(ActivaEvent.Snackbar("Joined Circle via invite!"))
            }.onFailure { err ->
                _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Invalid invite code"))
            }
            _isBusy.value = false
        }
    }

    fun leaveCircle(circle: Circle) {
        viewModelScope.launch {
            circleRepo.leaveCircle(circle)
                .onSuccess {
                    circleRepo.logAnalyticsEvent("CIRCLE_LEFT", circle.goalCategory)
                    _selectedCircleId.value = null
                    _events.emit(ActivaEvent.Snackbar("Left ${circle.name}"))
                }
                .onFailure { err ->
                    _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Could not leave Circle"))
                }
        }
    }

    fun submitCircleCheckin(
        circle: Circle,
        completedActions: String,
        blockers: String,
        nextPriority: String
    ) {
        viewModelScope.launch {
            val name = (userProfileState.value as? UiState.Success)?.data?.name ?: initialDisplayName
            circleRepo.submitCircleCheckin(circle, name, completedActions, blockers, nextPriority)
                .onSuccess {
                    circleRepo.logAnalyticsEvent("CHECKIN_SUBMITTED", circle.id)
                    _events.emit(ActivaEvent.Snackbar("Weekly check-in posted!"))
                }
                .onFailure { err ->
                    _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Check-in failed"))
                }
        }
    }

    fun reactToCheckin(circleId: String, checkin: CircleCheckin, reaction: EncouragementReaction) {
        viewModelScope.launch {
            circleRepo.reactToCheckin(circleId, checkin, reaction)
                .onSuccess {
                    circleRepo.logAnalyticsEvent("ENCOURAGEMENT_SENT", reaction.name)
                    _events.emit(ActivaEvent.Snackbar("Sent \"${reaction.label}\""))
                }
        }
    }

    fun createChallenge(circle: Circle, name: String, targetAction: String, durationDays: Int) {
        viewModelScope.launch {
            circleRepo.createGroupChallenge(circle, name, targetAction, durationDays)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("$durationDays-day challenge started!")) }
                .onFailure { err -> _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Failed to start challenge")) }
        }
    }

    fun toggleChallengeOptIn(circleId: String, challenge: GroupChallenge, join: Boolean) {
        viewModelScope.launch {
            circleRepo.toggleChallengeParticipation(circleId, challenge, join)
                .onSuccess {
                    circleRepo.logAnalyticsEvent(if (join) "CHALLENGE_JOINED" else "CHALLENGE_OPT_OUT", challenge.id)
                    _events.emit(
                        ActivaEvent.Snackbar(if (join) "Joined challenge!" else "Opted out of challenge")
                    )
                }
        }
    }

    fun checkInChallengeToday(circleId: String, challenge: GroupChallenge) {
        viewModelScope.launch {
            circleRepo.markChallengeDailyParticipation(circleId, challenge)
                .onSuccess {
                    circleRepo.logAnalyticsEvent("CHALLENGE_CHECKIN", challenge.id)
                    _events.emit(ActivaEvent.Snackbar("Today's challenge participation marked!"))
                }
                .onFailure { err -> _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Check-in failed")) }
        }
    }

    fun reportContent(
        targetType: ReportTargetType,
        targetId: String,
        circleId: String?,
        reason: String,
        details: String
    ) {
        viewModelScope.launch {
            circleRepo.submitSafetyReport(targetType, targetId, circleId, reason, details)
                .onSuccess {
                    circleRepo.logAnalyticsEvent("REPORT_SUBMITTED", targetType.name)
                    _events.emit(ActivaEvent.Snackbar("Report submitted to moderation queue."))
                }
                .onFailure { err -> _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Report failed")) }
        }
    }

    fun blockUser(targetUid: String) {
        viewModelScope.launch {
            userRepo.blockUser(targetUid)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("User blocked. You won't see their content.")) }
        }
    }

    fun muteUser(targetUid: String) {
        viewModelScope.launch {
            userRepo.muteUser(targetUid)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("User muted.")) }
        }
    }

    fun adminPublishResource(
        title: String,
        description: String,
        category: GoalCategory,
        resourceType: String,
        kind: ResourceKind,
        link: String,
        locationRelevance: String
    ) {
        viewModelScope.launch {
            circleRepo.publishResource(title, description, category, resourceType, kind, link, locationRelevance)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("Published to Discover feed")) }
                .onFailure { err -> _events.emit(ActivaEvent.Snackbar(err.localizedMessage ?: "Publish failed")) }
        }
    }

    fun adminResolveReport(reportId: String, status: ReportStatus) {
        viewModelScope.launch {
            circleRepo.updateReportStatus(reportId, status)
                .onSuccess { _events.emit(ActivaEvent.Snackbar("Report updated to ${status.name}")) }
        }
    }
}
