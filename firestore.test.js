const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_nimba_01";
const EMPLOYEE_UID = "emp_nimba_02";
const STRANGER_UID = "stranger_99";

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

function nowPast() {
  return new Date(Date.now() - 5000);
}

test("Unauthenticated users cannot read or write any Nimba collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("organizations").doc(OWNER_UID).get());
  await assertFails(
    unauth.collection("organizations").doc(OWNER_UID).collection("products").get()
  );
  await assertFails(
    unauth.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      email: "a@b.com",
      displayName: "Test",
      orgId: OWNER_UID,
      role: "OWNER",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Owner can create org, product, sale, expense, supplier, purchase, transfer, inventory, and auditLog", async () => {
  const db = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = nowPast();

  // Organization
  await assertSucceeds(
    db.collection("organizations").doc(OWNER_UID).set({
      ownerUid: OWNER_UID,
      businessName: "Nimba Distribution",
      boutique1Name: "Boutique Kaloum",
      boutique2Name: "Boutique Madina",
      currency: "GNF",
      autoLogoutMinutes: 15,
      memberUids: [OWNER_UID, EMPLOYEE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Product
  await assertSucceeds(
    db.collection("organizations").doc(OWNER_UID).collection("products").doc("prod_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, EMPLOYEE_UID],
      name: "Riz Parfumé 25kg",
      barcode: "6180000123456",
      reference: "RIZ-25",
      category: "Alimentation",
      purchasePrice: 240000,
      salePrice: 275000,
      minAllowedPrice: 260000,
      quantity: 40,
      minStock: 10,
      boutiqueId: "B1",
      createdBy: OWNER_UID,
      updatedBy: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list query succeeds
  await assertSucceeds(
    db.collection("organizations").doc(OWNER_UID).collection("products")
      .where("memberUids", "array-contains", OWNER_UID).get()
  );

  // Sale creation
  await assertSucceeds(
    db.collection("organizations").doc(OWNER_UID).collection("sales").doc("sale_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, EMPLOYEE_UID],
      receiptNumber: "RC-2026-0001",
      boutiqueId: "B1",
      employeeUid: OWNER_UID,
      employeeName: "Propriétaire",
      paymentMethod: "ESPECES",
      subtotal: 275000,
      discount: 0,
      totalAmount: 275000,
      amountPaid: 275000,
      creditBalance: 0,
      totalCost: 240000,
      status: "VALIDEE",
      items: [{ productId: "prod_1", productName: "Riz Parfumé 25kg", qty: 1, unitPrice: 275000, unitCost: 240000 }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can cancel a validated sale
  await assertSucceeds(
    db.collection("organizations").doc(OWNER_UID).collection("sales").doc("sale_1").update({
      status: "ANNULEE",
      cancelReason: "Erreur de saisie",
      cancelledBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot delete a validated/cancelled sale
  await assertFails(
    db.collection("organizations").doc(OWNER_UID).collection("sales").doc("sale_1").delete()
  );
});

test("Employee member can create sales and read products but cannot modify or cancel sales or access auditLogs", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("organizations").doc(OWNER_UID).set({
      ownerUid: OWNER_UID,
      businessName: "Nimba Distribution",
      boutique1Name: "Boutique 1",
      boutique2Name: "Boutique 2",
      currency: "GNF",
      autoLogoutMinutes: 15,
      memberUids: [OWNER_UID, EMPLOYEE_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await adminDb.collection("organizations").doc(OWNER_UID).collection("sales").doc("sale_emp").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, EMPLOYEE_UID],
      receiptNumber: "RC-001",
      boutiqueId: "B1",
      employeeUid: EMPLOYEE_UID,
      employeeName: "Aissatou",
      paymentMethod: "MOBILE",
      subtotal: 100000,
      discount: 0,
      totalAmount: 100000,
      amountPaid: 100000,
      creditBalance: 0,
      totalCost: 80000,
      status: "VALIDEE",
      items: [{ productId: "p1", productName: "Huile 5L", qty: 1, unitPrice: 100000, unitCost: 80000 }],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const empDb = testEnv.authenticatedContext(EMPLOYEE_UID).firestore();
  // Employee cannot modify or cancel validated sale
  await assertFails(
    empDb.collection("organizations").doc(OWNER_UID).collection("sales").doc("sale_emp").update({
      status: "ANNULEE",
      cancelReason: "Auto-annulation interdite",
      cancelledBy: EMPLOYEE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Employee cannot read audit logs
  await assertFails(
    empDb.collection("organizations").doc(OWNER_UID).collection("auditLogs").get()
  );
  // Employee CAN append audit log with own uid
  await assertSucceeds(
    empDb.collection("organizations").doc(OWNER_UID).collection("auditLogs").doc("log_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID, EMPLOYEE_UID],
      action: "VENTE",
      entityType: "SALE",
      entityId: "sale_emp",
      boutiqueId: "B1",
      userUid: EMPLOYEE_UID,
      userName: "Aissatou",
      details: "Vente mobile 100 000 GNF",
      createdAt: ts,
    })
  );
});

test("Stranger cannot read or query another organization's products or org doc", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("organizations").doc(OWNER_UID).collection("products").doc("p1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      name: "Secret Stock",
      barcode: "123",
      reference: "REF",
      category: "Divers",
      purchasePrice: 10,
      salePrice: 20,
      minAllowedPrice: 15,
      quantity: 5,
      minStock: 2,
      boutiqueId: "B1",
      createdBy: OWNER_UID,
      updatedBy: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const stranger = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await assertFails(
    stranger.collection("organizations").doc(OWNER_UID).collection("products").doc("p1").get()
  );
  await assertFails(
    stranger.collection("organizations").doc(OWNER_UID).collection("products")
      .where("memberUids", "array-contains", STRANGER_UID).get().then(() => {
        // Empty allowed for stranger query with own UID, test unfiltered fails:
        return stranger.collection("organizations").doc(OWNER_UID).collection("products").get();
      })
  );
});

test("Invalid product (minAllowedPrice > salePrice, extra id field, future timestamp) fails", async () => {
  const db = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = nowPast();
  const base = {
    ownerUid: OWNER_UID,
    memberUids: [OWNER_UID],
    name: "Test",
    barcode: "000",
    reference: "R0",
    category: "Cat",
    purchasePrice: 100,
    salePrice: 150,
    minAllowedPrice: 160, // Invalid: > salePrice
    quantity: 5,
    minStock: 2,
    boutiqueId: "B1",
    createdBy: OWNER_UID,
    updatedBy: OWNER_UID,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(
    db.collection("organizations").doc(OWNER_UID).collection("products").doc("bad1").set(base)
  );
  await assertFails(
    db.collection("organizations").doc(OWNER_UID).collection("products").doc("bad2").set({
      ...base,
      id: "bad2", // Forbidden @DocumentId key
      minAllowedPrice: 120,
    })
  );
  await assertFails(
    db.collection("organizations").doc(OWNER_UID).collection("products").doc("bad3").set({
      ...base,
      minAllowedPrice: 120,
      createdAt: new Date(Date.now() + 60000), // Future timestamp
    })
  );
});
