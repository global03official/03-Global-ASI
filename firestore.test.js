const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_advertiser";
const BOB_UID = "bob_viewer";
const FOUNDER_UID = "founder_pankaj";
const FOUNDER_EMAIL = "global03official@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 2000);
}

function validAdPayload(uid, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    advertiserName: "City Central Mega Mall",
    category: "SHOPPING_MALL",
    headline: "Mega Festive Sale 50% OFF",
    description: "Visit City Central Mall for electronics, fashion and food court offers.",
    actionUrl: "https://example.com/city-mall",
    ctaLabel: "Visit Mall",
    packageTier: "STARTER_24H",
    amountPaidInr: 99,
    playOrderId: "GPA.3311-2222-3333-44444",
    status: "ACTIVE",
    clicks: 0,
    impressions: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOwnerPayoutPayload(uid = FOUNDER_UID, overrides = {}) {
  return {
    upiId: "pankajbarman@okaxis",
    payeeName: "Pankaj Barman",
    bankLabel: "SBI Official Account",
    merchantCode: "5734",
    notePrefix: "03 Global ASI",
    paytmMid: "sIuiDe59923479807212",
    paytmGatewayUrl: "https://asi03-paytm-gateway-xyz.a.run.app",
    updatedByUid: uid,
    updatedAt: pastTimestamp(),
    ...overrides,
  };
}

function validPaymentProofPayload(uid, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    userProfileId: "ASI03-48291735",
    userEmail: "alice@test.com",
    payerName: "Alice",
    itemType: "VIP_PLAN",
    itemKey: "SOVEREIGN_VIP",
    itemTitle: "Master Sovereign VIP",
    amountInr: 999,
    orderRef: "ASI031763928112",
    ownerUpiId: "paytmqr28100505010111qrzf79b4h9@paytm",
    paymentApp: "PhonePe",
    upiTxnId: "",
    utrNumber: "432819283746",
    screenshotBase64: "A".repeat(120),
    proofNote: "Paid via PhonePe UPI",
    verificationStatus: "PENDING_REVIEW",
    reviewedByEmail: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot list, read, or create sponsored ads", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("sponsored_ads").doc("ad_1").set(validAdPayload(ALICE_UID));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("sponsored_ads").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("sponsored_ads").doc("ad_1").get());
  await assertFails(unauthDb.collection("sponsored_ads").doc("ad_2").set(validAdPayload("anon")));
});

test("Authenticated user fails unfiltered list query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  await assertFails(aliceDb.collection("sponsored_ads").get());
});

test("Authenticated user can list ACTIVE ads and own PAUSED ads", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("sponsored_ads").doc("ad_active").set(validAdPayload(ALICE_UID, { status: "ACTIVE" }));
    await ctx.firestore().collection("sponsored_ads").doc("ad_alice_paused").set(validAdPayload(ALICE_UID, { status: "PAUSED" }));
    await ctx.firestore().collection("sponsored_ads").doc("ad_bob_paused").set(validAdPayload(BOB_UID, { status: "PAUSED" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("sponsored_ads").where("status", "==", "ACTIVE").get());
  await assertSucceeds(aliceDb.collection("sponsored_ads").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("sponsored_ads").doc("ad_bob_paused").get());
});

test("Authenticated advertiser can create valid paid ad for all business categories", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  await assertSucceeds(
    aliceDb.collection("sponsored_ads").doc("mall_ad").set(validAdPayload(ALICE_UID, { category: "SHOPPING_MALL", packageTier: "STARTER_24H", amountPaidInr: 99 }))
  );
  await assertSucceeds(
    aliceDb.collection("sponsored_ads").doc("med_ad").set(validAdPayload(ALICE_UID, { category: "MEDICAL", packageTier: "CREATOR_7D", amountPaidInr: 499 }))
  );
  await assertSucceeds(
    aliceDb.collection("sponsored_ads").doc("yt_ad").set(validAdPayload(ALICE_UID, { category: "CREATOR", packageTier: "ENTERPRISE_30D", amountPaidInr: 1999 }))
  );
  await assertSucceeds(
    aliceDb.collection("sponsored_ads").doc("shop_ad").set(validAdPayload(ALICE_UID, { category: "BUSINESS_SHOP", packageTier: "STARTER_24H", amountPaidInr: 99 }))
  );
  await assertSucceeds(
    aliceDb.collection("sponsored_ads").doc("app_ad").set(validAdPayload(ALICE_UID, { category: "APP_SOFTWARE", packageTier: "CREATOR_7D", amountPaidInr: 499 }))
  );
});

