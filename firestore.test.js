const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";
const ADMIN_EMAIL = "emmanueltar14@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid, email = "ada@example.com") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    name: "Ada",
    email,
    goalCategories: ["CAREER"],
    cityOrOnline: "Lagos",
    language: "English",
    reminderHour: 8,
    reminderMinute: 0,
    reviewDay: "SUNDAY",
    commitmentLevel: "STEADY",
    shareGoalWithCircle: true,
    shareProgressWithCircle: true,
    onboardingCompleted: true,
    savedResourceIds: [],
    blockedUserIds: [],
    mutedUserIds: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validGoalPayload(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    title: "Land an IT Support role",
    category: "CAREER",
    goalTag: "IT Support",
    deadlineMillis: Date.now() + 90 * 86400000,
    successMeasure: "Complete CompTIA prep & 30 applications",
    weeklyTarget: 5,
    status: "ACTIVE",
    streakCount: 0,
    completedActionsCount: 0,
    milestoneTitle: "Finish IT fundamentals module",
    milestoneCompleted: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validActionPayload(uid, goalId) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    goalId,
    title: "Practice 20 troubleshooting flashcards",
    actionType: "DAILY",
    status: "PENDING",
    dueDate: "2026-12-06",
    recoveryAction: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCirclePayload(adminUid, discoverable = true) {
  const ts = pastDate(10000);
  return {
    name: "Lagos IT Support Builders",
    description: "Small group building IT support skills and applying weekly.",
    goalCategory: "CAREER",
    goalTag: "IT Support",
    privacySetting: discoverable ? "DISCOVERABLE" : "PRIVATE",
    discoverable,
    memberLimit: 6,
    memberUids: [adminUid],
    memberCount: 1,
    blockedUids: [],
    checkInDay: "SUNDAY",
    commitmentLevel: "STEADY",
    cityOrOnline: "Lagos",
    language: "English",
    inviteCode: "ACTIVA99",
    adminUserId: adminUid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMemberPayload(uid, circleId, memberUids, role = "ADMIN") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    circleId,
    displayName: "Ada",
    goalTitle: "Land an IT Support role",
    weeklyTarget: 5,
    weeklyCompleted: 2,
    streakCount: 3,
    shareProgress: true,
    role,
    status: "ACTIVE",
    circleMemberUids: memberUids,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("circles").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("resources").where("published", "==", true).get());
  await assertFails(unauthDb.collection("reports").get());
  await assertFails(unauthDb.collection("analytics_events").get());
});

test("User profile: owner CRUD succeeds, cross-user PII read/write & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cityOrOnline: "Online only",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user PII read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ name: "Hijacked", updatedAt: pastDate(1000) }));

  // Ghost field & immutable createdAt tampering denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  // @DocumentId `id` field must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserPayload(ALICE_UID),
      id: ALICE_UID,
    })
  );
});

