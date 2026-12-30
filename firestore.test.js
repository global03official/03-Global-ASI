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

function utcDateKeyOffset(daysOffset = 0) {
  const d = new Date(Date.now() + daysOffset * 86_400_000);
  const y = d.getUTCFullYear();
  const m = String(d.getUTCMonth() + 1).padStart(2, "0");
  const day = String(d.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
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
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad_js_url").set(validAdPayload(ALICE_UID, { actionUrl: "javascript:alert(1)" })));
  await assertFails(aliceDb.collection("sponsored_ads").doc("bad_intent_url").set(validAdPayload(ALICE_UID, { actionUrl: "intent://evil/#Intent;end" })));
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
  await assertFails(founderDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(FOUNDER_UID, { paytmGatewayUrl: "https://127.0.0.1/api" })));
  await assertFails(founderDb.collection("app_config").doc("owner_payout").set(validOwnerPayoutPayload(FOUNDER_UID, { paytmGatewayUrl: "https://user:pass@pay.example.com" })));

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

  // Standalone PENDING_REVIEW without atomic used_utrs lock MUST fail
  await assertFails(
    aliceDb.collection("payment_proofs").doc("proof_no_utr_lock").set(validPaymentProofPayload(ALICE_UID))
  );
  // Spoofed userEmail MUST fail
  const spoofBatch = aliceDb.batch();
  spoofBatch.set(
    aliceDb.collection("payment_proofs").doc("proof_spoof_email"),
    validPaymentProofPayload(ALICE_UID, { userEmail: "victim@test.com", utrNumber: "432819283711" })
  );
  spoofBatch.set(
    aliceDb.collection("used_utrs").doc("432819283711"),
    { utrNumber: "432819283711", userId: ALICE_UID, proofId: "proof_spoof_email", createdAt: pastTimestamp() }
  );
  await assertFails(spoofBatch.commit());

  // Valid PENDING_REVIEW atomic submission (Profile ID + 12-digit UTR + Screenshot + used_utrs lock) succeeds
  const batch1 = aliceDb.batch();
  batch1.set(aliceDb.collection("payment_proofs").doc("proof_utr"), validPaymentProofPayload(ALICE_UID));
  batch1.set(aliceDb.collection("used_utrs").doc("432819283746"), {
    utrNumber: "432819283746",
    userId: ALICE_UID,
    proofId: "proof_utr",
    createdAt: pastTimestamp(),
  });
  await assertSucceeds(batch1.commit());

  // Valid Pro Tool atomic submission with exact ₹499 amount succeeds
  const batch2 = aliceDb.batch();
  batch2.set(
    aliceDb.collection("payment_proofs").doc("proof_pro_tool"),
    validPaymentProofPayload(ALICE_UID, {
      itemType: "PRO_TOOL",
      itemKey: "TOOL_AI_VIDEO_IMAGE_GEN",
      itemTitle: "03 Ai Video + Ai Image Generator",
      amountInr: 499,
      utrNumber: "432819283747",
    })
  );
  batch2.set(aliceDb.collection("used_utrs").doc("432819283747"), {
    utrNumber: "432819283747",
    userId: ALICE_UID,
    proofId: "proof_pro_tool",
    createdAt: pastTimestamp(),
  });
  await assertSucceeds(batch2.commit());

  // UPI callback with txnId + valid 12-digit UTR + Screenshot + Profile ID succeeds as PENDING_REVIEW
  const batch3 = aliceDb.batch();
  batch3.set(
    aliceDb.collection("payment_proofs").doc("proof_upi_pending"),
    validPaymentProofPayload(ALICE_UID, {
      verificationStatus: "PENDING_REVIEW",
      upiTxnId: "T2511231044009911",
      utrNumber: "512098765432",
      screenshotBase64: "A".repeat(120),
    })
  );
  batch3.set(aliceDb.collection("used_utrs").doc("512098765432"), {
    utrNumber: "512098765432",
    userId: ALICE_UID,
    proofId: "proof_upi_pending",
    createdAt: pastTimestamp(),
  });
  await assertSucceeds(batch3.commit());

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

function validUserProfilePayload(uid, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    userProfileId: "ASI03-48291735",
    email: "alice@test.com",
    fullName: "Alice Sharma",
    dateOfBirth: "1999-05-14",
    birthYear: 1999,
    ageVerified18Plus: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("User profiles (18+): enforces 18+ age gate, owner-only PII privacy, edit immutability, and permanent deletion", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  // Unauthenticated cannot create or read profiles
  await assertFails(
    unauthDb.collection("user_profiles").doc(ALICE_UID).set(validUserProfilePayload(ALICE_UID))
  );

  // Under-18 user rejected on server (ageVerified18Plus false OR birthYear too recent)
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set(
      validUserProfilePayload(ALICE_UID, { ageVerified18Plus: false })
    )
  );
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set(
      validUserProfilePayload(ALICE_UID, { dateOfBirth: "2012-03-10", birthYear: 2012 })
    )
  );

  // Ghost fields, short name, or creating under another user's UID rejected
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      ...validUserProfilePayload(ALICE_UID),
      role: "admin",
    })
  );
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set(
      validUserProfilePayload(ALICE_UID, { fullName: "A" })
    )
  );
  await assertFails(
    aliceDb.collection("user_profiles").doc(BOB_UID).set(validUserProfilePayload(BOB_UID))
  );
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set(
      validUserProfilePayload(ALICE_UID, { email: "spoofed@test.com" })
    )
  );

  // Valid 18+ registration succeeds
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set(validUserProfilePayload(ALICE_UID))
  );

  // Cross-user PII read, list, update, and delete are denied
  await assertFails(bobDb.collection("user_profiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_profiles").get());
  await assertFails(
    bobDb.collection("user_profiles").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(bobDb.collection("user_profiles").doc(ALICE_UID).delete());

  // Owner cannot mutate userProfileId on update
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).update({
      userProfileId: "ASI03-99999999",
      updatedAt: pastTimestamp(),
    })
  );

  // Owner CAN update Name & valid 18+ DOB
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).update({
      fullName: "Alice Verma",
      dateOfBirth: "1998-11-20",
      birthYear: 1998,
      updatedAt: pastTimestamp(),
    })
  );

  // Owner CAN permanently delete their own profile anytime
  await assertSucceeds(aliceDb.collection("user_profiles").doc(ALICE_UID).delete());
});

