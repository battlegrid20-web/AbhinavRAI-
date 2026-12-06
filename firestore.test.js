const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shop_123";
const BOB_UID = "bob_shop_456";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Ramesh Kumar",
      mobileNumber: "9876543210",
      openingBalancePaise: 0,
      totalUdharPaise: 0,
      totalReceivedPaise: 0,
      netBalancePaise: 0,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update user profile and shop, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ramesh Kirana",
      language: "en",
      darkMode: false,
      notificationsEnabled: true,
      deletionRequested: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shops").doc("primary").set({
      userId: ALICE_UID,
      shopName: "Ramesh Kirana Store",
      ownerName: "Ramesh Gupta",
      mobileNumber: "9876543210",
      shopAddress: "MG Road, Jaipur",
      businessCategory: "Grocery & Kirana",
      invoiceCounter: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shops").get());

  // Ghost field / shadow update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update on shop succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shops").doc("primary").update({
      shopName: "Ramesh Super Mart",
      invoiceCounter: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Customer and atomic Udhar Khata transaction rules enforce integrity and forbid deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const custRef = aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1");
  const txnRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_1");

  // Atomic batch: create customer + first transaction together
  const batch = aliceDb.batch();
  batch.set(custRef, {
    userId: ALICE_UID,
    name: "Suresh Verma",
    mobileNumber: "9988776655",
    openingBalancePaise: 0,
    totalUdharPaise: 50000,
    totalReceivedPaise: 0,
    netBalancePaise: 50000,
    archived: false,
    createdAt: created,
    updatedAt: created,
  });
  batch.set(txnRef, {
    userId: ALICE_UID,
    customerId: "cust_1",
    customerName: "Suresh Verma",
    type: "GAVE",
    amountPaise: 50000,
    notes: "Sugar and Rice",
    entryDateMillis: Date.now() - 2000,
    reversed: false,
    balanceAfterPaise: 50000,
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // Empty/non-existent customer reference in transaction fails existsAfter check
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_orphan").set({
      userId: ALICE_UID,
      customerId: "missing_cust",
      customerName: "Ghost",
      type: "GAVE",
      amountPaise: 10000,
      entryDateMillis: Date.now() - 1000,
      reversed: false,
      balanceAfterPaise: 10000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Silent deletion of transaction is strictly forbidden
  await assertFails(txnRef.delete());

  // Cannot mutate transaction amount; can only mark reversed = true
  await assertFails(
    txnRef.update({
      amountPaise: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    txnRef.update({
      reversed: true,
      notes: "Reversed: Sugar and Rice",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Products, Inventory Logs, Invoices, Reminders, and Reports enforce validation and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      userId: ALICE_UID,
      name: "Basmati Rice 5kg",
      category: "Grains",
      sku: "RICE-5KG",
      purchasePricePaise: 42000,
      sellingPricePaise: 50000,
      gstPercent: 5,
      availableStock: 25,
      lowStockLimit: 5,
      unit: "bag",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_logs").doc("log_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Basmati Rice 5kg",
      movementType: "IN",
      quantityDelta: 25,
      previousStock: 0,
      newStock: 25,
      reason: "Opening stock",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_1").set({
      userId: ALICE_UID,
      invoiceNumber: "INV-0001",
      customerName: "Walk-in Customer",
      gstBill: true,
      items: [
        {
          productId: "prod_1",
          name: "Basmati Rice 5kg",
          quantity: 1,
          unitPricePaise: 50000,
          gstPercent: 5,
          lineTotalPaise: 52500,
        },
      ],
      subtotalPaise: 50000,
      discountPaise: 0,
      taxPaise: 2500,
      totalPaise: 52500,
      paidPaise: 52500,
      paymentStatus: "PAID",
      invoiceDateMillis: Date.now() - 2000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      userId: ALICE_UID,
      customerId: "cust_1",
      customerName: "Suresh Verma",
      customerMobile: "9988776655",
      pendingAmountPaise: 50000,
      channel: "WHATSAPP",
      message: "Namaste! Aapke BOOK DIGITAL WORK khate mein ₹500.00 ka payment baki hai.",
      launchStatus: "INTENT_LAUNCHED",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      reportType: "DAILY",
      periodLabel: "Today",
      startMillis: Date.now() - 86400000,
      endMillis: Date.now() - 1000,
      totalSalesPaise: 52500,
      totalCollectionsPaise: 52500,
      totalUdharPaise: 50000,
      totalPaymentsPaise: 0,
      createdAt: created,
    })
  );

  // List queries on empty & populated subcollections work for owner and fail for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").get());
});