test("Invalid package, amount mismatch, spoofed founder, or extra fields fail creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad1").set(validAdPayload(ALICE_UID, { packageTier: "STARTER_24H", amountPaidInr: 0 })));
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad2").set(validAdPayload(ALICE_UID, { packageTier: "FOUNDER_SHOWCASE", amountPaidInr: 0 })));
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad3").set({ ...validAdPayload(ALICE_UID), adminOverride: true }));
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad4").set(validAdPayload(BOB_UID)));
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad_order").set(validAdPayload(ALICE_UID, { playOrderId: "FREE_HACK_123" })));
  const unverifiedFounder = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: false }).firestore();
  await assertFails(unverifiedFounder.collection("sponsored_ads").doc("bad5").set(validAdPayload(FOUNDER_UID, { packageTier: "FOUNDER_SHOWCASE", amountPaidInr: 0 })));
});

test("Verified founder can create FOUNDER_SHOWCASE ad", async () => {
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    founderDb.collection("sponsored_ads").doc("founder_promo").set(
      validAdPayload(FOUNDER_UID, {
        advertiserName: "03 Global ASI Official",
        packageTier: "FOUNDER_SHOWCASE",
        amountPaidInr: 0,
        playOrderId: "FOUNDER_VERIFIED",
      })
    )
  );
});

