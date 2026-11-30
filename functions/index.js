/**
 * Firebase Cloud Functions (Gen 2) for Razorpay Payment Verification.
 *
 * Required secrets in Firebase Functions Secret Manager (`firebase functions:secrets:set ...`):
 *   - RAZORPAY_KEY_ID
 *   - RAZORPAY_KEY_SECRET
 *   - RAZORPAY_WEBHOOK_SECRET
 */

const crypto = require("node:crypto");
const { onRequest } = require("firebase-functions/v2/https");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const nodemailer = require("nodemailer");
const { GoogleAuth } = require("google-auth-library");

initializeApp();

const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-policepr-c7877982-ef80-4298-b038-f0fda2cd6661";

const db = getFirestore(FIRESTORE_DATABASE_ID);

// Canonical server-side plan pricing in paise (client cannot tamper with amount)
const PLAN_CATALOG = Object.freeze({
  monthly: { title: "Monthly Cadet Pro", amountInr: 199, amountPaise: 19900 },
  quarterly: { title: "Quarterly Selection Batch", amountInr: 499, amountPaise: 49900 },
  half_yearly: { title: "Half-Yearly Mission Batch", amountInr: 799, amountPaise: 79900 },
  yearly: { title: "Yearly Khaki Mission", amountInr: 1299, amountPaise: 129900 },
});

const PLAY_PRODUCT_TO_PLAN = Object.freeze({
  gpa_pro_monthly: "monthly",
  gpa_pro_quarterly: "quarterly",
  gpa_pro_yearly: "yearly",
});

const ANDROID_PACKAGE_NAME = process.env.ANDROID_PACKAGE_NAME || "com.aistudio.policeacademy.gpamzq";

function timingSafeHexEquals(expectedHex, actualHex) {
  if (typeof expectedHex !== "string" || typeof actualHex !== "string") {
    return false;
  }
  const a = Buffer.from(expectedHex, "utf8");
  const b = Buffer.from(actualHex, "utf8");
  if (a.length !== b.length) {
    return false;
  }
  return crypto.timingSafeEqual(a, b);
}

const SAFE_DOC_ID_REGEX = /^[a-zA-Z0-9_-]{4,64}$/;
const HEX_64_REGEX = /^[0-9a-f]{64}$/i;

function isSafeDocId(value) {
  return typeof value === "string" && SAFE_DOC_ID_REGEX.test(value);
}

async function authenticateUser(req) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    const err = new Error("Missing Firebase ID token");
    err.statusCode = 401;
    throw err;
  }
  const idToken = authHeader.slice(7).trim();
  if (!idToken) {
    const err = new Error("Empty Firebase ID token");
    err.statusCode = 401;
    throw err;
  }
  return getAuth().verifyIdToken(idToken);
}

async function sendUserPushNotification(uid, { title, body, type, route }) {
  try {
    const tokensSnap = await db.collection("users").doc(uid).collection("fcm_tokens").get();
    if (tokensSnap.empty) return;

    const validDocs = tokensSnap.docs.filter((doc) => {
      const d = doc.data();
      if (!d.token || d.notificationsEnabled === false) return false;
      if (type === "mock_test" && d.examAlertsEnabled === false) return false;
      return true;
    });
    if (validDocs.length === 0) return;

    const tokens = validDocs.map((d) => d.data().token);
    const channelId =
      type === "exam_result"
        ? "academy_exam_results"
        : type === "subscription_status"
          ? "academy_subscriptions"
          : "academy_mock_tests";

    const response = await getMessaging().sendEachForMulticast({
      tokens,
      notification: { title, body },
      data: {
        type: String(type || "mock_test"),
        route: String(route || "dashboard"),
        title: String(title),
        body: String(body),
      },
      android: {
        priority: "high",
        notification: {
          channelId,
          icon: "ic_stat_academy",
        },
      },
    });

    const staleDeletes = [];
    response.responses.forEach((resp, idx) => {
      if (
        !resp.success &&
        resp.error &&
        (resp.error.code === "messaging/registration-token-not-registered" ||
          resp.error.code === "messaging/invalid-registration-token")
      ) {
        staleDeletes.push(validDocs[idx].ref.delete());
      }
    });
    if (staleDeletes.length > 0) {
      await Promise.allSettled(staleDeletes);
    }
  } catch (err) {
    console.warn("FCM user push skipped:", err?.code || "messaging_error");
  }
}

