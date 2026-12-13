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

test("Unauthenticated user cannot read or write user accounts, call history, transactions, or withdrawals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("call_history").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("coin_transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
});

test("Authenticated owner can create account, activate host profile, toggle online, earn coins, verify KYC, and withdraw", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      mobileNumber: "9876543210",
      displayName: "Ananya Verma",
      coinBalance: 0,
      registeredComplete: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Host setup + photo + online toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      hostAccountActive: true,
      hostOnline: true,
      hostCity: "जयपुर",
      hostLanguages: "हिंदी • English",
      hostBio: "म्यूज़िक और वीडियो चैट",
      hostVideoRate: 60,
      hostAudioRate: 30,
      hostPhotoPath: "/data/user/0/com.example/files/host_avatar.jpg",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Earn coins on received call
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      earnedCoins: 180,
      totalEarnedCoins: 180,
      totalCallsReceived: 1,
      updatedAt: new Date(Date.now() - 1200),
    })
  );

  // Reject excessive single earning cheat (> 5000)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      earnedCoins: 10000,
      totalEarnedCoins: 10000,
      totalCallsReceived: 2,
      updatedAt: new Date(Date.now() - 1100),
    })
  );

  // Submit KYC verification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "VERIFIED",
      kycFullName: "Ananya Verma",
      kycPanNumber: "ABCDE1234F",
      kycAadhaarLast4: "7890",
      kycUpiId: "ananya@upi",
      kycDocPath: "/data/user/0/com.example/files/kyc_doc.jpg",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Withdraw earned coins and record withdrawal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      earnedCoins: 80,
      updatedAt: new Date(Date.now() - 700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      coinsWithdrawn: 100,
      amountInr: 80,
      upiId: "ananya@upi",
      accountHolderName: "Ananya Verma",
      status: "PROCESSING",
      createdAt: new Date(Date.now() - 600),
    })
  );

  // Reject withdrawal below 100 coins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_2").set({
      userId: ALICE_UID,
      coinsWithdrawn: 20,
      amountInr: 16,
      upiId: "ananya@upi",
      accountHolderName: "Ananya Verma",
      status: "PROCESSING",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice withdrawals or host account", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      mobileNumber: "9876543210",
      displayName: "Alice",
      coinBalance: 100,
      earnedCoins: 250,
      registeredComplete: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      coinsWithdrawn: 100,
      amountInr: 80,
      upiId: "alice@upi",
      accountHolderName: "Alice",
      status: "COMPLETED",
      createdAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      hostOnline: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can log incoming call earnings in call_history and coin_transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("call_history").doc("call_in_1").set({
      userId: ALICE_UID,
      profileId: "caller_rohan",
      profileName: "रोहन मल्होत्रा",
      callType: "VIDEO",
      status: "COMPLETED",
      direction: "INCOMING",
      durationSeconds: 120,
      coinsSpent: 0,
      coinsEarned: 120,
      ratePerMinute: 60,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_transactions").doc("tx_earn_1").set({
      userId: ALICE_UID,
      packTitle: "इनकमिंग कॉल कमाई • रोहन मल्होत्रा",
      amountInr: 96,
      coinsDelta: 120,
      txType: "CALL_EARN",
      createdAt: now,
    })
  );
});
