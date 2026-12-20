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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: cannot read or write any PerkVault collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quests").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rewards").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      pointsBalance: 50,
      lifetimeEarned: 50,
      currentStreak: 0,
      bestStreak: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner: can initialize wallet, perform check-in update, and cannot forge negative balance or createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Mirror PerkVaultRepository.ensureWalletInitialized wallet payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 50,
      lifetimeEarned: 50,
      currentStreak: 0,
      bestStreak: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror PerkVaultRepository.performDailyCheckIn wallet update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: 75,
      lifetimeEarned: 75,
      currentStreak: 1,
      bestStreak: 1,
      lastCheckInDate: "2026-12-18",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative pointsBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Mirror performDailySpin wallet update up to 20 and SPIN transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: 125,
      lifetimeEarned: 125,
      lastSpinDate: "2026-12-18",
      spinDate: "2026-12-18",
      spinsUsedToday: 20,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_spin_1").set({
      userId: ALICE_UID,
      title: "Daily Spin #20 (+50 Coins)",
      entryType: "SPIN",
      pointsDelta: 50,
      createdAt: new Date(Date.now() - 400),
    })
  );

  // Reject exceeding 20 daily spins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      spinsUsedToday: 21,
      updatedAt: new Date(Date.now() - 350),
    })
  );

  // Mirror claimScratchCard wallet update up to 20 and SCRATCH transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: 145,
      lifetimeEarned: 145,
      scratchDate: "2026-12-18",
      scratchUsedToday: 20,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_scratch_1").set({
      userId: ALICE_UID,
      title: "Scratch Card #20 (+20 Pts)",
      entryType: "SCRATCH",
      pointsDelta: 20,
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Reject exceeding 20 daily scratch cards
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      scratchUsedToday: 21,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Owner: quests create, list, complete update, delete succeed; invalid fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Mirror PerkVaultRepository.createQuest
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").doc("q_1").set({
      userId: ALICE_UID,
      title: "Morning Hydration",
      category: "WELLNESS",
      pointsReward: 30,
      completedCount: 0,
      repeatableDaily: true,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror PerkVaultRepository.observeQuests
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").get()
  );

  // Mirror PerkVaultRepository.completeQuest
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").doc("q_1").update({
      completedCount: 1,
      lastCompletedDate: "2026-12-18",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject `@DocumentId` `id` inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").doc("q_2").set({
      id: "q_2",
      userId: ALICE_UID,
      title: "Bad Quest",
      category: "DAILY",
      pointsReward: 10,
      completedCount: 0,
      repeatableDaily: true,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").doc("q_3").set({
      userId: ALICE_UID,
      title: "Invalid Category",
      category: "UNKNOWN",
      pointsReward: 10,
      completedCount: 0,
      repeatableDaily: true,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quests").doc("q_1").delete()
  );
});