test("Viewer can increment clicks/impressions by +1 only; cross-user edit/delete fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("sponsored_ads").doc("ad_live").set(validAdPayload(ALICE_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  await assertSucceeds(
    bobDb.collection("sponsored_ads").doc("ad_live").update({
      clicks: 1,
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("sponsored_ads").doc("ad_live").update({
      impressions: 1,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("sponsored_ads").doc("ad_live").update({
      clicks: 6,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("sponsored_ads").doc("ad_live").update({
      headline: "Hacked Headline",
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(bobDb.collection("sponsored_ads").doc("ad_live").delete());

  await assertSucceeds(
    aliceDb.collection("sponsored_ads").doc("ad_live").update({
      headline: "Updated Mega Sale 60% OFF",
      status: "PAUSED",
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(aliceDb.collection("sponsored_ads").doc("ad_live").delete());
});

test("Owner payout config: only verified founder can write; signed-in users can read", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const unverifiedFounderDb = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: false }).firestore();
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: true }).firestore();

  await assertFails(unauthDb.collection("app_config").doc("owner_payout").get());
  await assertFails(aliceDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(ALICE_UID)));
  await assertFails(unverifiedFounderDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(FOUNDER_UID)));
  await assertFails(founderDb.collection("app_config").doc("other_doc").set(validOwnerPayoutPayload(FOUNDER_UID)));
  await assertFails(founderDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(FOUNDER_UID, { upiId: "invalid-upi" })));
  await assertFails(founderDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(FOUNDER_UID, { paytmGatewayUrl: "http://insecure.example.com" })));

  await assertSucceeds(founderDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(FOUNDER_UID)));
  await assertSucceeds(aliceDb.collection("app_config").doc("owner_payout").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(founderDb.collection("app_config").doc("owner_payout").delete());
});

test("Payment proofs: users can submit UTR/AUTO_VERIFIED proofs, cannot self-approve, and only founder can approve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: true }).firestore();

  // Regular user cannot create directly as APPROVED or AUTO_VERIFIED (prevents spoofed free VIP unlocks)
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_cheat").set(
      validPaymentProofPayload(ALICE_UID, { verificationStatus: "APPROVED" })
    )
  );
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_fake_auto").set(
      validPaymentProofPayload(ALICE_UID, { verificationStatus: "AUTO_VERIFIED", upiTxnId: "T2511231044009911", utrNumber: "432819283746" })
    )
  );
  // Regular user cannot redirect ownerUpiId to a scammer VPA
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_scam_upi").set(
      validPaymentProofPayload(ALICE_UID, { ownerUpiId: "scammer@ybl" })
    )
  );
  // Regular user cannot tamper price (e.g., paying ₹1 for ₹999 Sovereign VIP or ₹10 for ₹499 AI Video Pro Tool)
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_price_tamper_vip").set(
      validPaymentProofPayload(ALICE_UID, { itemType: "VIP_PLAN", itemKey: "SOVEREIGN_VIP", amountInr: 1 })
    )
  );
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_price_tamper_tool").set(
      validPaymentProofPayload(ALICE_UID, { itemType: "PRO_TOOL", itemKey: "TOOL_AI_VIDEO_IMAGE_GEN", amountInr: 10 })
    )
  );
  // Regular user cannot submit PENDING_REVIEW without all 3 required items: valid Profile ID, 12-digit UTR, AND Screenshot
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_missing_profile_id").set(
      validPaymentProofPayload(ALICE_UID, { userProfileId: "INVALID-ID" })
    )
  );
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_missing_screenshot").set(
      validPaymentProofPayload(ALICE_UID, { utrNumber: "432819283746", screenshotBase64: "" })
    )
  );
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_missing_utr").set(
      validPaymentProofPayload(ALICE_UID, { utrNumber: "", screenshotBase64: "A".repeat(120) })
    )
  );

  // Valid PENDING_REVIEW submission with Profile ID + 12-digit UTR + Screenshot succeeds
  await assertSucceeds(
    aliceDb.collection("payment_proofs").doc("proof_utr").set(validPaymentProofPayload(ALICE_UID))
  );
  // Valid Pro Tool submission with exact ₹499 amount succeeds
  await assertSucceeds(
    aliceDb.collection("payment_proofs").doc("proof_pro_tool").set(
      validPaymentProofPayload(ALICE_UID, {
        itemType: "PRO_TOOL",
        itemKey: "TOOL_AI_VIDEO_IMAGE_GEN",
        itemTitle: "03 Ai Video + Ai Image Generator",
        amountInr: 499,
      })
    )
  );
  // UPI callback with txnId + valid 12-digit UTR + Screenshot + Profile ID succeeds as PENDING_REVIEW
  await assertSucceeds(
    aliceDb.collection("payment_proofs").doc("proof_upi_pending").set(
      validPaymentProofPayload(ALICE_UID, {
        verificationStatus: "PENDING_REVIEW",
        upiTxnId: "T2511231044009911",
        utrNumber: "512098765432",
        screenshotBase64: "A".repeat(120),
      })
    )
  );

  // Alice can query her own proofs, but NOT unfiltered list or Bob's proofs
  await assertSucceeds(aliceDb.collection("payment_proofs").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("payment_proofs").get());
  await assertFails(bobDb.collection("payment_proofs").doc("proof_utr").get());

  // Alice cannot self-approve pending proof or spoof Profile ID on update
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_utr").update({
      verificationStatus: "APPROVED",
      reviewedByEmail: FOUNDER_EMAIL,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_utr").update({
      userProfileId: "ASI03-99999999",
      updatedAt: pastTimestamp(),
    })
  );

  // Alice CAN update UTR + Screenshot + Note while still PENDING_REVIEW
  await assertSucceeds(
    aliceDb.collection("payment_proofs").doc("proof_utr").update({
      utrNumber: "432819283799",
      screenshotBase64: "B".repeat(120),
      proofNote: "Updated 12-digit UTR from PhonePe receipt",
      verificationStatus: "PENDING_REVIEW",
      updatedAt: pastTimestamp(),
    })
  );

  // Verified Founder can list all proofs and approve Alice's UTR proof
  await assertSucceeds(founderDb.collection("payment_proofs").get());
  await assertSucceeds(
    founderDb.collection("payment_proofs").doc("proof_utr").update({
      verificationStatus: "APPROVED",
      reviewedByEmail: FOUNDER_EMAIL,
      proofNote: "Verified in SBI statement",
      updatedAt: pastTimestamp(),
    })
  );

  // After APPROVED, Alice cannot tamper with approved proof
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_utr").update({
      utrNumber: "999999999999",
      verificationStatus: "PENDING_REVIEW",
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(aliceDb.collection("payment_proofs").doc("proof_utr").delete());
});
