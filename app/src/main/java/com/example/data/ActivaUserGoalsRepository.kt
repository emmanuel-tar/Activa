package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ActionStatus
import com.example.model.ActionType
import com.example.model.CommitmentLevel
import com.example.model.DayOfWeekChoice
import com.example.model.Goal
import com.example.model.GoalAction
import com.example.model.GoalCategory
import com.example.model.GoalDecision
import com.example.model.GoalStatus
import com.example.model.UserProfile
import com.example.model.WeeklyReview
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class ActivaUserGoalsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user profile observation" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoals(userId: String): Flow<List<Goal>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user goals observation" }
        val path = "users/$uid/goals"
        emitAll(
            db.collection("users").document(uid).collection("goals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Goal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoalActions(userId: String, goalId: String): Flow<List<GoalAction>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user actions observation" }
        val path = "users/$uid/goals/$goalId/actions"
        emitAll(
            db.collection("users").document(uid)
                .collection("goals").document(goalId)
                .collection("actions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GoalAction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWeeklyReviews(userId: String, goalId: String): Flow<List<WeeklyReview>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user reviews observation" }
        val path = "users/$uid/goals/$goalId/reviews"
        emitAll(
            db.collection("users").document(uid)
                .collection("goals").document(goalId)
                .collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WeeklyReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOnboardingProfile(
        name: String,
        email: String,
        categories: List<GoalCategory>,
        cityOrOnline: String,
        language: String,
        reminderHour: Int,
        reminderMinute: Int,
        reviewDay: DayOfWeekChoice,
        commitmentLevel: CommitmentLevel
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().ifBlank { "Activa Member" }.take(60)
            val cleanEmail = email.trim().take(120)
            val cleanCategories = categories.distinct().take(7).ifEmpty { listOf(GoalCategory.CAREER) }.map { it.name }
            val cleanCity = cityOrOnline.trim().ifBlank { "Online only" }.take(60)
            val cleanLang = language.trim().ifBlank { "English" }.take(40)
            val docRef = db.collection("users").document(uid)
            path = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "email" to cleanEmail,
                        "goalCategories" to cleanCategories,
                        "cityOrOnline" to cleanCity,
                        "language" to cleanLang,
                        "reminderHour" to reminderHour.coerceIn(0, 23).toLong(),
                        "reminderMinute" to reminderMinute.coerceIn(0, 59).toLong(),
                        "reviewDay" to reviewDay.name,
                        "commitmentLevel" to commitmentLevel.name,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "email" to cleanEmail,
                        "goalCategories" to cleanCategories,
                        "cityOrOnline" to cleanCity,
                        "language" to cleanLang,
                        "reminderHour" to reminderHour.coerceIn(0, 23).toLong(),
                        "reminderMinute" to reminderMinute.coerceIn(0, 59).toLong(),
                        "reviewDay" to reviewDay.name,
                        "commitmentLevel" to commitmentLevel.name,
                        "shareGoalWithCircle" to true,
                        "shareProgressWithCircle" to true,
                        "onboardingCompleted" to true,
                        "savedResourceIds" to emptyList<String>(),
                        "blockedUserIds" to emptyList<String>(),
                        "mutedUserIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        reminderHour: Int,
        reminderMinute: Int,
        reviewDay: DayOfWeekChoice,
        cityOrOnline: String,
        language: String,
        shareGoalWithCircle: Boolean,
        shareProgressWithCircle: Boolean
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "reminderHour" to reminderHour.coerceIn(0, 23).toLong(),
                    "reminderMinute" to reminderMinute.coerceIn(0, 59).toLong(),
                    "reviewDay" to reviewDay.name,
                    "cityOrOnline" to cityOrOnline.trim().ifBlank { "Online only" }.take(60),
                    "language" to language.trim().ifBlank { "English" }.take(40),
                    "shareGoalWithCircle" to shareGoalWithCircle,
                    "shareProgressWithCircle" to shareProgressWithCircle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSavedResource(resourceId: String, currentlySaved: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(resourceId.isNotBlank()) { "Resource ID cannot be blank" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val op = if (currentlySaved) FieldValue.arrayRemove(resourceId) else FieldValue.arrayUnion(resourceId)
            docRef.update(
                mapOf(
                    "savedResourceIds" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid) { "Invalid user to block" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "blockedUserIds" to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun muteUser(targetUid: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid) { "Invalid user to mute" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "mutedUserIds" to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGoalWithPlan(
        title: String,
        category: GoalCategory,
        goalTag: String,
        deadlineMillis: Long,
        successMeasure: String,
        weeklyTarget: Int,
        milestoneTitle: String,
        weeklyTasks: List<String>,
        dailyActionTitle: String,
        recoveryActionTitle: String,
        existingActiveCount: Int
    ): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(existingActiveCount < 3) { "MVP allows up to 3 active goals at once." }
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotBlank()) { "Goal title is required" }
            require(deadlineMillis > System.currentTimeMillis()) { "Deadline must be in the future" }
            val cleanMeasure = successMeasure.trim().ifBlank { "Complete target actions consistently" }.take(160)
            val cleanTag = goalTag.trim().ifBlank { category.defaultTag }.take(60)
            val cleanMilestone = milestoneTitle.trim().ifBlank { "Complete Month 1 milestone" }.take(120)
            val cleanDaily = dailyActionTitle.trim().ifBlank { "Take 1 focused step today" }.take(140)
            val cleanRecovery = recoveryActionTitle.trim().ifBlank { "Spend 5 minutes on a quick win" }.take(140)
            val cleanWeekly = weeklyTasks.map { it.trim().take(140) }.filter { it.isNotBlank() }
                .ifEmpty { listOf("Complete weekly focus block") }

            val goalsCol = db.collection("users").document(uid).collection("goals")
            val goalRef = goalsCol.document()
            path = goalRef.path

            val batch = db.batch()
            batch.set(
                goalRef,
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "category" to category.name,
                    "goalTag" to cleanTag,
                    "deadlineMillis" to deadlineMillis,
                    "successMeasure" to cleanMeasure,
                    "weeklyTarget" to weeklyTarget.coerceIn(1, 10).toLong(),
                    "status" to GoalStatus.ACTIVE.name,
                    "streakCount" to 0L,
                    "completedActionsCount" to 0L,
                    "milestoneTitle" to cleanMilestone,
                    "milestoneCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val actionsCol = goalRef.collection("actions")
            val today = DateUtils.todayIso()
            val weekEnd = DateUtils.offsetIso(7)
            val monthEnd = DateUtils.offsetIso(30)

            // Monthly milestone action
            batch.set(
                actionsCol.document(),
                mapOf(
                    "userId" to uid,
                    "goalId" to goalRef.id,
                    "title" to cleanMilestone,
                    "actionType" to ActionType.MONTHLY.name,
                    "status" to ActionStatus.PENDING.name,
                    "dueDate" to monthEnd,
                    "recoveryAction" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Weekly tasks
            cleanWeekly.take(3).forEach { taskTitle ->
                batch.set(
                    actionsCol.document(),
                    mapOf(
                        "userId" to uid,
                        "goalId" to goalRef.id,
                        "title" to taskTitle,
                        "actionType" to ActionType.WEEKLY.name,
                        "status" to ActionStatus.PENDING.name,
                        "dueDate" to weekEnd,
                        "recoveryAction" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Primary Daily Action
            batch.set(
                actionsCol.document(),
                mapOf(
                    "userId" to uid,
                    "goalId" to goalRef.id,
                    "title" to cleanDaily,
                    "actionType" to ActionType.DAILY.name,
                    "status" to ActionStatus.PENDING.name,
                    "dueDate" to today,
                    "recoveryAction" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Simplified "I'm behind" Recovery Action
            batch.set(
                actionsCol.document(),
                mapOf(
                    "userId" to uid,
                    "goalId" to goalRef.id,
                    "title" to cleanRecovery,
                    "actionType" to ActionType.DAILY.name,
                    "status" to ActionStatus.PENDING.name,
                    "dueDate" to today,
                    "recoveryAction" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(goalRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoalDetails(
        goalId: String,
        title: String,
        deadlineMillis: Long,
        successMeasure: String,
        weeklyTarget: Int,
        milestoneTitle: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank()) { "Goal ID cannot be blank" }
            val goalRef = db.collection("users").document(uid).collection("goals").document(goalId)
            path = goalRef.path
            goalRef.update(
                mapOf(
                    "title" to title.trim().take(100),
                    "deadlineMillis" to deadlineMillis,
                    "successMeasure" to successMeasure.trim().take(160),
                    "weeklyTarget" to weeklyTarget.coerceIn(1, 10).toLong(),
                    "milestoneTitle" to milestoneTitle.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoalStatus(goalId: String, newStatus: GoalStatus): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val goalRef = db.collection("users").document(uid).collection("goals").document(goalId)
            path = goalRef.path
            goalRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeActionAndAdvanceGoal(
        goal: Goal,
        action: GoalAction
    ): Result<Boolean> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val today = DateUtils.todayIso()
            if (action.typeEnum() == ActionType.DAILY &&
                action.statusEnum() == ActionStatus.COMPLETED &&
                action.completedDate == today
            ) {
                return Result.failure(IllegalStateException("Today's action is already completed."))
            }

            val goalRef = db.collection("users").document(uid).collection("goals").document(goal.id)
            val actionRef = goalRef.collection("actions").document(action.id)
            path = actionRef.path

            val batch = db.batch()
            batch.update(
                actionRef,
                mapOf(
                    "status" to ActionStatus.COMPLETED.name,
                    "completedDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val shouldIncrementStreak = goal.lastActionDate != today
            val newStreak = if (shouldIncrementStreak) goal.streakCount + 1L else goal.streakCount
            val milestoneHit = action.typeEnum() == ActionType.MONTHLY || goal.milestoneCompleted
            val goalUpdate = mutableMapOf<String, Any>(
                "completedActionsCount" to FieldValue.increment(1),
                "streakCount" to newStreak,
                "lastActionDate" to today,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (action.typeEnum() == ActionType.MONTHLY && !goal.milestoneCompleted) {
                goalUpdate["milestoneCompleted"] = true
            }
            batch.update(goalRef, goalUpdate)
            batch.commit().await()
            Result.success(milestoneHit && !goal.milestoneCompleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActionTitle(goalId: String, actionId: String, newTitle: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val clean = newTitle.trim().take(140)
            require(clean.isNotBlank()) { "Action title cannot be blank" }
            val actionRef = db.collection("users").document(uid)
                .collection("goals").document(goalId)
                .collection("actions").document(actionId)
            path = actionRef.path
            actionRef.update(
                mapOf(
                    "title" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun snoozeGoalReminder(goalId: String, snoozeUntilMillis: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val goalRef = db.collection("users").document(uid).collection("goals").document(goalId)
            path = goalRef.path
            goalRef.update(
                mapOf(
                    "snoozedUntilMillis" to snoozeUntilMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWeeklyReview(
        goalId: String,
        completedSummary: String,
        blockers: String,
        nextPriority: String,
        decision: GoalDecision,
        actionsCompletedThisWeek: Long,
        updatedWeeklyTaskId: String?,
        updatedWeeklyTaskTitle: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val weekKey = DateUtils.currentWeekKey()
            val goalRef = db.collection("users").document(uid).collection("goals").document(goalId)
            val reviewRef = goalRef.collection("reviews").document("rev_${weekKey.replace("-", "_")}")
            path = reviewRef.path

            val batch = db.batch()
            val existingReview = reviewRef.get().await()
            if (existingReview.exists()) {
                batch.update(
                    reviewRef,
                    mapOf(
                        "completedSummary" to completedSummary.trim().ifBlank { "Reviewed progress" }.take(500),
                        "blockers" to blockers.trim().take(500),
                        "nextPriority" to nextPriority.trim().ifBlank { "Stay consistent" }.take(300),
                        "goalDecision" to decision.name,
                        "actionsCompletedThisWeek" to actionsCompletedThisWeek.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    reviewRef,
                    mapOf(
                        "userId" to uid,
                        "goalId" to goalId,
                        "weekKey" to weekKey,
                        "completedSummary" to completedSummary.trim().ifBlank { "Reviewed progress" }.take(500),
                        "blockers" to blockers.trim().take(500),
                        "nextPriority" to nextPriority.trim().ifBlank { "Stay consistent" }.take(300),
                        "goalDecision" to decision.name,
                        "actionsCompletedThisWeek" to actionsCompletedThisWeek.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (decision == GoalDecision.PAUSE) {
                batch.update(
                    goalRef,
                    mapOf("status" to GoalStatus.PAUSED.name, "updatedAt" to FieldValue.serverTimestamp())
                )
            } else if (decision == GoalDecision.CLOSE) {
                batch.update(
                    goalRef,
                    mapOf("status" to GoalStatus.CLOSED.name, "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            if (!updatedWeeklyTaskId.isNullOrBlank() && !updatedWeeklyTaskTitle.isNullOrBlank()) {
                val taskRef = goalRef.collection("actions").document(updatedWeeklyTaskId)
                batch.update(
                    taskRef,
                    mapOf(
                        "title" to updatedWeeklyTaskTitle.trim().take(140),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
