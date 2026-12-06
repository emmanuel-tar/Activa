package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Circle
import com.example.model.CircleCheckin
import com.example.model.CircleMember
import com.example.model.CirclePrivacy
import com.example.model.CommitmentLevel
import com.example.model.DayOfWeekChoice
import com.example.model.EncouragementReaction
import com.example.model.GoalCategory
import com.example.model.GroupChallenge
import com.example.model.ReportStatus
import com.example.model.ReportTargetType
import com.example.model.ResourceItem
import com.example.model.ResourceKind
import com.example.model.SafetyReport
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
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class ActivaCirclesResourcesRepository(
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

    fun observeMyCircles(userId: String): Flow<List<Circle>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Refusing cross-user circle query" }
        val path = "circles"
        emitAll(
            db.collection("circles")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeDiscoverableCircles(): Flow<List<Circle>> = flow {
        val uid = requireUserId()
        val path = "circles"
        emitAll(
            db.collection("circles")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeCircleMembers(circleId: String): Flow<List<CircleMember>> = flow {
        val uid = requireUserId()
        val path = "circles/$circleId/members"
        emitAll(
            db.collection("circles").document(circleId).collection("members")
                .whereArrayContains("circleMemberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CircleMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeCircleCheckins(circleId: String): Flow<List<CircleCheckin>> = flow {
        val uid = requireUserId()
        val path = "circles/$circleId/checkins"
        emitAll(
            db.collection("circles").document(circleId).collection("checkins")
                .whereArrayContains("circleMemberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CircleCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeCircleChallenges(circleId: String): Flow<List<GroupChallenge>> = flow {
        val uid = requireUserId()
        val path = "circles/$circleId/challenges"
        emitAll(
            db.collection("circles").document(circleId).collection("challenges")
                .whereArrayContains("circleMemberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupChallenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeResources(): Flow<List<ResourceItem>> = flow {
        val uid = requireUserId()
        val path = "resources"
        emitAll(
            db.collection("resources")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ResourceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeAdminReports(): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createCircle(
        name: String,
        description: String,
        category: GoalCategory,
        goalTag: String,
        privacy: CirclePrivacy,
        memberLimit: Int,
        checkInDay: DayOfWeekChoice,
        commitmentLevel: CommitmentLevel,
        cityOrOnline: String,
        language: String,
        displayName: String,
        goalTitle: String,
        weeklyTarget: Int,
        shareProgress: Boolean,
        existingCircleCategories: Set<String>
    ): Result<String> {
        var path = "circles"
        return try {
            val uid = requireUserId()
            require(category.name !in existingCircleCategories) {
                "MVP allows joining or creating one Circle per goal category."
            }
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 3) { "Circle name must be at least 3 characters" }
            val cleanDesc = description.trim().ifBlank { "Accountability circle for ${category.label}" }.take(300)
            val limit = memberLimit.coerceIn(2, 6).toLong()
            val inviteCode = "ACT" + uid.take(3).uppercase(Locale.US) + (100..999).random()

            val circleRef = db.collection("circles").document()
            path = circleRef.path
            val memberRef = circleRef.collection("members").document(uid)

            val batch = db.batch()
            batch.set(
                circleRef,
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "goalCategory" to category.name,
                    "goalTag" to goalTag.trim().ifBlank { category.defaultTag }.take(60),
                    "privacySetting" to privacy.name,
                    "discoverable" to (privacy == CirclePrivacy.DISCOVERABLE),
                    "memberLimit" to limit,
                    "memberUids" to listOf(uid),
                    "memberCount" to 1L,
                    "blockedUids" to emptyList<String>(),
                    "checkInDay" to checkInDay.name,
                    "commitmentLevel" to commitmentLevel.name,
                    "cityOrOnline" to cityOrOnline.trim().ifBlank { "Online only" }.take(60),
                    "language" to language.trim().ifBlank { "English" }.take(40),
                    "inviteCode" to inviteCode,
                    "adminUserId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "userId" to uid,
                    "circleId" to circleRef.id,
                    "displayName" to displayName.trim().ifBlank { "Member" }.take(60),
                    "goalTitle" to goalTitle.trim().take(100),
                    "weeklyTarget" to weeklyTarget.coerceIn(1, 10).toLong(),
                    "weeklyCompleted" to 0L,
                    "streakCount" to 0L,
                    "shareProgress" to shareProgress,
                    "role" to "ADMIN",
                    "status" to "ACTIVE",
                    "circleMemberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(circleRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCircle(
        circle: Circle,
        displayName: String,
        goalTitle: String,
        weeklyTarget: Int,
        weeklyCompleted: Long,
        streakCount: Long,
        shareProgress: Boolean,
        existingCircleCategories: Set<String>
    ): Result<Unit> {
        var path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(circle.goalCategory !in existingCircleCategories) {
                "MVP allows one Circle per goal category."
            }
            require(uid !in circle.memberUids) { "Already a member of this Circle" }
            require(uid !in circle.blockedUids) { "Unable to join this Circle" }
            require(circle.memberCount < circle.memberLimit) { "This Circle has reached its 6-member limit" }

            val circleRef = db.collection("circles").document(circle.id)
            path = circleRef.path
            val updatedMemberUids = (circle.memberUids + uid).distinct()

            val batch = db.batch()
            batch.update(
                circleRef,
                mapOf(
                    "memberUids" to updatedMemberUids,
                    "memberCount" to updatedMemberUids.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                circleRef.collection("members").document(uid),
                mapOf(
                    "userId" to uid,
                    "circleId" to circle.id,
                    "displayName" to displayName.trim().ifBlank { "Member" }.take(60),
                    "goalTitle" to goalTitle.trim().take(100),
                    "weeklyTarget" to weeklyTarget.coerceIn(1, 10).toLong(),
                    "weeklyCompleted" to weeklyCompleted.coerceIn(0L, 100L),
                    "streakCount" to streakCount.coerceAtLeast(0L),
                    "shareProgress" to shareProgress,
                    "role" to "MEMBER",
                    "status" to "ACTIVE",
                    "circleMemberUids" to updatedMemberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Sync denormalized circleMemberUids on existing members, checkins, and challenges
            circle.memberUids.forEach { existingUid ->
                batch.update(
                    circleRef.collection("members").document(existingUid),
                    mapOf(
                        "circleMemberUids" to updatedMemberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCircleByIdOrInvite(
        circleIdOrCode: String,
        displayName: String,
        goalTitle: String,
        weeklyTarget: Int,
        weeklyCompleted: Long,
        streakCount: Long,
        shareProgress: Boolean,
        existingCircleCategories: Set<String>
    ): Result<String> {
        var path = "circles"
        return try {
            requireUserId()
            val cleaned = circleIdOrCode.trim()
            require(cleaned.isNotBlank()) { "Enter an invite code or Circle ID" }

            // Direct doc lookup by ID first, otherwise search discoverable circles by invite code
            val directSnap = db.collection("circles").document(cleaned).get().await()
            val circle = if (directSnap.exists()) {
                directSnap.toObject(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                val querySnap = db.collection("circles")
                    .whereEqualTo("discoverable", true)
                    .get()
                    .await()
                querySnap.toObjects(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull { it.inviteCode.equals(cleaned, ignoreCase = true) }
            } ?: return Result.failure(IllegalArgumentException("Circle not found for that invite code."))

            path = "circles/${circle.id}"
            joinCircle(
                circle = circle,
                displayName = displayName,
                goalTitle = goalTitle,
                weeklyTarget = weeklyTarget,
                weeklyCompleted = weeklyCompleted,
                streakCount = streakCount,
                shareProgress = shareProgress,
                existingCircleCategories = existingCircleCategories
            ).map { circle.id }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun leaveCircle(circle: Circle): Result<Unit> {
        var path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(uid in circle.memberUids) { "Not a member of this Circle" }
            val circleRef = db.collection("circles").document(circle.id)
            path = circleRef.path

            if (circle.adminUserId == uid && circle.memberCount <= 1L) {
                circleRef.collection("members").document(uid).delete().await()
                circleRef.delete().await()
                return Result.success(Unit)
            }

            require(circle.adminUserId != uid) {
                "As Circle creator, invite another admin or stay until other members leave."
            }

            val remaining = circle.memberUids.filter { it != uid }
            val batch = db.batch()
            batch.update(
                circleRef,
                mapOf(
                    "memberUids" to remaining,
                    "memberCount" to remaining.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(circleRef.collection("members").document(uid))
            remaining.forEach { memberUid ->
                batch.update(
                    circleRef.collection("members").document(memberUid),
                    mapOf(
                        "circleMemberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitCircleCheckin(
        circle: Circle,
        authorName: String,
        completedActions: String,
        blockers: String,
        nextPriority: String
    ): Result<Unit> {
        var path = "circles/${circle.id}/checkins"
        return try {
            val uid = requireUserId()
            val weekKey = DateUtils.currentWeekKey()
            val docId = "${weekKey.replace("-", "_")}_$uid"
            val docRef = db.collection("circles").document(circle.id).collection("checkins").document(docId)
            path = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "completedActions" to completedActions.trim().take(500),
                        "blockers" to blockers.trim().take(500),
                        "nextPriority" to nextPriority.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "circleId" to circle.id,
                        "userId" to uid,
                        "authorName" to authorName.trim().ifBlank { "Member" }.take(60),
                        "weekKey" to weekKey,
                        "completedActions" to completedActions.trim().take(500),
                        "blockers" to blockers.trim().take(500),
                        "nextPriority" to nextPriority.trim().take(300),
                        "reactions" to emptyMap<String, String>(),
                        "circleMemberUids" to circle.memberUids,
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

    suspend fun reactToCheckin(
        circleId: String,
        checkin: CircleCheckin,
        reaction: EncouragementReaction
    ): Result<Unit> {
        var path = "circles/$circleId/checkins/${checkin.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("circles").document(circleId)
                .collection("checkins").document(checkin.id)
            path = docRef.path
            val nextReactions = checkin.reactions.toMutableMap().apply {
                this[uid] = reaction.name
            }
            docRef.update(
                mapOf(
                    "reactions" to nextReactions,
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

    suspend fun createGroupChallenge(
        circle: Circle,
        name: String,
        targetAction: String,
        durationDays: Int
    ): Result<Unit> {
        var path = "circles/${circle.id}/challenges"
        return try {
            val uid = requireUserId()
            require(circle.adminUserId == uid) { "Only the Circle admin can start a challenge." }
            val validDays = if (durationDays in listOf(7, 14, 21, 30)) durationDays else 7
            val cleanName = name.trim().take(80)
            require(cleanName.length >= 3) { "Challenge name must be at least 3 characters" }
            val cleanTarget = targetAction.trim().take(140)
            require(cleanTarget.length >= 3) { "Target action must be at least 3 characters" }

            val docRef = db.collection("circles").document(circle.id).collection("challenges").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "circleId" to circle.id,
                    "createdByUid" to uid,
                    "name" to cleanName,
                    "goalCategory" to circle.goalCategory,
                    "targetAction" to cleanTarget,
                    "durationDays" to validDays.toLong(),
                    "startDate" to DateUtils.todayIso(),
                    "endDate" to DateUtils.offsetIso(validDays - 1),
                    "status" to "ACTIVE",
                    "participantUids" to listOf(uid),
                    "dailyCheckins" to emptyMap<String, Boolean>(),
                    "circleMemberUids" to circle.memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChallengeParticipation(
        circleId: String,
        challenge: GroupChallenge,
        join: Boolean
    ): Result<Unit> {
        var path = "circles/$circleId/challenges/${challenge.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("circles").document(circleId)
                .collection("challenges").document(challenge.id)
            path = docRef.path
            val nextParticipants = if (join) {
                (challenge.participantUids + uid).distinct()
            } else {
                challenge.participantUids.filter { it != uid }
            }
            docRef.update(
                mapOf(
                    "participantUids" to nextParticipants,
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

    suspend fun markChallengeDailyParticipation(
        circleId: String,
        challenge: GroupChallenge
    ): Result<Unit> {
        var path = "circles/$circleId/challenges/${challenge.id}"
        return try {
            val uid = requireUserId()
            val todayKey = "${uid}_${DateUtils.todayIso()}"
            val docRef = db.collection("circles").document(circleId)
                .collection("challenges").document(challenge.id)
            path = docRef.path
            val nextParticipants = (challenge.participantUids + uid).distinct()
            val nextCheckins = challenge.dailyCheckins.toMutableMap().apply {
                this[todayKey] = true
            }
            docRef.update(
                mapOf(
                    "participantUids" to nextParticipants,
                    "dailyCheckins" to nextCheckins,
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

    suspend fun submitSafetyReport(
        targetType: ReportTargetType,
        targetId: String,
        circleId: String?,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "reporterUid" to uid,
                "targetType" to targetType.name,
                "targetId" to targetId.take(128),
                "circleId" to circleId?.takeIf { it.isNotBlank() }?.take(128),
                "reason" to reason.trim().ifBlank { "Community concern" }.take(300),
                "details" to details.trim().take(500),
                "status" to ReportStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAnalyticsEvent(eventType: String, metadata: String): Result<Unit> {
        var path = "analytics_events"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            val docRef = db.collection("analytics_events").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "eventType" to eventType.take(60),
                    "metadata" to metadata.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishResource(
        title: String,
        description: String,
        category: GoalCategory,
        resourceType: String,
        kind: ResourceKind,
        link: String,
        locationRelevance: String
    ): Result<Unit> {
        var path = "resources"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("resources").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(300),
                    "category" to category.name,
                    "resourceType" to resourceType.trim().uppercase(Locale.US).take(30),
                    "kind" to kind.name,
                    "link" to link.trim().take(300),
                    "locationRelevance" to locationRelevance.trim().ifBlank { "Online" }.take(60),
                    "published" to true,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, status: ReportStatus): Result<Unit> {
        var path = "reports/$reportId"
        return try {
            requireUserId()
            val docRef = db.collection("reports").document(reportId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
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
}
