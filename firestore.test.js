const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cafe_owner";
const BOB_UID = "bob_other_owner";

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

test("Unauthenticated users cannot read or write any cafe collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/branches`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/branches`).doc("main").set({
      userId: ALICE_UID,
      name: "الفرع الرئيسي",
      city: "طرابلس",
      activeFlag: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cloud_orders`).get());
});

test("Owner can create, update, list, and delete branches; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/branches`).doc("main_branch").set({
      userId: ALICE_UID,
      name: "الفرع الرئيسي",
      city: "طرابلس",
      activeFlag: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/branches`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/branches`).doc("main_branch").update({
      name: "فرع قرقارش الفاخر",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/branches`).doc("bad_branch").set({
      id: "bad_branch",
      userId: ALICE_UID,
      name: "Test",
      city: "طرابلس",
      activeFlag: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/branches`).doc("future_branch").set({
      userId: ALICE_UID,
      name: "Future",
      city: "طرابلس",
      activeFlag: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/branches`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/branches`).doc("main_branch").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/branches`).doc("main_branch").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update cloud_orders, cloud_inventory, and cloud_customers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_orders`).doc("main_101").set({
      userId: ALICE_UID,
      branchId: "main_branch",
      branchName: "الفرع الرئيسي",
      localOrderId: 101,
      itemsSummary: "2x كابتشينو",
      totalLyd: 12,
      paymentMethod: "SPLIT",
      orderType: "DINE_IN",
      kdsStatus: "PENDING",
      staffName: "المالك",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_orders`).doc("main_101").update({
      kdsStatus: "READY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Disallowed order total tamper on update fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_orders`).doc("main_101").update({
      totalLyd: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_inventory`).doc("main_milk").set({
      userId: ALICE_UID,
      branchId: "main_branch",
      itemKey: "milk",
      arabicName: "حليب طازج",
      currentQuantity: 24000,
      unitLabel: "لتر",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_customers`).doc("cust_1").set({
      userId: ALICE_UID,
      name: "أحمد السويحلي",
      phone: "0911234567",
      debtBalanceLyd: 15,
      loyaltyPoints: 120,
      totalSpentLyd: 200,
      createdAt: created,
      updatedAt: created,
    })
  );
});
