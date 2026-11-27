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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("tests").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("community_rooms").doc("psi_prep").collection("messages").get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("examType", "==", "PSI").get()
  );
});

test("User profile create, partial update, anti-escalation, and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid create (no @DocumentId `id` field, role=free_user, subscriptionTier=free)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "cadetalice",
      targetExam: "PSI",
      district: "Gandhinagar",
      language: "en",
      role: "free_user",
      subscriptionTier: "free",
      totalTests: 0,
      avgScore: 0.0,
      highestScore: 0.0,
      accuracyPercent: 0.0,
      dailyGoalMinutes: 60,
      todayStudyMinutes: 0,
      aiQueriesToday: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update of allowed profile fields including HTTPS photoUrl and applyJob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      district: "Ahmedabad",
      language: "gu",
      applyJob: "BOTH",
      photoUrl: "https://lh3.googleusercontent.com/a/cadet-avatar",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid applyJob enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      applyJob: "IPS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unsafe non-HTTPS photoUrl
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoUrl: "javascript:alert(1)",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-escalation to admin or premium
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "yearly",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      district: "Surat",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // PII split collection: owner can create/read with reservationCategory, Bob cannot read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      fullName: "Alice Patel",
      email: "alice@example.com",
      mobileNumber: "9876543210",
      dob: "15/08/2001",
      gender: "Female",
      reservationCategory: "EWS",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").update({
      reservationCategory: "INVALID_CAT",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
});

test("Test attempts: owner scoped and terminal state locked after completion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("test_attempts").doc("att_1").set({
      userId: ALICE_UID,
      testId: "demo_psi_01",
      testTitle: "PSI Free Demo Mock",
      category: "DEMO",
      subject: "General Knowledge",
      totalMarks: 20,
      obtainedMarks: 16.5,
      correctCount: 17,
      incorrectCount: 2,
      unattemptedCount: 1,
      accuracyPercent: 89.5,
      timeConsumedSec: 420,
      status: "completed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Terminal state lock: cannot modify a completed test attempt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("test_attempts").doc("att_1").update({
      obtainedMarks: 20,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("test_attempts").get()
  );
});

test("Fitness logs and AI conversations: strict owner access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fitness_logs").doc("run_1").set({
      userId: ALICE_UID,
      activityType: "running",
      distanceMeters: 5000,
      durationSeconds: 1320,
      paceSecPerKm: 264,
      notes: "Morning ground practice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_conversations").doc("ai_1").set({
      userId: ALICE_UID,
      subject: "Indian Constitution",
      questionText: "Explain Article 21",
      answerText: "Article 21 guarantees protection of life and personal liberty.",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fitness_logs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ai_conversations").get()
  );
});