test("Owner: rewards create, list, redeem update, delete succeed; transactions are append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Mirror PerkVaultRepository.createReward
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rewards").doc("r_1").set({
      userId: ALICE_UID,
      title: "Specialty Coffee",
      description: "Iced oat latte",
      category: "TREAT",
      pointsCost: 120,
      redeemedCount: 0,
      iconKey: "COFFEE",
      featured: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror PerkVaultRepository.observeRewards
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rewards").get()
  );

  // Mirror PerkVaultRepository.redeemReward
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rewards").doc("r_1").update({
      redeemedCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mirror PerkVaultRepository.redeemReward transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      title: "Redeemed: Specialty Coffee",
      entryType: "REDEEM",
      pointsDelta: -120,
      referenceId: "r_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Mirror PerkVaultRepository.observeTransactions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").orderBy("createdAt", "desc").limit(100).get()
  );

  // Reject inconsistent sign on REDEEM transaction
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      title: "Positive Redeem Exploit",
      entryType: "REDEEM",
      pointsDelta: 500,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Reject transaction update and delete (append-only)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      pointsDelta: 9999,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's wallet, quests, rewards, or transactions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const ts = new Date(Date.now() - 10000);
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 100,
      lifetimeEarned: 100,
      currentStreak: 1,
      bestStreak: 1,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(ALICE_UID).collection("quests").doc("q_1").set({
      userId: ALICE_UID,
      title: "Alice Quest",
      category: "DAILY",
      pointsReward: 25,
      completedCount: 0,
      repeatableDaily: true,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quests").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rewards").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin config: verified admin email succeeds; spoofed unverified email and regular user fail", async () => {
  const ts = new Date(Date.now() - 5000);
  const verifiedAdminDb = testEnv.authenticatedContext("admin_1", {
    email: "rajkumari44386@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    verifiedAdminDb.collection("config").doc("app_settings").set({
      dailyCheckInBase: 25,
      dailyScratchLimit: 20,
      dailySpinLimit: 20,
      maxPayoutRupees: 250,
      updatedBy: "admin_1",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject exceeding ₹250 max payout
  await assertFails(
    verifiedAdminDb.collection("config").doc("app_settings").update({
      maxPayoutRupees: 251,
      updatedBy: "admin_1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoof attack: same email, email_verified: false MUST fail
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "rajkumari44386@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("config").doc("app_settings").update({
      dailyCheckInBase: 500,
      updatedBy: "spoof_1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-admin user can read config doc but cannot modify it
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("config").doc("app_settings").get());
  await assertFails(
    aliceDb.collection("config").doc("app_settings").update({
      dailyCheckInBase: 100,
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Payout history: owner creates PENDING payout, cannot self-approve, Bob isolated, verified admin fulfills", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext("admin_1", {
    email: "rajkumari44386@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 1200,
      lifetimeEarned: 1200,
      currentStreak: 0,
      bestStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice creates a PENDING ₹10 UPI payout
  await assertSucceeds(
    aliceDb.collection("payouts").doc("payout_1").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_upi_10",
      rewardTitle: "₹10 UPI Gift Voucher",
      rewardMethod: "UPI",
      iconKey: "UPI",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot forge COMPLETED status on create or update
  await assertFails(
    aliceDb.collection("payouts").doc("payout_bad").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_upi_10",
      rewardTitle: "₹10 UPI Gift Voucher",
      rewardMethod: "UPI",
      iconKey: "UPI",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "COMPLETED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("payouts").doc("payout_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or list all payouts
  await assertFails(bobDb.collection("payouts").doc("payout_1").get());
  await assertFails(bobDb.collection("payouts").get());

  // Verified admin can list all payouts and mark COMPLETED
  await assertSucceeds(
    verifiedAdminDb.collection("payouts").orderBy("createdAt", "desc").limit(100).get()
  );
  await assertSucceeds(
    verifiedAdminDb.collection("payouts").doc("payout_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete Alice's payout; verified admin can delete it to clear history
  await assertFails(bobDb.collection("payouts").doc("payout_1").delete());
  await assertSucceeds(verifiedAdminDb.collection("payouts").doc("payout_1").delete());
});

test("Referral +300 bonus on first withdrawal and payoutDestination fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Alice creates wallet & referral code
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 50,
      lifetimeEarned: 50,
      currentStreak: 0,
      bestStreak: 0,
      referralCode: "PT-ALICE1",
      referralCount: 0,
      referralBonusEarned: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("PT-ALICE1").set({
      code: "PT-ALICE1",
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: ts,
    })
  );

  // Bob initializes wallet with 1200 coins and applies Alice's code
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      pointsBalance: 1200,
      lifetimeEarned: 1200,
      currentStreak: 0,
      bestStreak: 0,
      referralCode: "PT-BOB123",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("referral_codes").doc("PT-ALICE1").get());
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      referredBy: ALICE_UID,
      referralRewarded: false,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Cannot apply a second referral code once set
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      referredBy: "other_user",
      referralRewarded: false,
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Cannot grant Alice +300 without flipping Bob's referralRewarded in the same transaction
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: 350,
      lifetimeEarned: 350,
      referralCount: 1,
      referralBonusEarned: 300,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Atomic transaction: Bob withdraws 1200 coins with UPI ID, flips referralRewarded=true, and credits Alice +300
  const txTime = new Date(Date.now() - 1000);
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      tx.update(bobDb.collection("users").doc(BOB_UID), {
        pointsBalance: 0,
        referralRewarded: true,
        updatedAt: txTime,
      });
      tx.update(bobDb.collection("users").doc(ALICE_UID), {
        pointsBalance: 350,
        lifetimeEarned: 350,
        referralCount: 1,
        referralBonusEarned: 300,
        updatedAt: txTime,
      });
      tx.set(bobDb.collection("payouts").doc("payout_ref_1"), {
        userId: BOB_UID,
        userDisplayName: "Bob",
        rewardId: "starter_reward_upi_10",
        rewardTitle: "₹10 UPI Gift Voucher",
        rewardMethod: "UPI",
        iconKey: "UPI",
        pointsSpent: 1200,
        rupeesValue: 10,
        status: "PENDING",
        payoutDestination: "bob@okaxis",
        userEmail: "bob@example.com",
        referralBonusAwarded: true,
        referrerId: ALICE_UID,
        createdAt: txTime,
        updatedAt: txTime,
      });
    })
  );
});

test("Admin account control: list users, adjust coins, suspend blocks user actions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext("admin_1", {
    email: "rajkumari44386@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 200,
      lifetimeEarned: 200,
      currentStreak: 1,
      bestStreak: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can list users and adjust Alice's coins + write ADMIN_ADJUST transaction
  await assertSucceeds(verifiedAdminDb.collection("users").get());
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: 500,
      lifetimeEarned: 500,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_admin_1").set({
      userId: ALICE_UID,
      title: "Admin Adjustment (+300 Coins)",
      entryType: "ADMIN_ADJUST",
      pointsDelta: 300,
      createdAt: new Date(Date.now() - 2000),
    })
  );

  // Admin suspends Alice's account
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Suspended Alice cannot update wallet or create payout
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pointsBalance: 520,
      lifetimeEarned: 520,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("payouts").doc("payout_blocked").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_upi_10",
      rewardTitle: "₹10 UPI Gift Voucher",
      rewardMethod: "UPI",
      iconKey: "UPI",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "PENDING",
      payoutDestination: "alice@upi",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User payout status tracking, admin approve with redeemCode, refuse + refund, and ban enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext("admin_1", {
    email: "rajkumari44386@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 2400,
      lifetimeEarned: 2400,
      currentStreak: 1,
      bestStreak: 1,
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice creates two pending gift card payouts
  await assertSucceeds(
    aliceDb.collection("payouts").doc("p_play").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_play_10",
      rewardTitle: "₹10 Google Play Card",
      rewardMethod: "PLAY_CARD",
      iconKey: "PLAY_CARD",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "PENDING",
      payoutDestination: "alice@gmail.com",
      refunded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("payouts").doc("p_amz").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_amazon_10",
      rewardTitle: "₹10 Amazon Gift Card",
      rewardMethod: "AMAZON",
      iconKey: "AMAZON",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "PENDING",
      payoutDestination: "alice@gmail.com",
      refunded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot forge redeemCode on create
  await assertFails(
    aliceDb.collection("payouts").doc("p_cheat").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_play_10",
      rewardTitle: "₹10 Google Play Card",
      rewardMethod: "PLAY_CARD",
      iconKey: "PLAY_CARD",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "PENDING",
      redeemCode: "FAKE-CODE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can query her own payouts; Bob cannot
  await assertSucceeds(aliceDb.collection("payouts").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("payouts").where("userId", "==", ALICE_UID).get());

  // Admin approves Google Play Card with redeem code
  await assertSucceeds(
    verifiedAdminDb.collection("payouts").doc("p_play").update({
      status: "COMPLETED",
      redeemCode: "GPLAY-9X8Y-7Z6W",
      adminNote: "Delivered to your account",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Admin refuses Amazon payout and sends to Compose queue, then refunds +1200 pts atomically
  await assertSucceeds(
    verifiedAdminDb.collection("payouts").doc("p_amz").update({
      status: "CANCELLED",
      adminNote: "Invalid email verified",
      updatedAt: new Date(Date.now() - 2500),
    })
  );
  await assertSucceeds(
    verifiedAdminDb.runTransaction(async (tx) => {
      tx.update(verifiedAdminDb.collection("users").doc(ALICE_UID), {
        pointsBalance: 3600,
        updatedAt: new Date(Date.now() - 2000),
      });
      tx.set(verifiedAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_refund_1"), {
        userId: ALICE_UID,
        title: "Refund: ₹10 Amazon Gift Card",
        entryType: "ADMIN_ADJUST",
        pointsDelta: 1200,
        referenceId: "p_amz",
        createdAt: new Date(Date.now() - 2000),
      });
      tx.update(verifiedAdminDb.collection("payouts").doc("p_amz"), {
        refunded: true,
        adminNote: "Refunded 1200 Coins",
        updatedAt: new Date(Date.now() - 2000),
      });
    })
  );

  // Admin bans Alice; Alice cannot update wallet or request new payouts
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      suspended: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Unbanned Me",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("payouts").doc("p_after_ban").set({
      userId: ALICE_UID,
      userDisplayName: "Alice",
      rewardId: "starter_reward_upi_10",
      rewardTitle: "₹10 UPI Gift Voucher",
      rewardMethod: "UPI",
      iconKey: "UPI",
      pointsSpent: 1200,
      rupeesValue: 10,
      status: "PENDING",
      payoutDestination: "alice@upi",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Super Offer: requires 3 maths games per gem and 25 gems for +300 coins box", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 20000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      pointsBalance: 50,
      lifetimeEarned: 50,
      currentStreak: 0,
      bestStreak: 0,
      greenGems: 0,
      mathsGamesCompleted: 0,
      superOffersOpened: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot forge a gem without 3 maths games
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      greenGems: 1,
      mathsGamesCompleted: 0,
      updatedAt: new Date(Date.now() - 15000),
    })
  );

  // Complete 3 maths games sequentially
  for (let i = 1; i <= 3; i++) {
    await assertSucceeds(
      aliceDb.collection("users").doc(ALICE_UID).update({
        mathsGamesCompleted: i,
        updatedAt: new Date(Date.now() - 14000 + i * 100),
      })
    );
  }

  // Claim 1 green gem and reset mathsGamesCompleted to 0
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      greenGems: 1,
      mathsGamesCompleted: 0,
      updatedAt: new Date(Date.now() - 12000),
    })
  );

  // Cannot open Super Offer box with only 1 gem
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      greenGems: 0,
      superOffersOpened: 1,
      pointsBalance: 350,
      lifetimeEarned: 350,
      updatedAt: new Date(Date.now() - 11000),
    })
  );

  // Seed 25 green gems via admin rules bypass to test submitting Super Offer claim
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      greenGems: 25,
    });
  });

  // User CANNOT self-credit +300 coins or increment superOffersOpened
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      greenGems: 0,
      superOffersOpened: 1,
      pointsBalance: 350,
      lifetimeEarned: 350,
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // User submits PENDING Super Offer claim (-25 gems reserved atomically)
  const claimTime = new Date(Date.now() - 4000);
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      tx.update(aliceDb.collection("users").doc(ALICE_UID), {
        greenGems: 0,
        updatedAt: claimTime,
      });
      tx.set(aliceDb.collection("super_offer_claims").doc("claim_1"), {
        userId: ALICE_UID,
        userDisplayName: "Alice",
        gemsSpent: 25,
        rewardCoins: 300,
        adWatched: true,
        installConfirmed: true,
        timerElapsedSeconds: 132,
        awayAppSeconds: 124,
        sessionOpenSeconds: 290,
        status: "PENDING",
        refunded: false,
        createdAt: claimTime,
        updatedAt: claimTime,
      });
    })
  );

  // Owner cannot self-approve or delete a PENDING claim
  await assertFails(
    aliceDb.collection("super_offer_claims").doc("claim_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertFails(aliceDb.collection("super_offer_claims").doc("claim_1").delete());

  // Verified Admin approves claim (+300 coins, +1 superOffersOpened, SUPER_OFFER tx)
  const adminDb = testEnv.authenticatedContext("admin_super_1", {
    email: "rajkumari44386@gmail.com",
    email_verified: true,
  }).firestore();
  const approveTime = new Date(Date.now() - 2000);
  await assertSucceeds(
    adminDb.runTransaction(async (tx) => {
      tx.update(adminDb.collection("super_offer_claims").doc("claim_1"), {
        status: "APPROVED",
        adminNote: "Verified 2m open",
        updatedAt: approveTime,
      });
      tx.update(adminDb.collection("users").doc(ALICE_UID), {
        pointsBalance: 350,
        lifetimeEarned: 350,
        superOffersOpened: 1,
        updatedAt: approveTime,
      });
      tx.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_super_1"), {
        userId: ALICE_UID,
        title: "Super Offer Box #1 Approved (+300 Coins)",
        entryType: "SUPER_OFFER",
        pointsDelta: 300,
        referenceId: "claim_1",
        createdAt: approveTime,
      });
    })
  );

  // Owner CAN delete approved claim history
  await assertSucceeds(aliceDb.collection("super_offer_claims").doc("claim_1").delete());
});

