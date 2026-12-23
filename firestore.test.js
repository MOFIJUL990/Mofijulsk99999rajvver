const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_A = "cust_alice";
const CUSTOMER_B = "cust_bob";
const OWNER_UID = "owner_rajveer";
const STAFF_UID = "staff_cashier";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function nowPast() {
  return new Date(Date.now() - 1000);
}

test("Unauthenticated users cannot read or write PII collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("customers").doc(CUSTOMER_A).get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("payments").get());
  await assertFails(db.collection("audit_logs").get());
  await assertFails(db.collection("staff").get());
});

test("Customer creates profile after Phone OTP without email_verified", async () => {
  const aliceDb = testEnv
    .authenticatedContext(CUSTOMER_A, {
      phone_number: "+919876543210",
      email: "alice@example.com",
      email_verified: false,
    })
    .firestore();

  const ts = nowPast();
  await assertSucceeds(
    aliceDb.collection("customers").doc(CUSTOMER_A).set({
      uid: CUSTOMER_A,
      fullName: "Alice Sharma",
      phoneE164: "+919876543210",
      email: "alice@example.com",
      phoneVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read blocked
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B).firestore();
  await assertFails(bobDb.collection("customers").doc(CUSTOMER_A).get());

  // Shadow ghost field blocked
  await assertFails(
    aliceDb.collection("customers").doc(CUSTOMER_A).update({
      isAdmin: true,
      updatedAt: nowPast(),
    })
  );
});

test("Customer cannot mutate menu or spoof Admin via unverified email", async () => {
  const spoofDb = testEnv
    .authenticatedContext("attacker_1", {
      email: "royalfashion.now@gmail.com",
      email_verified: false,
    })
    .firestore();

  const ts = nowPast();
  await assertFails(
    spoofDb.collection("menu_items").doc("item_hack").set({
      categoryId: "cat_signature",
      name: "Free Coffee",
      description: "Tampered",
      pricePaise: 100,
      available: true,
      vegetarian: true,
      featured: false,
      prepMinutes: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Verified Owner can manage menu items and settings", async () => {
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: "royalfashion.now@gmail.com",
      email_verified: true,
    })
    .firestore();

  const ts = nowPast();
  await assertSucceeds(
    ownerDb.collection("menu_items").doc("item_latte").set({
      categoryId: "cat_signature",
      name: "Rajveer Gold Latte",
      description: "Saffron espresso milk",
      pricePaise: 24000,
      available: true,
      vegetarian: true,
      featured: true,
      prepMinutes: 7,
      imageKey: "hero",
      sizeOptions: ["Regular", "Large"],
      addonIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Customer order must start PLACED & UNPAID with valid math; cannot self-mark PAID", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  const ts = nowPast();

  // Valid order succeeds
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      orderNumber: "RVC-000101",
      userId: CUSTOMER_A,
      customerName: "Alice Sharma",
      customerPhone: "+919876543210",
      orderType: "TAKEAWAY",
      status: "PLACED",
      paymentStatus: "UNPAID",
      preferredCounterMethod: "UPI",
      subtotalPaise: 20000,
      discountPaise: 0,
      taxPaise: 1000,
      totalPaise: 21000,
      idempotencyKey: "idem_12345678",
      itemCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Tampered PAID creation fails
  await assertFails(
    aliceDb.collection("orders").doc("ord_2").set({
      orderNumber: "RVC-000102",
      userId: CUSTOMER_A,
      customerName: "Alice Sharma",
      orderType: "TAKEAWAY",
      status: "PLACED",
      paymentStatus: "PAID",
      subtotalPaise: 20000,
      discountPaise: 0,
      taxPaise: 1000,
      totalPaise: 21000,
      idempotencyKey: "idem_87654321",
      itemCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot self-mark PAID on existing order
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      paymentStatus: "PAID",
      updatedAt: nowPast(),
    })
  );
});

test("Authorized staff records counter payment once; duplicate update/delete blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowPast();
    await db.collection("staff").doc(STAFF_UID).set({
      uid: STAFF_UID,
      fullName: "Counter Cashier",
      role: "STAFF",
      permissions: ["MANAGE_ORDERS", "MANAGE_PAYMENTS"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("ord_pay_1").set({
      orderNumber: "RVC-000201",
      userId: CUSTOMER_A,
      customerName: "Alice Sharma",
      orderType: "TAKEAWAY",
      status: "ACCEPTED",
      paymentStatus: "UNPAID",
      subtotalPaise: 10000,
      discountPaise: 0,
      taxPaise: 500,
      totalPaise: 10500,
      idempotencyKey: "idem_pay_1234",
      itemCount: 1,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  await assertSucceeds(
    staffDb.collection("payments").doc("ord_pay_1").set({
      orderId: "ord_pay_1",
      orderNumber: "RVC-000201",
      amountPaise: 10500,
      method: "UPI",
      staffUid: STAFF_UID,
      staffName: "Counter Cashier",
      recordedAt: nowPast(),
    })
  );

  // Immutable ledger: cannot update or delete payment record
  await assertFails(
    staffDb.collection("payments").doc("ord_pay_1").update({
      method: "CASH",
    })
  );
  await assertFails(staffDb.collection("payments").doc("ord_pay_1").delete());

  // Customer cannot read payments collection
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A).firestore();
  await assertFails(aliceDb.collection("payments").doc("ord_pay_1").get());
});
