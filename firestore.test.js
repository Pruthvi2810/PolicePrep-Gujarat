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
      distanceCentimeters: 500000,
      durationSeconds: 1320,
      paceSecPerKm: 264,
      notes: "Morning ground practice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fitness_logs").doc("jump_1").set({
      userId: ALICE_UID,
      activityType: "long_jump",
      distanceMeters: 4,
      distanceCentimeters: 435,
      durationSeconds: 0,
      paceSecPerKm: 0,
      notes: "Long jump pit trial",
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

test("FCM tokens & OTP verification: owner token isolation and anti-spoof OTP claim", async () => {
  const unverifiedAliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const phoneAliceDb = testEnv
    .authenticatedContext(ALICE_UID, { phone_number: "+919876543210" })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Unverified token cannot spoof otpVerified: true
  await assertFails(
    unverifiedAliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      fullName: "Alice Patel",
      mobileNumber: "+919876543210",
      otpVerified: true,
      otpChannel: "mobile",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Firebase Phone Auth verified token succeeds setting otpVerified: true
  await assertSucceeds(
    phoneAliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      fullName: "Alice Patel",
      mobileNumber: "+919876543210",
      otpVerified: true,
      otpChannel: "mobile",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can register and update their Android FCM token
  await assertSucceeds(
    phoneAliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_android_1").set({
      userId: ALICE_UID,
      token: "fcm_token_abcdef1234567890",
      platform: "android",
      notificationsEnabled: true,
      examAlertsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or write Alice's FCM tokens
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_android_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_bob").set({
      userId: ALICE_UID,
      token: "fcm_token_spoof1234567890",
      platform: "android",
      notificationsEnabled: true,
      examAlertsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Post-OTP contact spoofing: Alice cannot alter mobileNumber to a different number while keeping otpVerified: true
  await assertFails(
    phoneAliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").update({
      mobileNumber: "+919999999999",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Premium question paywall & HTTPS recruitment URL enforcement", async () => {
  const freeDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const paidDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "pruthvi.rr2810@gmail.com", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  // Seed free and paid user docs
  await assertSucceeds(
    freeDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "freeuser",
      targetExam: "PSI",
      district: "Gandhinagar",
      language: "en",
      role: "free_user",
      subscriptionTier: "free",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    paidDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "paiduser",
      targetExam: "PSI",
      district: "Surat",
      language: "en",
      role: "free_user",
      subscriptionTier: "free",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      subscriptionTier: "monthly",
      role: "premium_user",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin publishes a premium test and a question
  await assertSucceeds(
    adminDb.collection("tests").doc("pro_psi_01").set({
      title: "PSI Pro Full Mock",
      category: "FULL_MOCK",
      examType: "PSI",
      subject: "All Subjects",
      difficulty: "Hard",
      durationMinutes: 120,
      totalMarks: 200,
      negativeMarking: 0.25,
      premium: true,
      published: true,
      questionCount: 1,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("tests").doc("pro_psi_01").collection("questions").doc("q_1").set({
      testId: "pro_psi_01",
      orderIndex: 0,
      subject: "Constitution",
      questionEn: "Which Article covers writ jurisdiction of the Supreme Court?",
      optionsEn: ["Article 32", "Article 19", "Article 14", "Article 21"],
      optionsGu: ["32", "19", "14", "21"],
      correctIndices: [0],
      multiSelect: false,
      published: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Free user cannot read questions of a premium test
  await assertFails(
    freeDb
      .collection("tests")
      .doc("pro_psi_01")
      .collection("questions")
      .where("testId", "==", "pro_psi_01")
      .where("published", "==", true)
      .get()
  );

  // Paid user can read questions of a premium test
  await assertSucceeds(
    paidDb
      .collection("tests")
      .doc("pro_psi_01")
      .collection("questions")
      .where("testId", "==", "pro_psi_01")
      .where("published", "==", true)
      .get()
  );

  // Non-HTTPS recruitment URL rejected
  await assertFails(
    adminDb.collection("recruitments").doc("rec_bad").set({
      title: "Unsafe Link Test",
      department: "GPRB",
      advtNo: "GPRB/2026/99",
      examType: "PSI",
      lastDate: "2026-12-31",
      vacancies: "100",
      eligibility: "Graduate",
      officialUrl: "javascript:alert(1)",
      officialSource: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Community Forum threads & replies: auth gating, link blocking, replyCount & owner isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Unauthenticated reads/writes fail
  await assertFails(unauthDb.collection("forum_threads").where("status", "==", "active").get());

  // Valid question thread by Alice succeeds
  await assertSucceeds(
    aliceDb.collection("forum_threads").doc("thread_1").set({
      authorId: ALICE_UID,
      authorUsername: "cadetalice",
      threadType: "question",
      examType: "PSI",
      subject: "Indian Constitution",
      title: "Best way to memorize Fundamental Rights Articles 12-35?",
      body: "Sharing and asking for mnemonic tricks to retain all writs and exceptions for PSI Mains.",
      replyCount: 0,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // External URLs in title or body are blocked
  await assertFails(
    aliceDb.collection("forum_threads").doc("thread_link").set({
      authorId: ALICE_UID,
      authorUsername: "cadetalice",
      threadType: "study_tip",
      examType: "LRD",
      subject: "General",
      title: "Download notes from https://spam.example.com",
      body: "Visit https://spam.example.com for free study PDFs right now.",
      replyCount: 0,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create thread with non-zero replyCount
  await assertFails(
    aliceDb.collection("forum_threads").doc("thread_bad_count").set({
      authorId: ALICE_UID,
      authorUsername: "cadetalice",
      threadType: "study_tip",
      examType: "PSI",
      subject: "General",
      title: "Daily 50 MCQ revision tip",
      body: "Solve 50 mixed MCQs every morning before starting new theory chapters.",
      replyCount: 15,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned list query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("forum_threads").where("status", "==", "active").get()
  );
  await assertFails(bobDb.collection("forum_threads").get());

  // Bob can post a reply and increment replyCount by +1
  await assertSucceeds(
    bobDb.collection("forum_threads").doc("thread_1").collection("replies").doc("rep_1").set({
      threadId: "thread_1",
      authorId: BOB_UID,
      authorUsername: "cadetbob",
      body: "Group Articles into 6 categories (14-18, 19-22, 23-24, 25-28, 29-30, 32) and revise daily.",
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("forum_threads").doc("thread_1").update({
      replyCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot jump replyCount arbitrarily or edit Alice's thread title
  await assertFails(
    bobDb.collection("forum_threads").doc("thread_1").update({
      replyCount: 50,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("forum_threads").doc("thread_1").update({
      title: "Hijacked thread title",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("forum_threads").doc("thread_1").delete()
  );

  // Aligned replies query succeeds
  await assertSucceeds(
    aliceDb
      .collection("forum_threads")
      .doc("thread_1")
      .collection("replies")
      .where("threadId", "==", "thread_1")
      .where("status", "==", "active")
      .get()
  );

  // Owner can delete own reply and own thread
  await assertSucceeds(
    bobDb.collection("forum_threads").doc("thread_1").collection("replies").doc("rep_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("forum_threads").doc("thread_1").delete()
  );
});

test("Saved questions bookmarks: strict owner isolation and revisionNote updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const bookmarkPayload = {
    userId: ALICE_UID,
    questionId: "q_demo_1",
    testId: "demo_psi_01",
    testTitle: "Gujarat Police Mega Demo Test (20 Questions)",
    subject: "Indian Constitution",
    topic: "Fundamental Rights",
    questionEn: "Which Article guarantees Protection of Life and Personal Liberty?",
    questionGu: "ભારતીય બંધારણનો કયો અનુચ્છેદ જીવન અને વ્યક્તિગત સ્વતંત્રતાની ખાતરી આપે છે?",
    optionsEn: ["Article 19", "Article 21", "Article 25", "Article 32"],
    optionsGu: ["અનુચ્છેદ ૧૯", "અનુચ્છેદ ૨૧", "અનુચ્છેદ ૨૫", "અનુચ્છેદ ૩૨"],
    correctIndices: [1],
    explanationEn: "Article 21 covers right to life and personal liberty.",
    explanationGu: "અનુચ્છેદ ૨૧ જીવન અને વ્યક્તિગત સ્વતંત્રતા આપે છે.",
    revisionNote: "",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_questions").doc("demo_psi_01__q_demo_1").set(bookmarkPayload)
  );

  // Owner can list saved questions and update revisionNote
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_questions").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_questions").doc("demo_psi_01__q_demo_1").update({
      revisionNote: "Remember Maneka Gandhi case (1978) linkage!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot mutate immutable questionId/testId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_questions").doc("demo_psi_01__q_demo_1").update({
      questionId: "q_other",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Cross-user read/write/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_questions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_questions").doc("demo_psi_01__q_demo_1").delete()
  );

  // Owner can remove bookmark
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_questions").doc("demo_psi_01__q_demo_1").delete()
  );
});

test("Admin custom broadcast notifications: admin-only writes, aligned user reads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "pruthvi.rr2810@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 2000);

  const validNotif = {
    title: "PSI Ground Schedule Released",
    body: "All PSI & LRD cadets: Physical efficiency test dates are out. Check the Fitness and Recruitments tabs.",
    category: "announcement",
    targetRoute: "recruitments",
    targetAudience: "all",
    priority: "high",
    published: true,
    createdBy: ADMIN_UID,
    createdByUsername: "Academy Admin",
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated read fails
  await assertFails(unauthDb.collection("notifications").where("published", "==", true).get());

  // Non-admin user cannot broadcast notifications
  await assertFails(
    aliceDb.collection("notifications").doc("notif_spoof").set({
      ...validNotif,
      createdBy: ALICE_UID,
    })
  );

  // Admin write with invalid targetRoute fails validation
  await assertFails(
    adminDb.collection("notifications").doc("notif_bad_route").set({
      ...validNotif,
      targetRoute: "admin",
    })
  );

  // Verified admin creates valid broadcast notification
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_1").set(validNotif)
  );

  // Signed-in student can query published == true, but unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("notifications").where("published", "==", true).get()
  );
  await assertFails(aliceDb.collection("notifications").get());

  // Non-admin cannot delete or update notifications
  await assertFails(aliceDb.collection("notifications").doc("notif_1").delete());
  await assertFails(
    aliceDb.collection("notifications").doc("notif_1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can delete notification
  await assertSucceeds(adminDb.collection("notifications").doc("notif_1").delete());
});

test("Toppers leaderboard: signed-in cumulative whereIn query allowed, unauthenticated denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc("lb_topper_1").set({
      userId: ALICE_UID,
      username: "alice_cadet",
      district: "Gandhinagar",
      examType: "PSI",
      testId: "demo_psi_01",
      testTitle: "Gujarat Police Mega Demo",
      score: 18.5,
      accuracyPercent: 92.5,
      timeConsumedSec: 420,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("leaderboard")
      .where("examType", "in", ["PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB"])
      .get()
  );

  await assertFails(
    unauthDb
      .collection("leaderboard")
      .where("examType", "in", ["PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB"])
      .get()
  );
});
