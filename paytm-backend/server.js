const crypto = require("crypto");
const express = require("express");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const PaytmChecksum = require("paytmchecksum");

const app = express();
app.disable("x-powered-by");
app.use((_req, res, next) => {
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("X-Frame-Options", "DENY");
  res.setHeader("Referrer-Policy", "no-referrer");
  res.setHeader("Cache-Control", "no-store");
  next();
});
app.use(express.json({ limit: "64kb" }));
app.use(express.urlencoded({ extended: true, limit: "64kb" }));

// Bounded sliding-window rate limiter (anti-bot / burst protection per IP)
const rateBuckets = new Map();
function createRateLimiter({ maxRequests, windowMs, name }) {
  return (req, res, next) => {
    const now = Date.now();
    const forwarded = String(req.headers["x-forwarded-for"] || "").split(",")[0].trim();
    const ip = forwarded || req.ip || req.socket?.remoteAddress || "unknown";
    const key = `${name}:${ip}`;
    const recent = (rateBuckets.get(key) || []).filter((ts) => now - ts < windowMs);
    if (recent.length >= maxRequests) {
      res.setHeader("Retry-After", String(Math.ceil(windowMs / 1000)));
      return res.status(429).json({ ok: false, error: "Too many requests. Please retry shortly." });
    }
    recent.push(now);
    rateBuckets.set(key, recent);
    if (rateBuckets.size > 5000) {
      for (const [k, list] of rateBuckets.entries()) {
        if (!list.length || now - list[list.length - 1] >= windowMs) {
          rateBuckets.delete(k);
        }
      }
    }
    return next();
  };
}
const initiateLimiter = createRateLimiter({ maxRequests: 20, windowMs: 60_000, name: "init" });
const callbackLimiter = createRateLimiter({ maxRequests: 60, windowMs: 60_000, name: "cb" });
const verifyLimiter = createRateLimiter({ maxRequests: 30, windowMs: 60_000, name: "verify" });

const PORT = Number(process.env.PORT || 8080);
const PAYTM_MID = (process.env.PAYTM_MID || "sIuiDe59923479807212").trim();
const PAYTM_MERCHANT_KEY = (process.env.PAYTM_MERCHANT_KEY || "").trim();
const PAYTM_WEBSITE = (process.env.PAYTM_WEBSITE || "DEFAULT").trim();
const PAYTM_ENV = (process.env.PAYTM_ENV || "PROD").trim().toUpperCase();
const PAYTM_HOST =
  PAYTM_ENV === "STAGING"
    ? "https://securegw-stage.paytm.in"
    : "https://securegw.paytm.in";
const PAYTM_UPI_ID = (
  process.env.PAYTM_UPI_ID || "paytmqr28100505010111qrzf79b4h9@paytm"
).trim();
const FIRESTORE_DATABASE_ID = (
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-clonesyn-c05381d3-d08b-4342-965d-590fef5cf47b"
).trim();
const PUBLIC_BASE_URL = (process.env.PUBLIC_BASE_URL || "").replace(/\/+$/, "");

if (!admin.apps.length) {
  admin.initializeApp();
}
const db = getFirestore(admin.app(), FIRESTORE_DATABASE_ID);

// Server-enforced INR price catalog (matches firestore.rules 1:1)
const ITEM_PRICE_CATALOG = {
  VIP_PLAN: {
    CREATOR_PRO: 299,
    creator_pro_monthly: 299,
    AGENT_PRO: 599,
    agent_pro_monthly: 599,
    SOVEREIGN_VIP: 999,
    sovereign_vip_monthly: 999,
    LIFETIME_VIP: 2499,
    lifetime_vip_unlock: 2499,
  },
  PRO_TOOL: {
    TOOL_AI_VIDEO_IMAGE_GEN: 499,
    TOOL_AI_GRAPHIC_DESIGN: 699,
  },
  SPONSORED_AD: {
    STARTER_24H: 99,
    CREATOR_7D: 499,
    ENTERPRISE_30D: 1999,
  },
};

function computeProfileId(uid) {
  const clean = String(uid || "").trim();
  if (!clean) return "";
  const digest = crypto.createHash("sha256").update(clean, "utf8").digest();
  const value = digest.readUInt32BE(0);
  const eightDigits = String(value % 100000000).padStart(8, "0");
  return `ASI03-${eightDigits}`;
}

