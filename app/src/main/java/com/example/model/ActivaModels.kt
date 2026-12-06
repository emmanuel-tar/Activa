package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.abs

inline fun <reified T : Enum<T>> safeEnum(raw: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default

enum class GoalCategory(val label: String, val defaultTag: String) {
    CAREER("Career", "IT Support & Tech"),
    BUSINESS("Business", "Small Business Growth"),
    EDUCATION("Education", "Certifications & Exams"),
    FITNESS("Fitness", "Daily Movement"),
    FINANCE("Finance", "Savings & Budgeting"),
    PERSONAL_GROWTH("Personal Growth", "Habits & Focus"),
    CREATIVE("Creative", "Writing & Design")
}

enum class CommitmentLevel(val label: String, val weeklyActionsSuggested: Int) {
    LIGHT("Light (15 min/day)", 3),
    STEADY("Steady (30 min/day)", 5),
    INTENSIVE("Intensive (60 min/day)", 7)
}

enum class DayOfWeekChoice(val label: String) {
    SUNDAY("Sunday"),
    MONDAY("Monday"),
    TUESDAY("Tuesday"),
    WEDNESDAY("Wednesday"),
    THURSDAY("Thursday"),
    FRIDAY("Friday"),
    SATURDAY("Saturday")
}

enum class GoalStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    CLOSED("Closed")
}

enum class ActionType(val label: String) {
    DAILY("Daily Action"),
    WEEKLY("Weekly Task"),
    MONTHLY("Monthly Milestone")
}

enum class ActionStatus {
    PENDING,
    COMPLETED,
    MISSED
}

enum class GoalDecision(val label: String) {
    KEEP("Keep plan"),
    ADJUST("Adjust weekly action"),
    PAUSE("Pause goal"),
    CLOSE("Close goal")
}

enum class CirclePrivacy(val label: String) {
    PRIVATE("Private (Invite only)"),
    DISCOVERABLE("Discoverable in Activa")
}

enum class EncouragementReaction(val label: String) {
    KEEP_GOING("Keep going"),
    WELL_DONE("Well done"),
    ROOTING_FOR_YOU("I'm rooting for you")
}

enum class ResourceKind(val label: String) {
    RESOURCE("Resource"),
    OPPORTUNITY("Opportunity")
}

enum class ReportTargetType {
    MEMBER,
    CIRCLE,
    CHECKIN
}

enum class ReportStatus {
    OPEN,
    REVIEWED,
    RESOLVED
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val goalCategories: List<String> = emptyList(),
    val cityOrOnline: String = "Online only",
    val language: String = "English",
    val reminderHour: Long = 8L,
    val reminderMinute: Long = 0L,
    val reviewDay: String = DayOfWeekChoice.SUNDAY.name,
    val commitmentLevel: String = CommitmentLevel.STEADY.name,
    val shareGoalWithCircle: Boolean = true,
    val shareProgressWithCircle: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val savedResourceIds: List<String> = emptyList(),
    val blockedUserIds: List<String> = emptyList(),
    val mutedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun primaryCategory(): GoalCategory =
        safeEnum(goalCategories.firstOrNull() ?: "", GoalCategory.CAREER)

    fun commitmentEnum(): CommitmentLevel =
        safeEnum(commitmentLevel, CommitmentLevel.STEADY)

    fun reviewDayEnum(): DayOfWeekChoice =
        safeEnum(reviewDay, DayOfWeekChoice.SUNDAY)
}

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = GoalCategory.CAREER.name,
    val goalTag: String = "",
    val deadlineMillis: Long = 0L,
    val successMeasure: String = "",
    val weeklyTarget: Long = 5L,
    val status: String = GoalStatus.ACTIVE.name,
    val streakCount: Long = 0L,
    val completedActionsCount: Long = 0L,
    val lastActionDate: String? = null,
    val snoozedUntilMillis: Long? = null,
    val milestoneTitle: String = "",
    val milestoneCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): GoalCategory = safeEnum(category, GoalCategory.CAREER)
    fun statusEnum(): GoalStatus = safeEnum(status, GoalStatus.ACTIVE)

    fun progressPercent(): Int {
        val targetTotal = (weeklyTarget * 4L).coerceAtLeast(4L)
        val raw = ((completedActionsCount.toFloat() / targetTotal.toFloat()) * 100f).toInt()
        return if (statusEnum() == GoalStatus.COMPLETED) 100 else raw.coerceIn(0, 100)
    }

    fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Long {
        if (deadlineMillis <= nowMillis) return 0L
        return ((deadlineMillis - nowMillis) / 86_400_000L).coerceAtLeast(0L)
    }
}