async function activateVerifiedSubscription(
  uid,
  planId,
  orderRefId,
  paymentRefId,
  provider = "razorpay"
) {
  const plan = PLAN_CATALOG[planId];
  if (!plan) {
    throw new Error(`Invalid subscription planId: ${planId}`);
  }
  const userRef = db.collection("users").doc(uid);
  const orderRef = userRef.collection("payment_orders").doc(orderRefId);

  let didActivate = false;
  await db.runTransaction(async (tx) => {
    const [userSnap, orderSnap] = await Promise.all([tx.get(userRef), tx.get(orderRef)]);

    if (orderSnap.exists && orderSnap.data().status === "verified") {
      return;
    }
    didActivate = true;

    const orderUpdate = {
      userId: uid,
      planId,
      planTitle: plan.title,
      amountInr: plan.amountInr,
      currency: "INR",
      provider,
      razorpayOrderId: orderRefId,
      razorpayPaymentId: paymentRefId,
      status: "verified",
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (!orderSnap.exists) {
      orderUpdate.createdAt = FieldValue.serverTimestamp();
      tx.set(orderRef, orderUpdate);
    } else {
      tx.update(orderRef, orderUpdate);
    }

    if (userSnap.exists) {
      const currentRole = userSnap.data().role || "free_user";
      const nextRole = currentRole === "free_user" ? "premium_user" : currentRole;
      tx.update(userRef, {
        subscriptionTier: planId,
        role: nextRole,
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
  });

  if (didActivate) {
    await sendUserPushNotification(uid, {
      title: "Subscription Status Updated",
      body: `${plan.title} is now active on your Gujarat Police Academy profile.`,
      type: "subscription_status",
      route: "subscription",
    });
  }
}

exports.createRazorpayOrder = onRequest(
  {
    secrets: ["RAZORPAY_KEY_ID", "RAZORPAY_KEY_SECRET"],
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      return res.status(405).json({ error: "Method not allowed" });
    }
    try {
      const decoded = await authenticateUser(req);
      const uid = decoded.uid;
      const planId = typeof req.body?.planId === "string" ? req.body.planId.trim() : "";
      const plan = PLAN_CATALOG[planId];
      if (!plan) {
        return res.status(400).json({ error: "Invalid planId" });
      }

      const keyId = (process.env.RAZORPAY_KEY_ID || "").trim();
      const keySecret = (process.env.RAZORPAY_KEY_SECRET || "").trim();
      if (!keyId || !keySecret) {
        return res.status(503).json({ error: "Payment gateway secrets not configured on server." });
      }

      const basicAuth = Buffer.from(`${keyId}:${keySecret}`).toString("base64");
      const rzpResponse = await fetch("https://api.razorpay.com/v1/orders", {
        method: "POST",
        headers: {
          Authorization: `Basic ${basicAuth}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          amount: plan.amountPaise,
          currency: "INR",
          receipt: `gpa_${uid.slice(0, 8)}_${Date.now()}`,
          notes: { uid, planId },
        }),
      });

      const orderJson = await rzpResponse.json();
      if (!rzpResponse.ok || !orderJson.id) {
        console.warn("Razorpay order creation failed with HTTP status:", rzpResponse.status);
        return res.status(502).json({
          error: "Unable to create payment order. Please try again later.",
        });
      }

      await db
        .collection("users")
        .doc(uid)
        .collection("payment_orders")
        .doc(orderJson.id)
        .set({
          userId: uid,
          planId,
          planTitle: plan.title,
          amountInr: plan.amountInr,
          currency: "INR",
          provider: "razorpay",
          razorpayOrderId: orderJson.id,
          razorpayPaymentId: "",
          status: "created",
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });

      return res.status(200).json({
        orderId: orderJson.id,
        amountPaise: plan.amountPaise,
        amountInr: plan.amountInr,
        currency: "INR",
        planId,
        planTitle: plan.title,
        keyId,
      });
    } catch (err) {
      const code = err.statusCode >= 400 && err.statusCode < 500 ? err.statusCode : 500;
      const clientMessage = code < 500 ? err.message : "Unable to create payment order.";
      if (code >= 500) {
        console.error("createRazorpayOrder internal failure:", err?.code || err?.name || "error");
      }
      return res.status(code).json({ error: clientMessage });
    }
  }
);

exports.verifyRazorpayPayment = onRequest(
  {
    secrets: ["RAZORPAY_KEY_SECRET"],
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      return res.status(405).json({ error: "Method not allowed" });
    }
    try {
      const decoded = await authenticateUser(req);
      const uid = decoded.uid;

      const orderId = typeof req.body?.razorpay_order_id === "string" ? req.body.razorpay_order_id.trim() : "";
      const paymentId = typeof req.body?.razorpay_payment_id === "string" ? req.body.razorpay_payment_id.trim() : "";
      const signature = typeof req.body?.razorpay_signature === "string" ? req.body.razorpay_signature.trim() : "";

      if (!isSafeDocId(orderId) || !isSafeDocId(paymentId) || !HEX_64_REGEX.test(signature)) {
        return res.status(400).json({ error: "Invalid Razorpay payment verification fields." });
      }

      const keySecret = (process.env.RAZORPAY_KEY_SECRET || "").trim();
      if (!keySecret) {
        return res.status(503).json({ error: "Razorpay secret not configured on server." });
      }

      const expectedSig = crypto
        .createHmac("sha256", keySecret)
        .update(`${orderId}|${paymentId}`)
        .digest("hex");

      if (!timingSafeHexEquals(expectedSig, signature)) {
        return res.status(400).json({ error: "Invalid Razorpay payment signature." });
      }

      const orderRef = db.collection("users").doc(uid).collection("payment_orders").doc(orderId);
      const orderSnap = await orderRef.get();
      if (!orderSnap.exists) {
        return res.status(404).json({ error: "Payment order not found for user." });
      }

      const planId = orderSnap.data().planId;
      await activateVerifiedSubscription(uid, planId, orderId, paymentId);

      return res.status(200).json({
        verified: true,
        planId,
        razorpayOrderId: orderId,
        razorpayPaymentId: paymentId,
      });
    } catch (err) {
      const code = err.statusCode >= 400 && err.statusCode < 500 ? err.statusCode : 500;
      const clientMessage = code < 500 ? err.message : "Payment verification failed.";
      if (code >= 500) {
        console.error("verifyRazorpayPayment internal failure:", err?.code || err?.name || "error");
      }
      return res.status(code).json({ error: clientMessage });
    }
  }
);

exports.razorpayWebhook = onRequest(
  {
    secrets: ["RAZORPAY_WEBHOOK_SECRET"],
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      return res.status(405).json({ error: "Method not allowed" });
    }
    try {
      const webhookSecret = (process.env.RAZORPAY_WEBHOOK_SECRET || "").trim();
      if (!webhookSecret) {
        return res.status(503).json({ error: "Webhook secret not configured." });
      }

      const sigHeader = String(req.headers["x-razorpay-signature"] || "");
      const rawBody = req.rawBody;
      if (!rawBody || !sigHeader) {
        return res.status(400).json({ error: "Missing webhook signature or payload." });
      }

      const expectedSig = crypto
        .createHmac("sha256", webhookSecret)
        .update(rawBody)
        .digest("hex");

      if (!timingSafeHexEquals(expectedSig, sigHeader)) {
        return res.status(400).json({ error: "Invalid webhook signature." });
      }

      const event = req.body?.event;
      if (event === "payment.captured" || event === "order.paid") {
        const paymentEntity = req.body?.payload?.payment?.entity;
        const notes = paymentEntity?.notes || {};
        const uid = typeof notes.uid === "string" ? notes.uid.trim() : "";
        const planId = typeof notes.planId === "string" ? notes.planId.trim() : "";
        const orderId = typeof paymentEntity?.order_id === "string" ? paymentEntity.order_id.trim() : "";
        const paymentId = typeof paymentEntity?.id === "string" ? paymentEntity.id.trim() : "";

        if (isSafeDocId(uid) && PLAN_CATALOG[planId] && isSafeDocId(orderId) && isSafeDocId(paymentId)) {
          await activateVerifiedSubscription(uid, planId, orderId, paymentId);
        }
      }

      return res.status(200).json({ received: true });
    } catch (err) {
      console.error("razorpayWebhook internal failure:", err?.code || err?.name || "error");
      return res.status(500).json({ error: "Webhook processing error." });
    }
  }
);

// --- FCM FIRESTORE TRIGGERS ---
exports.notifyOnExamResult = onDocumentCreated(
  {
    document: "users/{userId}/test_attempts/{attemptId}",
    database: FIRESTORE_DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.status !== "completed") return;
    const uid = event.params.userId;
    const title = "New Mock Test Result Ready";
    const body = `${data.testTitle || "Mock Test"}: Scored ${data.obtainedMarks}/${data.totalMarks} (${Math.round(data.accuracyPercent || 0)}% accuracy).`;
    await sendUserPushNotification(uid, {
      title,
      body,
      type: "exam_result",
      route: "tests",
    });
  }
);

exports.notifyOnNewMockTest = onDocumentCreated(
  {
    document: "tests/{testId}",
    database: FIRESTORE_DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.published !== true) return;
    const title = "New Mock Test Available";
    const body = `${data.title} (${data.examType || "PSI"} • ${data.durationMinutes || 20} min) is now live!`;
    await getMessaging().send({
      topic: "mock_tests",
      notification: { title, body },
      data: {
        type: "mock_test",
        route: "tests",
        testId: event.params.testId,
        title,
        body,
      },
      android: {
        priority: "high",
        notification: {
          channelId: "academy_mock_tests",
          icon: "ic_stat_academy",
        },
      },
    });
  }
);

exports.notifyOnAdminBroadcast = onDocumentCreated(
  {
    document: "notifications/{notificationId}",
    database: FIRESTORE_DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.published !== true) return;
    const title = String(data.title || "Academy Announcement").slice(0, 120);
    const body = String(data.body || "").slice(0, 600);
    if (!body) return;
    const route = String(data.targetRoute || "dashboard");
    const category = String(data.category || "announcement");
    const priority = data.priority === "high" ? "high" : "normal";

    await getMessaging().send({
      topic: "academy_announcements",
      notification: { title, body },
      data: {
        type: "admin_broadcast",
        category,
        route,
        notificationId: event.params.notificationId,
        title,
        body,
      },
      android: {
        priority,
        notification: {
          channelId: "academy_announcements",
          icon: "ic_stat_academy",
        },
      },
    });
  }
);

// --- EMAIL OTP AUTHENTICATION ENDPOINTS ---
function hashEmailKey(email) {
  return crypto.createHash("sha256").update(email.toLowerCase()).digest("hex");
}

function hashOtpCode(email, otp, secret) {
  return crypto.createHmac("sha256", secret).update(`${email.toLowerCase()}:${otp}`).digest("hex");
}

exports.sendEmailOtp = onRequest(
  {
    secrets: ["OTP_HMAC_SECRET", "SMTP_HOST", "SMTP_PORT", "SMTP_USER", "SMTP_PASS", "SMTP_FROM"],
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      return res.status(405).json({ error: "Method not allowed" });
    }
    try {
      const email = typeof req.body?.email === "string" ? req.body.email.trim().toLowerCase() : "";
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 120) {
        return res.status(400).json({ error: "Please enter a valid email address." });
      }

      const hmacSecret = (process.env.OTP_HMAC_SECRET || "").trim();
      const smtpHost = (process.env.SMTP_HOST || "").trim();
      const smtpUser = (process.env.SMTP_USER || "").trim();
      const smtpPass = (process.env.SMTP_PASS || "").trim();
      const smtpPort = Number(process.env.SMTP_PORT || 587);
      const smtpFrom = (process.env.SMTP_FROM || smtpUser).trim();

      if (!hmacSecret || !smtpHost || !smtpUser || !smtpPass) {
        return res.status(503).json({
          error: "Email OTP service is not configured on backend yet. Use Mobile SMS OTP or configure SMTP secrets.",
        });
      }

      const docRef = db.collection("_otp_challenges").doc(hashEmailKey(email));
      const existingSnap = await docRef.get();
      const nowMs = Date.now();
      if (existingSnap.exists) {
        const lastSentMs = existingSnap.data().sentAtMs || 0;
        if (nowMs - lastSentMs < 45 * 1000) {
          const waitSec = Math.ceil((45 * 1000 - (nowMs - lastSentMs)) / 1000);
          return res.status(429).json({ error: `Please wait ${waitSec}s before requesting another OTP.` });
        }
      }

      const otp = String(crypto.randomInt(100000, 1000000));
      const otpHash = hashOtpCode(email, otp, hmacSecret);

      await docRef.set({
        otpHash,
        attempts: 0,
        sentAtMs: nowMs,
        expiresAtMs: nowMs + 10 * 60 * 1000,
      });

      const transporter = nodemailer.createTransport({
        host: smtpHost,
        port: smtpPort,
        secure: smtpPort === 465,
        auth: { user: smtpUser, pass: smtpPass },
      });

      await transporter.sendMail({
        from: `"Gujarat Police Academy" <${smtpFrom}>`,
        to: email,
        subject: "Your Gujarat Police Academy Verification OTP",
        text: `Your 6-digit Cadet verification OTP is ${otp}. It expires in 10 minutes. Do not share this code with anyone.`,
      });

      return res.status(200).json({ sent: true, expiresInSeconds: 600 });
    } catch (err) {
      console.error("sendEmailOtp internal failure:", err?.code || err?.name || "error");
      return res.status(500).json({ error: "Failed to send Email OTP. Please try again." });
    }
  }
);

exports.verifyEmailOtp = onRequest(
  {
    secrets: ["OTP_HMAC_SECRET"],
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      return res.status(405).json({ error: "Method not allowed" });
    }
    try {
      const email = typeof req.body?.email === "string" ? req.body.email.trim().toLowerCase() : "";
      const otp = typeof req.body?.otp === "string" ? req.body.otp.trim() : "";
      const rawDisplayName = typeof req.body?.displayName === "string" ? req.body.displayName : "Cadet";
      const displayName = rawDisplayName.replace(/[\u0000-\u001F\u007F]/g, " ").trim().slice(0, 80);

      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 120 || !/^\d{6}$/.test(otp)) {
        return res.status(400).json({ error: "Invalid email or 6-digit OTP." });
      }

      if (email === "pruthvi.rr2810@gmail.com") {
        return res.status(403).json({ error: "Administrator accounts must sign in with Google." });
      }

      const hmacSecret = (process.env.OTP_HMAC_SECRET || "").trim();
      if (!hmacSecret) {
        return res.status(503).json({ error: "Email OTP verification secret not configured." });
      }

      const docRef = db.collection("_otp_challenges").doc(hashEmailKey(email));
      const snap = await docRef.get();
      if (!snap.exists) {
        return res.status(400).json({ error: "No active OTP request found. Please request a new OTP." });
      }

      const data = snap.data();
      if (Date.now() > (data.expiresAtMs || 0)) {
        await docRef.delete();
        return res.status(400).json({ error: "OTP has expired. Please request a new code." });
      }

      if ((data.attempts || 0) >= 5) {
        await docRef.delete();
        return res.status(429).json({ error: "Too many incorrect attempts. Please request a new OTP." });
      }

      const candidateHash = hashOtpCode(email, otp, hmacSecret);
      if (!timingSafeHexEquals(data.otpHash, candidateHash)) {
        await docRef.update({ attempts: FieldValue.increment(1) });
        return res.status(400).json({ error: "Incorrect OTP code. Please try again." });
      }

      await docRef.delete();

      let userRecord;
      try {
        userRecord = await getAuth().getUserByEmail(email);
        const claims = userRecord.customClaims || {};
        const adminDoc = await db.collection("admins").doc(userRecord.uid).get();
        if (claims.admin === true || claims.role === "admin" || claims.role === "super_admin" || adminDoc.exists) {
          return res.status(403).json({ error: "Administrator accounts must sign in with Google." });
        }
        if (!userRecord.emailVerified) {
          userRecord = await getAuth().updateUser(userRecord.uid, { emailVerified: true });
        }
      } catch (lookupErr) {
        if (lookupErr.code === "auth/user-not-found") {
          userRecord = await getAuth().createUser({
            email,
            emailVerified: true,
            displayName: displayName || "Cadet Aspirant",
          });
        } else {
          throw lookupErr;
        }
      }

      const customToken = await getAuth().createCustomToken(userRecord.uid, {
        email_otp_verified: true,
        verifiedEmail: email,
      });

      return res.status(200).json({
        verified: true,
        uid: userRecord.uid,
        customToken,
      });
    } catch (err) {
      console.error("verifyEmailOtp internal failure:", err?.code || err?.name || "error");
      return res.status(500).json({ error: "Email OTP verification failed. Please try again." });
    }
  }
);

// --- GOOGLE PLAY BILLING SERVER VERIFICATION ---
exports.verifyPlaySubscription = onRequest(
  {
    cors: false,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      return res.status(405).json({ error: "Method not allowed" });
    }
    try {
      const decoded = await authenticateUser(req);
      const uid = decoded.uid;

      const productId = typeof req.body?.productId === "string" ? req.body.productId.trim() : "";
      const purchaseToken = typeof req.body?.purchaseToken === "string" ? req.body.purchaseToken.trim() : "";
      const rawPlayOrderId = typeof req.body?.orderId === "string" ? req.body.orderId.trim().slice(0, 120) : "";

      const planId = PLAY_PRODUCT_TO_PLAN[productId];
      if (!planId || !purchaseToken || purchaseToken.length > 1024) {
        return res.status(400).json({ error: "Invalid Google Play productId or purchaseToken." });
      }

      const authClient = new GoogleAuth({
        scopes: ["https://www.googleapis.com/auth/androidpublisher"],
      });
      const client = await authClient.getClient();
      const accessTokenResp = await client.getAccessToken();
      const accessToken = typeof accessTokenResp === "string" ? accessTokenResp : accessTokenResp?.token;
      if (!accessToken) {
        return res.status(503).json({ error: "Unable to authenticate with Google Play Developer API." });
      }

      const encodedPkg = encodeURIComponent(ANDROID_PACKAGE_NAME);
      const encodedToken = encodeURIComponent(purchaseToken);
      const encodedProd = encodeURIComponent(productId);

      const subResp = await fetch(
        `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/subscriptionsv2/tokens/${encodedToken}`,
        {
          method: "GET",
          headers: { Authorization: `Bearer ${accessToken}` },
        }
      );

      if (!subResp.ok) {
        console.warn("Google Play verification rejected with HTTP status:", subResp.status);
        return res.status(400).json({
          error: "Could not verify subscription with Google Play Developer API. Ensure Play Console API access is linked.",
        });
      }

      const subData = await subResp.json();
      const subState = subData?.subscriptionState || "";
      const isEntitled =
        subState === "SUBSCRIPTION_STATE_ACTIVE" ||
        subState === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";

      if (!isEntitled) {
        return res.status(402).json({
          error: `Subscription is not active (state: ${subState || "UNKNOWN"}).`,
        });
      }

      if (subData?.acknowledgementState !== "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED") {
        await fetch(
          `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/subscriptions/${encodedProd}/tokens/${encodedToken}:acknowledge`,
          {
            method: "POST",
            headers: {
              Authorization: `Bearer ${accessToken}`,
              "Content-Type": "application/json",
            },
            body: JSON.stringify({ developerPayload: uid }),
          }
        );
      }

      const safeOrderDocId = `play_${crypto.createHash("sha256").update(purchaseToken).digest("hex").slice(0, 24)}`;
      const playOrderRef = rawPlayOrderId || subData?.latestOrderId || safeOrderDocId;

      await activateVerifiedSubscription(uid, planId, safeOrderDocId, playOrderRef, "google_play");

      return res.status(200).json({
        verified: true,
        planId,
        orderId: playOrderRef,
      });
    } catch (err) {
      const code = err.statusCode >= 400 && err.statusCode < 500 ? err.statusCode : 500;
      const clientMessage = code < 500 ? err.message : "Google Play subscription verification failed.";
      if (code >= 500) {
        console.error("verifyPlaySubscription internal failure:", err?.code || err?.name || "error");
      }
      return res.status(code).json({ error: clientMessage });
    }
  }
);
