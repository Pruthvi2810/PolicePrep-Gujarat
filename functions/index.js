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
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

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

async function activateVerifiedSubscription(uid, planId, razorpayOrderId, razorpayPaymentId) {
  const plan = PLAN_CATALOG[planId];
  if (!plan) {
    throw new Error(`Invalid subscription planId: ${planId}`);
  }
  const userRef = db.collection("users").doc(uid);
  const orderRef = userRef.collection("payment_orders").doc(razorpayOrderId);

  await db.runTransaction(async (tx) => {
    const [userSnap, orderSnap] = await Promise.all([tx.get(userRef), tx.get(orderRef)]);

    if (orderSnap.exists && orderSnap.data().status === "verified") {
      return;
    }

    const orderUpdate = {
      userId: uid,
      planId,
      planTitle: plan.title,
      amountInr: plan.amountInr,
      currency: "INR",
      provider: "razorpay",
      razorpayOrderId,
      razorpayPaymentId,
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
        return res.status(502).json({
          error: orderJson?.error?.description || "Failed to create Razorpay order",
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
      const code = err.statusCode || 500;
      return res.status(code).json({ error: err.message || "Internal error" });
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

      if (!orderId || !paymentId || !signature) {
        return res.status(400).json({ error: "Missing Razorpay payment verification fields." });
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
      const code = err.statusCode || 500;
      return res.status(code).json({ error: err.message || "Verification failed" });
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

        if (uid && PLAN_CATALOG[planId] && orderId && paymentId) {
          await activateVerifiedSubscription(uid, planId, orderId, paymentId);
        }
      }

      return res.status(200).json({ received: true });
    } catch (err) {
      return res.status(500).json({ error: err.message || "Webhook error" });
    }
  }
);