@Keep
@IgnoreExtraProperties
data class GoalAction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goalId: String = "",
    val title: String = "",
    val actionType: String = ActionType.DAILY.name,
    val status: String = ActionStatus.PENDING.name,
    val dueDate: String = "",
    val completedDate: String? = null,
    val recoveryAction: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): ActionType = safeEnum(actionType, ActionType.DAILY)
    fun statusEnum(): ActionStatus = safeEnum(status, ActionStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class WeeklyReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goalId: String = "",
    val weekKey: String = "",
    val completedSummary: String = "",
    val blockers: String = "",
    val nextPriority: String = "",
    val goalDecision: String = GoalDecision.KEEP.name,
    val actionsCompletedThisWeek: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun decisionEnum(): GoalDecision = safeEnum(goalDecision, GoalDecision.KEEP)
}

@Keep
@IgnoreExtraProperties
data class Circle(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val goalCategory: String = GoalCategory.CAREER.name,
    val goalTag: String = "",
    val privacySetting: String = CirclePrivacy.PRIVATE.name,
    val discoverable: Boolean = false,
    val memberLimit: Long = 6L,
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val blockedUids: List<String> = emptyList(),
    val checkInDay: String = DayOfWeekChoice.SUNDAY.name,
    val commitmentLevel: String = CommitmentLevel.STEADY.name,
    val cityOrOnline: String = "Online only",
    val language: String = "English",
    val inviteCode: String = "",
    val adminUserId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): GoalCategory = safeEnum(goalCategory, GoalCategory.CAREER)
    fun privacyEnum(): CirclePrivacy = safeEnum(privacySetting, CirclePrivacy.PRIVATE)
    fun checkInDayEnum(): DayOfWeekChoice = safeEnum(checkInDay, DayOfWeekChoice.SUNDAY)
    fun commitmentEnum(): CommitmentLevel = safeEnum(commitmentLevel, CommitmentLevel.STEADY)
}

@Keep
@IgnoreExtraProperties
data class CircleMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val circleId: String = "",
    val displayName: String = "",
    val goalTitle: String = "",
    val weeklyTarget: Long = 5L,
    val weeklyCompleted: Long = 0L,
    val streakCount: Long = 0L,
    val shareProgress: Boolean = true,
    val role: String = "MEMBER",
    val status: String = "ACTIVE",
    val circleMemberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CircleCheckin(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val weekKey: String = "",
    val completedActions: String = "",
    val blockers: String = "",
    val nextPriority: String = "",
    val reactions: Map<String, String> = emptyMap(),
    val circleMemberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupChallenge(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val createdByUid: String = "",
    val name: String = "",
    val goalCategory: String = GoalCategory.CAREER.name,
    val targetAction: String = "",
    val durationDays: Long = 7L,
    val startDate: String = "",
    val endDate: String = "",
    val status: String = "ACTIVE",
    val participantUids: List<String> = emptyList(),
    val dailyCheckins: Map<String, Boolean> = emptyMap(),
    val circleMemberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResourceItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = GoalCategory.CAREER.name,
    val resourceType: String = "GUIDE",
    val kind: String = ResourceKind.RESOURCE.name,
    val link: String = "",
    val locationRelevance: String = "Online",
    val published: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): GoalCategory = safeEnum(category, GoalCategory.CAREER)
    fun kindEnum(): ResourceKind = safeEnum(kind, ResourceKind.RESOURCE)
}

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = ReportTargetType.MEMBER.name,
    val targetId: String = "",
    val circleId: String? = null,
    val reason: String = "",
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CircleMatchResult(
    val circle: Circle,
    val score: Int,
    val reasons: List<String>
)