test("Global UTR lock: blocks cross-account duplicate 12-digit UTR reuse and prevents UTR listing", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: true }).firestore();

  const utr = "543219876543";
  const ts = pastTimestamp();

  // Unauthenticated cannot read or list UTR locks
  await assertFails(unauthDb.collection("used_utrs").doc(utr).get());
  await assertFails(aliceDb.collection("used_utrs").get());

  // Invalid UTR doc ID rejected
  await assertFails(
    aliceDb.collection("used_utrs").doc("12345").set({
      utrNumber: "12345",
      userId: ALICE_UID,
      proofId: "pay_00112233",
      createdAt: ts,
    })
  );

  // Standalone used_utrs griefing without matching payment_proofs batch MUST fail
  await assertFails(
    aliceDb.collection("used_utrs").doc(utr).set({
      utrNumber: utr,
      userId: ALICE_UID,
      proofId: "pay_00112233",
      createdAt: ts,
    })
  );

  // Alice claims UTR atomically together with her matching payment proof
  const claimBatch = aliceDb.batch();
  claimBatch.set(
    aliceDb.collection("payment_proofs").doc("pay_00112233"),
    validPaymentProofPayload(ALICE_UID, { utrNumber: utr })
  );
  claimBatch.set(aliceDb.collection("used_utrs").doc(utr), {
    utrNumber: utr,
    userId: ALICE_UID,
    proofId: "pay_00112233",
    createdAt: ts,
  });
  await assertSucceeds(claimBatch.commit());

  // Bob CANNOT overwrite, steal, or delete the claimed UTR
  await assertFails(
    bobDb.collection("used_utrs").doc(utr).set({
      utrNumber: utr,
      userId: BOB_UID,
      proofId: "pay_99887766",
      createdAt: pastTimestamp(),
    })
  );
  await assertFails(bobDb.collection("used_utrs").doc(utr).delete());

  // Only verified Founder can delete a UTR lock (e.g., after resolving false entry)
  await assertSucceeds(founderDb.collection("used_utrs").doc(utr).delete());
});

test("AI Content Reports: owner can report AI output; cross-user read blocked; Founder can review", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID, { email: FOUNDER_EMAIL, email_verified: true }).firestore();

  const reportPayload = {
    userId: ALICE_UID,
    userEmail: "alice@test.com",
    sourceScreen: "03 AI Chat",
    reason: "Misleading or Unsafe Content",
    contentExcerpt: "Sample flagged assistant snippet",
    details: "User flagged response for review",
    status: "OPEN",
    createdAt: pastTimestamp(),
  };

  await assertFails(unauthDb.collection("ai_content_reports").doc("rep_001").set(reportPayload));
  await assertFails(
    aliceDb.collection("ai_content_reports").doc("rep_001").set({ ...reportPayload, status: "RESOLVED" })
  );

  await assertSucceeds(aliceDb.collection("ai_content_reports").doc("rep_001").set(reportPayload));

  // Cross-user read & review denied
  await assertFails(bobDb.collection("ai_content_reports").doc("rep_001").get());
  await assertFails(
    bobDb.collection("ai_content_reports").doc("rep_001").update({ status: "RESOLVED" })
  );

  // Verified Founder can read and resolve report
  await assertSucceeds(founderDb.collection("ai_content_reports").doc("rep_001").get());
  await assertSucceeds(
    founderDb.collection("ai_content_reports").doc("rep_001").update({ status: "RESOLVED" })
  );
});