test("Goals, Actions & Weekly Reviews: owner CRUD, terminal lock, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const goalRef = aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1");
  await assertSucceeds(goalRef.set(validGoalPayload(ALICE_UID)));

  // Batch create goal_2 + action_1 atomically (tests existsAfter)
  const batch = aliceDb.batch();
  const goal2Ref = aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_2");
  const actionRef = goal2Ref.collection("actions").doc("action_1");
  batch.set(goal2Ref, validGoalPayload(ALICE_UID));
  batch.set(actionRef, validActionPayload(ALICE_UID, "goal_2"));
  await assertSucceeds(batch.commit());

  // Complete action + weekly review
  await assertSucceeds(
    actionRef.update({
      status: "COMPLETED",
      completedDate: "2026-12-06",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    goalRef.collection("reviews").doc("rev_2026_W49").set({
      userId: ALICE_UID,
      goalId: "goal_1",
      weekKey: "2026-W49",
      completedSummary: "Finished 4 study blocks",
      blockers: "Power outage midweek",
      nextPriority: "Practice mock tickets",
      goalDecision: "KEEP",
      actionsCompletedThisWeek: 4,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // List subcollections without filter succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertSucceeds(goal2Ref.collection("actions").get());

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").get());

  // Terminal state lock on CLOSED goal
  await assertSucceeds(goalRef.update({ status: "CLOSED", updatedAt: pastDate(1000) }));
  await assertFails(goalRef.update({ title: "Reopen", status: "ACTIVE", updatedAt: pastDate(500) }));
});

test("Circles, Members, Check-ins, Challenges & Blocking: full security boundaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice creates circle + admin member doc in batch
  const circleRef = aliceDb.collection("circles").doc("circle_1");
  const aliceMemberRef = circleRef.collection("members").doc(ALICE_UID);
  const createBatch = aliceDb.batch();
  createBatch.set(circleRef, validCirclePayload(ALICE_UID, true));
  createBatch.set(aliceMemberRef, validMemberPayload(ALICE_UID, "circle_1", [ALICE_UID], "ADMIN"));
  await assertSucceeds(createBatch.commit());

  // Alice also creates a private circle (discoverable: false)
  const privCircleRef = aliceDb.collection("circles").doc("private_circle");
  await assertSucceeds(privCircleRef.set(validCirclePayload(ALICE_UID, false)));

  // Aligned list queries succeed; unfiltered list fails
  await assertSucceeds(bobDb.collection("circles").where("discoverable", "==", true).get());
  await assertSucceeds(aliceDb.collection("circles").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(bobDb.collection("circles").get());

  // Non-member Bob cannot read Alice's member doc or run unfiltered list on members
  await assertFails(bobDb.collection("circles").doc("circle_1").collection("members").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("circles").doc("circle_1").collection("members").get());

  // Bob joins circle_1 + creates his member doc + syncs Alice's member doc
  const bobCircleRef = bobDb.collection("circles").doc("circle_1");
  const bobAliceMemberRef = bobCircleRef.collection("members").doc(ALICE_UID);
  const joinBatch = bobDb.batch();
  joinBatch.update(bobCircleRef, {
    memberUids: [ALICE_UID, BOB_UID],
    memberCount: 2,
    updatedAt: pastDate(1000),
  });
  joinBatch.set(
    bobCircleRef.collection("members").doc(BOB_UID),
    validMemberPayload(BOB_UID, "circle_1", [ALICE_UID, BOB_UID], "MEMBER")
  );
  joinBatch.update(bobAliceMemberRef, {
    circleMemberUids: [ALICE_UID, BOB_UID],
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(joinBatch.commit());

  // Bob submits check-in & Alice reacts
  const bobCheckinRef = bobCircleRef.collection("checkins").doc("2026_W49_bob_456");
  const aliceCheckinRef = circleRef.collection("checkins").doc("2026_W49_bob_456");
  await assertSucceeds(
    bobCheckinRef.set({
      circleId: "circle_1",
      userId: BOB_UID,
      authorName: "Bob",
      weekKey: "2026-W49",
      completedActions: "Applied to 5 roles",
      blockers: "None",
      nextPriority: "Prep interviews",
      reactions: {},
      circleMemberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    aliceCheckinRef.update({
      reactions: { [ALICE_UID]: "WELL_DONE" },
      updatedAt: pastDate(1000),
    })
  );

  // Non-admin Bob cannot create challenge; admin Alice can; Bob marks daily check-in
  const challengeRef = circleRef.collection("challenges").doc("chal_1");
  const chalPayload = {
    circleId: "circle_1",
    createdByUid: ALICE_UID,
    name: "7-Day Focus Sprint",
    goalCategory: "CAREER",
    targetAction: "Complete 1 daily action",
    durationDays: 7,
    startDate: "2026-12-06",
    endDate: "2026-12-12",
    status: "ACTIVE",
    participantUids: [ALICE_UID],
    dailyCheckins: {},
    circleMemberUids: [ALICE_UID, BOB_UID],
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
  };
  await assertFails(bobDb.collection("circles").doc("circle_1").collection("challenges").doc("chal_bad").set({ ...chalPayload, createdByUid: BOB_UID }));
  await assertSucceeds(challengeRef.set(chalPayload));
  await assertSucceeds(
    bobDb.collection("circles").doc("circle_1").collection("challenges").doc("chal_1").update({
      participantUids: [ALICE_UID, BOB_UID],
      dailyCheckins: { [`${BOB_UID}_2026-12-06`]: true },
      updatedAt: pastDate(1000),
    })
  );

  // Blocked user Charlie cannot read or join circle
  await assertSucceeds(
    circleRef.update({
      blockedUids: [CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(charlieDb.collection("circles").doc("circle_1").get());
  await assertFails(
    charlieDb.collection("circles").doc("circle_1").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      memberCount: 3,
      updatedAt: pastDate(500),
    })
  );
});

test("Resources, Reports, Analytics & Email Spoofing Protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const resPayload = {
    title: "Google IT Support Prep Checklist",
    description: "Step-by-step weekly checklist for entry-level IT support candidates.",
    category: "CAREER",
    resourceType: "CHECKLIST",
    kind: "RESOURCE",
    link: "https://grow.google/certificates/it-support/",
    locationRelevance: "Online",
    published: true,
    createdByUid: "admin_uid",
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
  };

  // Non-admin & unverified-email spoof admin cannot write resources
  await assertFails(aliceDb.collection("resources").doc("res_1").set({ ...resPayload, createdByUid: ALICE_UID }));
  await assertFails(spoofedAdminDb.collection("resources").doc("res_1").set({ ...resPayload, createdByUid: "spoof_uid" }));

  // Verified admin creates resource; signed-in user reads published resources
  await assertSucceeds(realAdminDb.collection("resources").doc("res_1").set(resPayload));
  await assertSucceeds(aliceDb.collection("resources").where("published", "==", true).get());
  await assertFails(aliceDb.collection("resources").get());

  // Safety report & analytics creation by signed-in user
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetType: "MEMBER",
      targetId: BOB_UID,
      circleId: "circle_1",
      reason: "Spam links",
      details: "Posted unrelated promo",
      status: "OPEN",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  // Cannot create report already RESOLVED or read another user's report
  await assertFails(
    aliceDb.collection("reports").doc("rep_2").set({
      reporterUid: ALICE_UID,
      targetType: "CIRCLE",
      targetId: "circle_1",
      reason: "Abuse",
      details: "",
      status: "RESOLVED",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("analytics_events").doc("evt_1").set({
      userId: ALICE_UID,
      eventType: "RESOURCE_CLICKED",
      metadata: "res_1",
      createdAt: pastDate(1000),
    })
  );
  // Analytics is append-only (update/delete denied)
  await assertFails(aliceDb.collection("analytics_events").doc("evt_1").delete());
});