/**
 * Rules-based Circle matching algorithm (Feature 10):
 * Match Score = (Goal Fit * 35) + (Timeline Fit * 20) + (Commitment Fit * 15)
 *             + (Location Fit * 10) + (Language Fit * 10) + (Check-in Fit * 10)
 */
object CircleMatcher {
    fun scoreCircle(
        circle: Circle,
        userProfile: UserProfile,
        primaryGoal: Goal?
    ): CircleMatchResult {
        val reasons = mutableListOf<String>()

        val userCategories = userProfile.goalCategories.toSet()
        val goalCat = primaryGoal?.category ?: userProfile.primaryCategory().name
        val goalFit = when {
            circle.goalCategory == goalCat &&
                !primaryGoal?.goalTag.isNullOrBlank() &&
                circle.goalTag.equals(primaryGoal.goalTag, ignoreCase = true) -> {
                reasons.add("Exact match for ${circle.goalTag}")
                1.0
            }
            circle.goalCategory == goalCat || circle.goalCategory in userCategories -> {
                reasons.add("Same ${circle.categoryEnum().label} focus")
                0.85
            }
            else -> 0.2
        }

        val timelineFit = if (primaryGoal != null) {
            val days = primaryGoal.daysRemaining()
            if (days in 14..210) {
                reasons.add("Aligned timeline")
                1.0
            } else 0.7
        } else 0.8

        val commitmentFit = if (circle.commitmentLevel == userProfile.commitmentLevel) {
            reasons.add("${circle.commitmentEnum().label.substringBefore(" ")} pace")
            1.0
        } else {
            val levels = CommitmentLevel.entries.map { it.name }
            val diff = abs(levels.indexOf(circle.commitmentLevel) - levels.indexOf(userProfile.commitmentLevel))
            if (diff == 1) 0.6 else 0.3
        }

        val locationFit = when {
            circle.cityOrOnline.equals(userProfile.cityOrOnline, ignoreCase = true) -> {
                reasons.add("${circle.cityOrOnline} community")
                1.0
            }
            circle.cityOrOnline.equals("Online only", ignoreCase = true) ||
                userProfile.cityOrOnline.equals("Online only", ignoreCase = true) -> 0.8
            else -> 0.4
        }

        val languageFit = if (circle.language.equals(userProfile.language, ignoreCase = true)) {
            1.0
        } else 0.2

        val checkInFit = if (circle.checkInDay == userProfile.reviewDay) {
            reasons.add("${circle.checkInDayEnum().label} check-ins")
            1.0
        } else 0.5

        val score = (
            (goalFit * 35.0) +
                (timelineFit * 20.0) +
                (commitmentFit * 15.0) +
                (locationFit * 10.0) +
                (languageFit * 10.0) +
                (checkInFit * 10.0)
            ).toInt().coerceIn(0, 100)

        return CircleMatchResult(
            circle = circle,
            score = score,
            reasons = reasons.take(3)
        )
    }

    fun recommendCircles(
        circles: List<Circle>,
        userProfile: UserProfile,
        primaryGoal: Goal?,
        currentUserId: String
    ): List<CircleMatchResult> {
        val blocked = userProfile.blockedUserIds.toSet()
        return circles
            .asSequence()
            .filter { circle ->
                circle.discoverable &&
                    circle.memberCount < circle.memberLimit &&
                    currentUserId !in circle.memberUids &&
                    currentUserId !in circle.blockedUids &&
                    circle.memberUids.none { it in blocked }
            }
            .map { scoreCircle(it, userProfile, primaryGoal) }
            .filter { it.score >= 75 }
            .sortedByDescending { it.score }
            .take(5)
            .toList()
    }
}