test("User Daily Quotas: monotonic anti-reinstall tracking blocks decrements, clock rollback, cross-user access, and delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  const todayKey = utcDateKeyOffset(0);
  const yesterdayKey = utcDateKeyOffset(-1);
  const tomorrowKey = utcDateKeyOffset(1);
  const initialQuota = {
    userId: ALICE_UID,
    dateKey: todayKey,
    chatAndVoiceUsed: 12,
    vipAiLabsUsed: 2,
    agentAndCodeUsed: 1,
    imageGenUsed: 1,
    updatedAt: pastTimestamp(),
  };

  // Unauthenticated and cross-user creates denied
  await assertFails(unauthDb.collection("user_daily_quotas").doc(ALICE_UID).set(initialQuota));
  await assertFails(bobDb.collection("user_daily_quotas").doc(ALICE_UID).set(initialQuota));

  // Alice creates her own daily quota doc
  await assertSucceeds(aliceDb.collection("user_daily_quotas").doc(ALICE_UID).set(initialQuota));

  // Cross-user read/list denied
  await assertFails(bobDb.collection("user_daily_quotas").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_daily_quotas").get());

  // Same-day decrement MUST fail (anti-tamper / anti-reset)
  await assertFails(
    aliceDb.collection("user_daily_quotas").doc(ALICE_UID).update({
      chatAndVoiceUsed: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Rolling dateKey backward MUST fail (anti-clock-rollback)
  await assertFails(
    aliceDb.collection("user_daily_quotas").doc(ALICE_UID).update({
      dateKey: yesterdayKey,
      chatAndVoiceUsed: 0,
      vipAiLabsUsed: 0,
      agentAndCodeUsed: 0,
      imageGenUsed: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Jumping far into the future MUST fail (anti-quota-reset bypass)
  await assertFails(
    aliceDb.collection("user_daily_quotas").doc(ALICE_UID).update({
      dateKey: "2099-01-01",
      chatAndVoiceUsed: 0,
      vipAiLabsUsed: 0,
      agentAndCodeUsed: 0,
      imageGenUsed: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Same-day increment succeeds
  await assertSucceeds(
    aliceDb.collection("user_daily_quotas").doc(ALICE_UID).update({
      chatAndVoiceUsed: 40,
      updatedAt: pastTimestamp(),
    })
  );

  // Next calendar day (+1 day within server timezone tolerance) reset succeeds
  await assertSucceeds(
    aliceDb.collection("user_daily_quotas").doc(ALICE_UID).update({
      dateKey: tomorrowKey,
      chatAndVoiceUsed: 1,
      vipAiLabsUsed: 0,
      agentAndCodeUsed: 0,
      imageGenUsed: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Owner delete MUST ALWAYS fail so users cannot wipe quota doc
  await assertFails(aliceDb.collection("user_daily_quotas").doc(ALICE_UID).delete());
});

test("User VIP Trials: monotonic anti-reinstall tracking blocks decrements, bounds overflow, cross-user access, and delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  const initialTrials = {
    userId: ALICE_UID,
    creatorProUsed: 2,
    agentProUsed: 1,
    sovereignVipUsed: 0,
    videoImageGenUsed: 3,
    graphicDesignUsed: 0,
    updatedAt: pastTimestamp(),
  };

  // Unauthenticated and cross-user creates denied
  await assertFails(unauthDb.collection("user_vip_trials").doc(ALICE_UID).set(initialTrials));
  await assertFails(bobDb.collection("user_vip_trials").doc(ALICE_UID).set(initialTrials));

  // Extra ghost field and out-of-bounds counter denied
  await assertFails(aliceDb.collection("user_vip_trials").doc(ALICE_UID).set({ ...initialTrials, bypass: true }));
  await assertFails(aliceDb.collection("user_vip_trials").doc(ALICE_UID).set({ ...initialTrials, creatorProUsed: 99 }));

  // Alice creates her own trial doc
  await assertSucceeds(aliceDb.collection("user_vip_trials").doc(ALICE_UID).set(initialTrials));

  // Cross-user read/list denied
  await assertFails(bobDb.collection("user_vip_trials").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_vip_trials").get());

  // Decrementing a trial counter MUST fail (prevents resetting free tests)
  await assertFails(
    aliceDb.collection("user_vip_trials").doc(ALICE_UID).update({
      creatorProUsed: 0,
      updatedAt: pastTimestamp(),
    })
  );

  // Monotonic increment succeeds
  await assertSucceeds(
    aliceDb.collection("user_vip_trials").doc(ALICE_UID).update({
      creatorProUsed: 3,
      sovereignVipUsed: 1,
      updatedAt: pastTimestamp(),
    })
  );

  // Owner delete MUST ALWAYS fail so users cannot wipe trial doc
  await assertFails(aliceDb.collection("user_vip_trials").doc(ALICE_UID).delete());
});