test("Community messages: blocks external links, enforces roomId and authorId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid message without links
  await assertSucceeds(
    aliceDb.collection("community_rooms").doc("psi_prep").collection("messages").doc("msg_1").set({
      roomId: "psi_prep",
      authorId: ALICE_UID,
      authorUsername: "cadetalice",
      text: "How many marks for IPC & CrPC in PSI Mains?",
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // External link rejected
  await assertFails(
    aliceDb.collection("community_rooms").doc("psi_prep").collection("messages").doc("msg_2").set({
      roomId: "psi_prep",
      authorId: ALICE_UID,
      authorUsername: "cadetalice",
      text: "Check https://spam-site.example.com for PDF",
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned room query succeeds
  await assertSucceeds(
    aliceDb
      .collection("community_rooms")
      .doc("psi_prep")
      .collection("messages")
      .where("roomId", "==", "psi_prep")
      .where("status", "==", "active")
      .get()
  );
});

test("Admin access & email_verified spoof guard", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "pruthvi.rr2810@gmail.com",
      email_verified: false,
    })
    .firestore();

  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "pruthvi.rr2810@gmail.com",
      email_verified: true,
    })
    .firestore();

  const now = new Date(Date.now() - 2000);
  const testPayload = {
    title: "PSI Full Mock Paper 1",
    category: "FULL_MOCK",
    examType: "PSI",
    subject: "All Subjects",
    difficulty: "Medium",
    durationMinutes: 120,
    totalMarks: 200,
    negativeMarking: 0.25,
    premium: true,
    published: true,
    questionCount: 100,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Unverified email spoof must fail
  await assertFails(
    spoofedAdminDb.collection("tests").doc("test_spoof").set({
      ...testPayload,
      createdBy: BOB_UID,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(
    verifiedAdminDb.collection("tests").doc("test_1").set(testPayload)
  );

  // Authenticated student can query published tests
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("tests").where("published", "==", true).get()
  );
});

test("Test questions subcollection: published filter, admin-only writes, payload parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "pruthvi.rr2810@gmail.com",
      email_verified: true,
    })
    .firestore();

  const now = new Date(Date.now() - 2000);
  const validQuestion = {
    testId: "demo_psi_01",
    orderIndex: 0,
    subject: "Indian Constitution",
    topic: "Fundamental Rights",
    questionEn: "Which Article guarantees Equality before Law?",
    questionGu: "કયો અનુચ્છેદ કાયદા સમક્ષ સમાનતા આપે છે?",
    optionsEn: ["Article 14", "Article 19", "Article 21", "Article 32"],
    optionsGu: ["અનુચ્છેદ ૧૪", "અનુચ્છેદ ૧૯", "અનુચ્છેદ ૨૧", "અનુચ્છેદ ૩૨"],
    correctIndices: [0],
    multiSelect: false,
    explanationEn: "Article 14 guarantees equality before law.",
    explanationGu: "અનુચ્છેદ ૧૪ કાયદા સમક્ષ સમાનતા આપે છે.",
    published: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Non-admin student cannot write questions
  await assertFails(
    aliceDb
      .collection("tests")
      .doc("demo_psi_01")
      .collection("questions")
      .doc("q_demo_1")
      .set({ ...validQuestion, createdBy: ALICE_UID })
  );

  // Admin write with invalid optionsEn length (< 4) fails validation
  await assertFails(
    verifiedAdminDb
      .collection("tests")
      .doc("demo_psi_01")
      .collection("questions")
      .doc("q_bad")
      .set({ ...validQuestion, optionsEn: ["Only one"] })
  );

  // Verified admin succeeds creating valid question
  await assertSucceeds(
    verifiedAdminDb
      .collection("tests")
      .doc("demo_psi_01")
      .collection("questions")
      .doc("q_demo_1")
      .set(validQuestion)
  );

  // Student aligned query (testId + published == true) succeeds
  await assertSucceeds(
    aliceDb
      .collection("tests")
      .doc("demo_psi_01")
      .collection("questions")
      .where("testId", "==", "demo_psi_01")
      .where("published", "==", true)
      .get()
  );

  // Unfiltered question list fails for non-admin
  await assertFails(
    aliceDb
      .collection("tests")
      .doc("demo_psi_01")
      .collection("questions")
      .get()
  );
});

test("Admin custom claims & Firestore /admins/{uid} verification", async () => {
  const claimAdminUid = "claim_admin_01";
  const claimAdminDb = testEnv
    .authenticatedContext(claimAdminUid, {
      email: "officer@academy.org",
      email_verified: true,
      admin: true,
    })
    .firestore();

  const roleClaimAdminUid = "role_claim_admin_02";
  const roleClaimAdminDb = testEnv
    .authenticatedContext(roleClaimAdminUid, {
      email: "supervisor@academy.org",
      email_verified: true,
      role: "super_admin",
    })
    .firestore();

  const regularUid = "regular_cadet_03";
  const regularDb = testEnv
    .authenticatedContext(regularUid, {
      email: "cadet@example.com",
      email_verified: true,
      role: "free_user",
    })
    .firestore();

  // Regular user can check own /admins/{uid} doc (gets null/non-existent) but cannot create it
  await assertSucceeds(regularDb.collection("admins").doc(regularUid).get());
  await assertFails(regularDb.collection("admins").doc(regularUid).set({ active: true }));

  // Custom claim admin can write audit logs and grant /admins/{uid}
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    claimAdminDb.collection("admins").doc(roleClaimAdminUid).set({ grantedBy: claimAdminUid })
  );
  await assertSucceeds(
    roleClaimAdminDb.collection("audit_logs").doc("log_claim_1").set({
      actorId: roleClaimAdminUid,
      actorEmail: "supervisor@academy.org",
      action: "VERIFY_ADMIN",
      targetId: "admin_portal",
      details: "Custom claim verified",
      createdAt: now,
    })
  );
});

test("Payment orders: owner cannot self-verify or read others; admin/server verifies", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "admin@academy.org", email_verified: true, admin: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Client cannot create an already-verified order directly
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payment_orders").doc("order_fake").set({
      userId: ALICE_UID,
      planId: "monthly",
      planTitle: "Monthly Cadet Pro",
      amountInr: 199,
      currency: "INR",
      provider: "razorpay",
      razorpayOrderId: "order_fake",
      status: "verified",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can create a 'created' order
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payment_orders").doc("order_123").set({
      userId: ALICE_UID,
      planId: "monthly",
      planTitle: "Monthly Cadet Pro",
      amountInr: 199,
      currency: "INR",
      provider: "razorpay",
      razorpayOrderId: "order_123",
      razorpayPaymentId: "",
      status: "created",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot self-verify
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payment_orders").doc("order_123").update({
      status: "verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can mark pending_verification with paymentId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payment_orders").doc("order_123").update({
      razorpayPaymentId: "pay_abc123",
      status: "pending_verification",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's orders
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("payment_orders").doc("order_123").get()
  );

  // Admin can mark verified
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("payment_orders").doc("order_123").update({
      status: "verified",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
