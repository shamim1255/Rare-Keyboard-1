const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";
const ADMIN_UID = "admin_user_9";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Users cannot self-approve subscription or ad-free status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid free creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      photoUrl: "",
      authProvider: "google",
      country: "BD",
      activePlanName: "",
      subscriptionStatus: "free",
      subscriptionExpiresAtMillis: 0,
      isAdFree: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attempting to escalate subscriptionStatus or isAdFree fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "active",
      isAdFree: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Attempting to create already-active user fails
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      subscriptionStatus: "active",
      isAdFree: true,
      subscriptionExpiresAtMillis: 9999999999999,
      activePlanName: "Pro",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Payments: user can create pending payment, cannot approve own payment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      planId: "plan_monthly",
      planName: "Monthly Pro",
      amountDisplay: "150 BDT",
      amount: 150,
      currency: "BDT",
      country: "BD",
      paymentMethod: "bKash",
      transactionId: "TXN88990011",
      referenceNumber: "01700000000",
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-approval fails
  await assertFails(
    aliceDb.collection("payments").doc("pay_1").update({ status: "approved" })
  );

  // Cross-user read fails
  await assertFails(bobDb.collection("payments").doc("pay_1").get());

  // Admin approval succeeds
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "superadmin" });
  });
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({ status: "approved", adminNote: "Verified bKash" })
  );
});

test("Themes: publicThemes writable only by creator, private themes isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice creates a private theme
  await assertSucceeds(
    aliceDb.collection("themes").doc("priv_1").set({
      themeName: "Alice Private",
      description: "My personal theme",
      imageUrl: "",
      category: "Custom",
      creatorId: ALICE_UID,
      creatorName: "Alice",
      isPublic: false,
      isPublished: false,
      isAdRequired: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or edit Alice's private theme
  await assertFails(bobDb.collection("themes").doc("priv_1").get());
  await assertFails(bobDb.collection("themes").doc("priv_1").update({ themeName: "Hacked" }));

  // Alice publishes a public theme
  await assertSucceeds(
    aliceDb.collection("publicThemes").doc("pub_1").set({
      themeName: "Neon Dhaka",
      description: "Cyan glow",
      imageUrl: "https://res.cloudinary.com/demo/image/upload/sample.jpg",
      category: "Community",
      creatorId: ALICE_UID,
      creatorName: "Alice",
      isPublic: true,
      isPublished: true,
      isAdRequired: false,
      reportCount: 0,
      moderationStatus: "approved",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read public theme, cannot modify it, and can report it
  await assertSucceeds(bobDb.collection("publicThemes").doc("pub_1").get());
  await assertFails(bobDb.collection("publicThemes").doc("pub_1").update({ themeName: "Hijack" }));
  await assertSucceeds(
    bobDb.collection("themeReports").doc("rep_1").set({
      themeId: "pub_1",
      reporterId: BOB_UID,
      reason: "Broken background",
      createdAt: now,
    })
  );
});

test("Favorites: strictly per-user isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("favorites").doc(`${ALICE_UID}_pub_1`).set({
      userId: ALICE_UID,
      themeId: "pub_1",
      themeName: "Neon Dhaka",
      imageUrl: "",
      category: "Community",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("favorites").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("favorites").doc(`${ALICE_UID}_pub_1`).get());
  await assertFails(bobDb.collection("favorites").get());
});