test("Delete controls: owner deletes finished payouts only; admin deletes any payout and non-self user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminUid = "admin_uid_1";
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "rajkumari44386@gmail.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID, displayName: "Alice", pointsBalance: 100, lifetimeEarned: 100,
      currentStreak: 0, bestStreak: 0, createdAt: past, updatedAt: past,
    });
    await db.collection("users").doc(adminUid).set({
      userId: adminUid, displayName: "Admin", pointsBalance: 100, lifetimeEarned: 100,
      currentStreak: 0, bestStreak: 0, createdAt: past, updatedAt: past,
    });
    const base = {
      userId: ALICE_UID, userDisplayName: "Alice", rewardId: "r1", rewardTitle: "₹10 UPI",
      rewardMethod: "UPI", iconKey: "UPI", pointsSpent: 1200, rupeesValue: 10,
      createdAt: past, updatedAt: past,
    };
    await db.collection("payouts").doc("p_pending").set({ ...base, status: "PENDING" });
    await db.collection("payouts").doc("p_done").set({ ...base, status: "COMPLETED" });
    await db.collection("payouts").doc("p_refused").set({ ...base, status: "CANCELLED" });
  });

  // Owner cannot delete PENDING payout or Bob cannot delete Alice's payouts
  await assertFails(aliceDb.collection("payouts").doc("p_pending").delete());
  await assertFails(bobDb.collection("payouts").doc("p_done").delete());

  // Owner CAN delete her COMPLETED and CANCELLED payouts
  await assertSucceeds(aliceDb.collection("payouts").doc("p_done").delete());
  await assertSucceeds(aliceDb.collection("payouts").doc("p_refused").delete());

  // Admin CAN delete PENDING payout and non-self user, CANNOT delete self
  await assertSucceeds(adminDb.collection("payouts").doc("p_pending").delete());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(adminDb.collection("users").doc(adminUid).delete());
});