function escapeHtml(raw) {
  return String(raw || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function isValidOrderId(orderId) {
  return /^ASI03PG[0-9A-F]{12,32}$/i.test(String(orderId || ""));
}

function resolveExpectedAmountInr(itemType, itemKey, requestedDepositAmount) {
  if (itemType === "DIRECT_DEPOSIT") {
    const amt = Math.trunc(Number(requestedDepositAmount || 0));
    if (!Number.isFinite(amt) || amt < 1 || amt > 500000) return null;
    return amt;
  }
  if (!Object.prototype.hasOwnProperty.call(ITEM_PRICE_CATALOG, itemType)) return null;
  const map = ITEM_PRICE_CATALOG[itemType];
  if (!Object.prototype.hasOwnProperty.call(map, itemKey)) return null;
  const amt = map[itemKey];
  return typeof amt === "number" && Number.isFinite(amt) && amt > 0 ? amt : null;
}

function getBaseUrl(req) {
  if (PUBLIC_BASE_URL) return PUBLIC_BASE_URL;
  const rawHost = String(req.get("host") || "").trim();
  if (!/^[a-zA-Z0-9.-]+(:[0-9]{1,5})?$/.test(rawHost)) {
    throw new Error("PUBLIC_BASE_URL must be configured or a valid Host header supplied.");
  }
  const protoHeader = String(req.headers["x-forwarded-proto"] || req.protocol || "https")
    .split(",")[0]
    .trim()
    .toLowerCase();
  const proto = protoHeader === "http" ? "http" : "https";
  return `${proto}://${rawHost}`;
}

async function authenticateFirebaseUser(req, res, next) {
  try {
    const header = String(req.headers.authorization || "");
    if (!header.startsWith("Bearer ")) {
      return res.status(401).json({ ok: false, error: "Missing Firebase Bearer token" });
    }
    const idToken = header.slice("Bearer ".length).trim();
    const decoded = await admin.auth().verifyIdToken(idToken);
    req.firebaseUser = decoded;
    return next();
  } catch (err) {
    return res.status(401).json({ ok: false, error: "Invalid Firebase auth token" });
  }
}

async function callPaytmApi(urlPath, bodyObj) {
  if (!PAYTM_MERCHANT_KEY) {
    throw new Error("PAYTM_MERCHANT_KEY is not configured in server environment.");
  }
  const signature = await PaytmChecksum.generateSignature(
    JSON.stringify(bodyObj),
    PAYTM_MERCHANT_KEY
  );
  const payload = {
    body: bodyObj,
    head: { signature },
  };
  const response = await fetch(`${PAYTM_HOST}${urlPath}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  const json = await response.json();
  return json;
}

async function fetchAndVerifyPaytmOrderStatus(orderId, expectedAmountInr) {
  const statusRes = await callPaytmApi("/v3/order/status", {
    mid: PAYTM_MID,
    orderId,
  });
  const body = statusRes && statusRes.body ? statusRes.body : {};
  const resultInfo = body.resultInfo || {};
  const resultStatus = String(resultInfo.resultStatus || "");
  const paidAmount = Number(body.txnAmount || 0);
  const txnId = String(body.txnId || "");
  const bankTxnId = String(body.bankTxnId || "");
  const paymentMode = String(body.paymentMode || "Paytm Gateway");

  const responseOrderId = String(body.orderId || "");
  const responseMid = String(body.mid || "");
  const isSuccess =
    resultStatus === "TXN_SUCCESS" &&
    (!responseOrderId || responseOrderId === orderId) &&
    (!responseMid || responseMid === PAYTM_MID) &&
    Number.isFinite(paidAmount) &&
    paidAmount >= Number(expectedAmountInr);

  return {
    isSuccess,
    resultStatus,
    resultMsg: String(resultInfo.resultMsg || ""),
    paidAmount,
    txnId,
    bankTxnId,
    paymentMode,
  };
}

app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    service: "03-global-asi-paytm-gateway",
    mid: PAYTM_MID,
    env: PAYTM_ENV,
    merchantKeyConfigured: Boolean(PAYTM_MERCHANT_KEY),
    databaseId: FIRESTORE_DATABASE_ID,
  });
});

// 1. Authenticated user initiates a server-signed Paytm transaction
app.post("/api/paytm/initiate", initiateLimiter, authenticateFirebaseUser, async (req, res) => {
  try {
    if (!PAYTM_MERCHANT_KEY) {
      return res.status(503).json({
        ok: false,
        error: "Server missing PAYTM_MERCHANT_KEY environment secret.",
      });
    }

    const uid = req.firebaseUser.uid;
    const email = String(req.firebaseUser.email || "");
    const payerName = String(req.firebaseUser.name || email || "03 User").slice(0, 80);
    const userProfileId = computeProfileId(uid);

    const itemType = String(req.body.itemType || "").trim();
    const itemKey = String(req.body.itemKey || "").trim();
    const itemTitle = String(req.body.itemTitle || "03 Global ASI Plan").trim().slice(0, 80);
    const expectedAmount = resolveExpectedAmountInr(itemType, itemKey, req.body.amountInr);

    if (!expectedAmount) {
      return res.status(400).json({ ok: false, error: "Invalid itemType or itemKey." });
    }

    const orderId = `ASI03PG${Date.now()}${crypto.randomBytes(4).toString("hex").toUpperCase()}`;
    const baseUrl = getBaseUrl(req);
    const callbackUrl = `${baseUrl}/api/paytm/callback`;

    const paytmBody = {
      requestType: "Payment",
      mid: PAYTM_MID,
      websiteName: PAYTM_WEBSITE,
      orderId,
      callbackUrl,
      txnAmount: {
        value: expectedAmount.toFixed(2),
        currency: "INR",
      },
      userInfo: {
        custId: uid,
        email,
        firstName: payerName,
      },
    };

    const initResp = await callPaytmApi(
      `/theia/api/v1/initiateTransaction?mid=${encodeURIComponent(PAYTM_MID)}&orderId=${encodeURIComponent(orderId)}`,
      paytmBody
    );
    const body = initResp && initResp.body ? initResp.body : {};
    const txnToken = String(body.txnToken || "");
    const resultInfo = body.resultInfo || {};

    if (!txnToken) {
      return res.status(502).json({
        ok: false,
        error: resultInfo.resultMsg || "Paytm initiateTransaction failed.",
        code: resultInfo.resultCode || "INIT_FAILED",
      });
    }

    // Create initial server-tracked pending record (cannot be spoofed client-side)
    await db
      .collection("payment_proofs")
      .doc(orderId)
      .set({
        userId: uid,
        userProfileId,
        userEmail: email.slice(0, 120),
        payerName,
        itemType,
        itemKey: itemKey || "CUSTOM",
        itemTitle,
        amountInr: expectedAmount,
        orderRef: orderId,
        ownerUpiId: PAYTM_UPI_ID,
        paymentApp: "Paytm Gateway",
        upiTxnId: txnToken.slice(0, 64),
        utrNumber: "",
        screenshotBase64: "",
        proofNote: `Paytm Gateway order initiated (${userProfileId})`,
        verificationStatus: "PENDING_REVIEW",
        reviewedByEmail: "",
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

    const checkoutPageUrl = `${baseUrl}/api/paytm/checkout?orderId=${encodeURIComponent(
      orderId
    )}&txnToken=${encodeURIComponent(txnToken)}`;

    return res.json({
      ok: true,
      mid: PAYTM_MID,
      orderId,
      txnToken,
      amountInr: expectedAmount,
      userProfileId,
      checkoutPageUrl,
      callbackUrl,
    });
  } catch (err) {
    console.error("Initiate error:", err);
    return res.status(500).json({ ok: false, error: "Could not start payment session." });
  }
});

// 2. Hosted auto-submitting Paytm Checkout page (works seamlessly from Android browser / Custom Tab)
app.get("/api/paytm/checkout", (req, res) => {
  const orderId = String(req.query.orderId || "").replace(/[^a-zA-Z0-9_-]/g, "");
  const txnToken = String(req.query.txnToken || "").replace(/[^a-zA-Z0-9._-]/g, "");
  if (!orderId || !txnToken) {
    return res.status(400).send("Invalid order parameters.");
  }

  const actionUrl = `${PAYTM_HOST}/theia/api/v1/showPaymentPage?mid=${encodeURIComponent(
    PAYTM_MID
  )}&orderId=${encodeURIComponent(orderId)}`;

  res.setHeader("Content-Type", "text/html; charset=utf-8");
  return res.send(`<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>03 Global ASI • Paytm Secure Checkout</title>
  <style>
    body { background:#050d1a; color:#fff; font-family:sans-serif; display:flex; align-items:center; justify-content:center; height:100vh; margin:0; text-align:center; }
    .box { padding:24px; border:1px solid #22d3ee; border-radius:16px; max-width:340px; }
  </style>
</head>
<body>
  <div class="box">
    <h3>Opening Paytm Secure Checkout...</h3>
    <p>Please complete payment. Your VIP plan will unlock automatically on return.</p>
  </div>
  <form method="post" action="${actionUrl}" name="paytm">
    <input type="hidden" name="mid" value="${PAYTM_MID}" />
    <input type="hidden" name="orderId" value="${orderId}" />
    <input type="hidden" name="txnToken" value="${txnToken}" />
  </form>
  <script>document.paytm.submit();</script>
</body>
</html>`);
});

// 3. Paytm Server Callback / Webhook -> verifies checksum + calls Paytm v3/order/status -> auto-approves Firestore!
app.post("/api/paytm/callback", callbackLimiter, async (req, res) => {
  const body = req.body || {};
  const rawOrderId = String(body.ORDERID || "").trim();
  const orderId = rawOrderId.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 64);
  const checksum = String(body.CHECKSUMHASH || "");

  let verifiedChecksum = false;
  if (PAYTM_MERCHANT_KEY && checksum) {
    const params = { ...body };
    delete params.CHECKSUMHASH;
    try {
      verifiedChecksum = await PaytmChecksum.verifySignature(
        params,
        PAYTM_MERCHANT_KEY,
        checksum
      );
    } catch (_) {
      verifiedChecksum = false;
    }
  }

  let finalStatus = "PENDING_REVIEW";
  let statusMessage = "Payment received. Please return to 03 Global ASI.";

  if (orderId && isValidOrderId(orderId)) {
    const docRef = db.collection("payment_proofs").doc(orderId);
    const snap = await docRef.get();
    if (snap.exists) {
      const existing = snap.data() || {};
      if (existing.verificationStatus === "APPROVED") {
        finalStatus = "APPROVED";
        statusMessage = "Payment Confirmed! Your 03 Global ASI VIP Plan is already ACTIVE.";
      } else {
        const statusCheck = await fetchAndVerifyPaytmOrderStatus(
          orderId,
          existing.amountInr || 1
        );

        if (statusCheck.isSuccess && verifiedChecksum) {
          finalStatus = "APPROVED";
          statusMessage = "Payment Confirmed! Your 03 Global ASI VIP Plan is now ACTIVE.";
          const utrDigits = statusCheck.bankTxnId.replace(/\D/g, "").slice(0, 12);
          await docRef.update({
            verificationStatus: "APPROVED",
            reviewedByEmail: "paytm-gateway-auto@03globalasi.com",
            upiTxnId: statusCheck.txnId || existing.upiTxnId || "",
            utrNumber: utrDigits.length === 12 ? utrDigits : existing.utrNumber || "",
            paymentApp: `Paytm ${statusCheck.paymentMode}`.slice(0, 40),
            proofNote: `Auto-verified via Paytm Gateway (Txn: ${statusCheck.txnId})`,
            updatedAt: FieldValue.serverTimestamp(),
          });
        } else if (verifiedChecksum) {
          finalStatus = statusCheck.resultStatus === "PENDING" ? "PENDING_REVIEW" : "REJECTED";
          statusMessage =
            statusCheck.resultMsg || "Payment was not completed. Please return to app and retry.";
          if (finalStatus === "REJECTED") {
            await docRef.update({
              verificationStatus: "REJECTED",
              proofNote: String(statusMessage).slice(0, 200),
              updatedAt: FieldValue.serverTimestamp(),
            });
          }
        } else {
          finalStatus = "PENDING_REVIEW";
          statusMessage = "Callback signature unverified. Please confirm status inside 03 Global ASI.";
        }
      }
    }
  }

  const returnAppUrl = `asi03://paytm-return?orderId=${encodeURIComponent(
    orderId
  )}&status=${encodeURIComponent(finalStatus)}`;
  const safeMessage = escapeHtml(String(statusMessage).slice(0, 200));
  const safeOrderId = escapeHtml(orderId);
  const safeReturnHref = escapeHtml(returnAppUrl);

  res.setHeader("Content-Type", "text/html; charset=utf-8");
  return res.send(`<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>03 Global ASI Payment Status</title>
  <style>
    body { background:#050d1a; color:#fff; font-family:sans-serif; display:flex; align-items:center; justify-content:center; height:100vh; margin:0; padding:16px; }
    .card { border:1px solid ${finalStatus === "APPROVED" ? "#10b981" : "#f59e0b"}; border-radius:18px; padding:24px; max-width:380px; text-align:center; background:#091728; }
    .btn { display:inline-block; margin-top:16px; padding:14px 22px; border-radius:12px; background:#10b981; color:#000; font-weight:800; text-decoration:none; }
  </style>
</head>
<body>
  <div class="card">
    <h2>${finalStatus === "APPROVED" ? "✅ VIP Unlocked Automatically!" : "⏳ Payment Status Updated"}</h2>
    <p>${safeMessage}</p>
    <p style="font-size:12px;color:#94a3b8;">Order ID: ${safeOrderId}</p>
    <a class="btn" href="${safeReturnHref}">Return to 03 Global ASI</a>
  </div>
  <script>
    setTimeout(function(){ window.location.href = ${JSON.stringify(returnAppUrl)}; }, 800);
  </script>
</body>
</html>`);
});

// 4. App-side instant backup verification on resume (checks Paytm server status directly)
app.post("/api/paytm/verify-order", verifyLimiter, authenticateFirebaseUser, async (req, res) => {
  try {
    const uid = req.firebaseUser.uid;
    const orderId = String(req.body.orderId || "").trim();
    if (!orderId || !isValidOrderId(orderId)) {
      return res.status(400).json({ ok: false, error: "Valid orderId is required" });
    }

    const docRef = db.collection("payment_proofs").doc(orderId);
    const snap = await docRef.get();
    if (!snap.exists) {
      return res.status(404).json({ ok: false, error: "Order not found" });
    }

    const existing = snap.data() || {};
    if (existing.userId !== uid) {
      return res.status(403).json({ ok: false, error: "Order belongs to another account" });
    }

    if (existing.verificationStatus === "APPROVED") {
      return res.json({
        ok: true,
        verificationStatus: "APPROVED",
        unlocked: true,
        message: "VIP entitlement is active!",
      });
    }

    const statusCheck = await fetchAndVerifyPaytmOrderStatus(orderId, existing.amountInr || 1);
    if (statusCheck.isSuccess) {
      const utrDigits = statusCheck.bankTxnId.replace(/\D/g, "").slice(0, 12);
      await docRef.update({
        verificationStatus: "APPROVED",
        reviewedByEmail: "paytm-gateway-auto@03globalasi.com",
        upiTxnId: statusCheck.txnId || existing.upiTxnId || "",
        utrNumber: utrDigits.length === 12 ? utrDigits : existing.utrNumber || "",
        paymentApp: `Paytm ${statusCheck.paymentMode}`.slice(0, 40),
        proofNote: `Auto-verified via Paytm Gateway (Txn: ${statusCheck.txnId})`,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return res.json({
        ok: true,
        verificationStatus: "APPROVED",
        unlocked: true,
        txnId: statusCheck.txnId,
        message: "Payment Verified by Paytm! VIP unlocked automatically.",
      });
    }

    return res.json({
      ok: true,
      verificationStatus: statusCheck.resultStatus === "PENDING" ? "PENDING_REVIEW" : "REJECTED",
      unlocked: false,
      resultStatus: statusCheck.resultStatus,
      message: statusCheck.resultMsg || "Transaction not confirmed by Paytm yet.",
    });
  } catch (err) {
    console.error("Verify error:", err);
    return res.status(500).json({ ok: false, error: "Verification failed" });
  }
});

const VALID_AD_CATEGORIES = new Set([
  "SHOPPING_MALL",
  "MEDICAL",
  "CREATOR",
  "BUSINESS_SHOP",
  "APP_SOFTWARE",
]);
const adsPublishLimiter = createRateLimiter({ maxRequests: 10, windowMs: 60_000, name: "ad_pub" });

function isSafeAdActionUrl(rawUrl) {
  const url = String(rawUrl || "").trim();
  if (!url) return true;
  if (url.length > 300) return false;
  return /^(https?:\/\/[^\s]+|tel:[0-9+\-\s]{5,24}|[0-9+\-\s]{5,24}|[A-Za-z0-9.-]+\.[A-Za-z]{2,}(\/[^\s]*)?)$/.test(url);
}

// 5. Server-verified Paid Ad Publisher (prevents fake playOrderId & double-redemption)
app.post("/api/ads/publish-verified", adsPublishLimiter, authenticateFirebaseUser, async (req, res) => {
  try {
    const uid = req.firebaseUser.uid;
    const proofId = String(req.body.proofId || "").trim();
    const advertiserName = String(req.body.advertiserName || "").trim();
    const category = String(req.body.category || "").trim();
    const headline = String(req.body.headline || "").trim();
    const description = String(req.body.description || "").trim();
    const actionUrl = String(req.body.actionUrl || "").trim();
    const ctaLabel = String(req.body.ctaLabel || "").trim();

    if (!proofId || !/^[a-zA-Z0-9_-]{3,128}$/.test(proofId)) {
      return res.status(400).json({ ok: false, error: "Valid proofId is required." });
    }
    if (advertiserName.length < 2 || advertiserName.length > 60) {
      return res.status(400).json({ ok: false, error: "advertiserName must be 2-60 characters." });
    }
    if (!VALID_AD_CATEGORIES.has(category)) {
      return res.status(400).json({ ok: false, error: "Invalid ad category." });
    }
    if (headline.length < 3 || headline.length > 80) {
      return res.status(400).json({ ok: false, error: "headline must be 3-80 characters." });
    }
    if (description.length < 5 || description.length > 200) {
      return res.status(400).json({ ok: false, error: "description must be 5-200 characters." });
    }
    if (!isSafeAdActionUrl(actionUrl)) {
      return res.status(400).json({ ok: false, error: "Invalid or unsafe actionUrl." });
    }
    if (ctaLabel.length < 2 || ctaLabel.length > 24) {
      return res.status(400).json({ ok: false, error: "ctaLabel must be 2-24 characters." });
    }

    const proofRef = db.collection("payment_proofs").doc(proofId);
    const adId = `ad_${proofId}`.slice(0, 128);
    const adRef = db.collection("sponsored_ads").doc(adId);

    const outcome = await db.runTransaction(async (tx) => {
      const proofSnap = await tx.get(proofRef);
      if (!proofSnap.exists) {
        return { status: 404, error: "Payment proof not found." };
      }
      const proof = proofSnap.data() || {};
      if (proof.userId !== uid) {
        return { status: 403, error: "Payment proof belongs to another account." };
      }
      if (proof.itemType !== "SPONSORED_AD") {
        return { status: 400, error: "Payment proof is not for a sponsored ad." };
      }
      if (proof.verificationStatus !== "APPROVED") {
        return { status: 402, error: "Payment proof is not verified yet." };
      }
      if (proof.adPublished === true) {
        return { status: 409, error: "This payment proof was already used to publish an ad." };
      }
      const expectedAmount = resolveExpectedAmountInr("SPONSORED_AD", proof.itemKey, 0);
      if (!expectedAmount || Number(proof.amountInr) !== expectedAmount) {
        return { status: 400, error: "Verified proof amount does not match ad package price." };
      }

      tx.set(adRef, {
        userId: uid,
        advertiserName,
        category,
        headline,
        description,
        actionUrl,
        ctaLabel,
        packageTier: proof.itemKey,
        amountPaidInr: expectedAmount,
        playOrderId: `PROOF_${proofId}`,
        status: "ACTIVE",
        clicks: 0,
        impressions: 0,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.update(proofRef, {
        adPublished: true,
        publishedAdId: adId,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return { status: 200, adId };
    });

    if (outcome.status !== 200) {
      return res.status(outcome.status).json({ ok: false, error: outcome.error });
    }
    return res.json({ ok: true, adId: outcome.adId, status: "ACTIVE" });
  } catch (err) {
    console.error("Publish verified ad error:", err);
    return res.status(500).json({ ok: false, error: "Could not publish verified ad." });
  }
});

app.listen(PORT, () => {
  console.log(`03 Global ASI Paytm Gateway listening on port ${PORT} (MID=${PAYTM_MID}, ENV=${PAYTM_ENV})`);
});
