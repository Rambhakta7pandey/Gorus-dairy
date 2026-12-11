const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_alice_1";
const STAFF_UID = "staff_hari_2";
const CUST_UID = "cust_sita_3";
const OTHER_CUST_UID = "cust_gita_5";
const STRANGER_UID = "stranger_bob_4";
const ADMIN_UID = "dev_admin_9";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Owner signup, multi-rate customers, granular staff permissions, and customer isolation", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID).firestore();
  const otherCustDb = testEnv.authenticatedContext(OTHER_CUST_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // 1. Owner signs up own workspace with optional cow/buffalo/pure rates & Nagarik theme
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      workspaceId: OWNER_UID,
      role: "OWNER",
      businessName: "Gorus Farm",
      ownerName: "Alice",
      phone: "+9779800000001",
      phoneNormalized: "9800000001",
      phoneVerified: true,
      defaultPricePerLitre: 110,
      cowRatePerLitre: 100,
      buffaloRatePerLitre: 120,
      pureRatePerLitre: 150,
      language: "ne",
      appTheme: "NAGARIK",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 2. Owner creates two customers (c1 & c2) and invite codes
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("c1").set({
      userId: OWNER_UID,
      name: "Sita",
      phone: "+9779841000001",
      phoneNormalized: "9841000001",
      ratePerLitre: 110,
      cowRatePerLitre: 100,
      buffaloRatePerLitre: 125,
      pureRatePerLitre: 150,
      preferredShift: "MORNING",
      preferredMilkType: "BUFFALO",
      linkedAuthUid: CUST_UID,
      status: "ACTIVE",
      registrationDate: "2026-12-10",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("c2").set({
      userId: OWNER_UID,
      name: "Gita",
      phone: "+9779841000002",
      phoneNormalized: "9841000002",
      ratePerLitre: 115,
      linkedAuthUid: OTHER_CUST_UID,
      status: "ACTIVE",
      registrationDate: "2026-12-10",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerDb.collection("invites").doc("STAFF01").set({
      code: "STAFF01",
      ownerId: OWNER_UID,
      businessName: "Gorus Farm",
      role: "STAFF",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("invites").doc("CUST01").set({
      code: "CUST01",
      ownerId: OWNER_UID,
      businessName: "Gorus Farm",
      role: "CUSTOMER",
      linkedCustomerId: "c1",
      linkedCustomerName: "Sita",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("invites").doc("CUST02").set({
      code: "CUST02",
      ownerId: OWNER_UID,
      businessName: "Gorus Farm",
      role: "CUSTOMER",
      linkedCustomerId: "c2",
      linkedCustomerName: "Gita",
      createdAt: ts,
    })
  );

  // 3. Staff joins via batch write with granular permissions (canViewFinance: false)
  const staffBatch = staffDb.batch();
  staffBatch.set(
    staffDb.collection("users").doc(OWNER_UID).collection("members").doc(STAFF_UID),
    {
      memberUid: STAFF_UID,
      ownerId: OWNER_UID,
      inviteCode: "STAFF01",
      role: "STAFF",
      displayName: "Hari",
      phone: "+9779800000002",
      canManageCustomers: true,
      canLogDeliveries: true,
      canRecordPayments: true,
      canManageProducts: true,
      canViewFinance: false,
      canViewReports: true,
      canChatCustomers: true,
      createdAt: ts,
      updatedAt: ts,
    }
  );
  staffBatch.set(staffDb.collection("users").doc(STAFF_UID), {
    userId: STAFF_UID,
    workspaceId: OWNER_UID,
    role: "STAFF",
    businessName: "Gorus Farm",
    ownerName: "Hari",
    phone: "+9779800000002",
    defaultPricePerLitre: 110,
    language: "en",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(staffBatch.commit());

  // Staff can log deliveries for c1 and c2, but cannot view Finance because canViewFinance == false
  await assertSucceeds(
    staffDb.collection("users").doc(OWNER_UID).collection("deliveries").doc("d1").set({
      userId: OWNER_UID,
      customerId: "c1",
      customerName: "Sita",
      deliveryDate: "2026-12-10",
      shift: "MORNING",
      milkType: "BUFFALO",
      quantityLitres: 2.0,
      ratePerLitre: 125,
      totalAmount: 250,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("users").doc(OWNER_UID).collection("deliveries").doc("d2").set({
      userId: OWNER_UID,
      customerId: "c2",
      customerName: "Gita",
      deliveryDate: "2026-12-10",
      shift: "EVENING",
      milkType: "COW",
      quantityLitres: 1.5,
      ratePerLitre: 115,
      totalAmount: 172.5,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(staffDb.collection("users").doc(OWNER_UID).collection("transactions").get());

  // Owner grants canViewFinance: true to Staff -> now Staff can write business finance (DANA_PITHO)
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc(STAFF_UID).update({
      canViewFinance: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    staffDb.collection("users").doc(OWNER_UID).collection("transactions").doc("tx1").set({
      userId: OWNER_UID,
      type: "EXPENSE",
      category: "DANA_PITHO",
      title: "Dana Pitho 2 bags",
      amount: 3200,
      transactionDate: "2026-12-10",
      source: "VOICE_AI",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 4. Customer Sita (c1) & Customer Gita (c2) join
  const custBatch = custDb.batch();
  custBatch.set(
    custDb.collection("users").doc(OWNER_UID).collection("members").doc(CUST_UID),
    {
      memberUid: CUST_UID,
      ownerId: OWNER_UID,
      inviteCode: "CUST01",
      role: "CUSTOMER",
      displayName: "Sita",
      linkedCustomerId: "c1",
      createdAt: ts,
    }
  );
  custBatch.set(custDb.collection("users").doc(CUST_UID), {
    userId: CUST_UID,
    workspaceId: OWNER_UID,
    role: "CUSTOMER",
    linkedCustomerId: "c1",
    businessName: "Gorus Farm",
    ownerName: "Sita",
    phone: "+9779841000001",
    defaultPricePerLitre: 110,
    language: "ne",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(custBatch.commit());

  // Sita can read her own customer doc & her own filtered deliveries, CANNOT read all customers or Gita's delivery
  await assertSucceeds(custDb.collection("users").doc(OWNER_UID).collection("customers").doc("c1").get());
  await assertFails(custDb.collection("users").doc(OWNER_UID).collection("customers").doc("c2").get());
  await assertFails(custDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("deliveries").where("customerId", "==", "c1").get()
  );
  await assertFails(custDb.collection("users").doc(OWNER_UID).collection("deliveries").get());

  // Sita can submit a PENDING payment for herself, cannot submit CONFIRMED or for Gita
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay1").set({
      userId: OWNER_UID,
      customerId: "c1",
      customerName: "Sita",
      customerAuthUid: CUST_UID,
      amount: 500,
      paymentDate: "2026-12-10",
      method: "ESEWA",
      paymentStatus: "PENDING",
      reference: "ESW-9921",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    custDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay2").set({
      userId: OWNER_UID,
      customerId: "c1",
      customerName: "Sita",
      customerAuthUid: CUST_UID,
      amount: 500,
      paymentDate: "2026-12-10",
      method: "ESEWA",
      paymentStatus: "CONFIRMED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Role escalation & stranger access blocked
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).update({
      role: "OWNER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(strangerDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(otherCustDb.collection("users").doc(OWNER_UID).collection("customers").doc("c1").get());
});

test("Dairy store visibility targeting, cart order lifecycle, chat, and personal finance isolation", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID).firestore();
  const otherCustDb = testEnv.authenticatedContext(OTHER_CUST_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Seed owner, two customers + members
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID, workspaceId: OWNER_UID, role: "OWNER",
      businessName: "Gorus Farm", ownerName: "Alice", defaultPricePerLitre: 110, language: "en",
      createdAt: ts, updatedAt: ts,
    });
    await db.collection("users").doc(CUST_UID).set({
      userId: CUST_UID, workspaceId: OWNER_UID, role: "CUSTOMER", linkedCustomerId: "c1",
      businessName: "Gorus Farm", ownerName: "Sita", defaultPricePerLitre: 110, language: "ne",
      createdAt: ts, updatedAt: ts,
    });
    await db.collection("users").doc(OWNER_UID).collection("members").doc(CUST_UID).set({
      memberUid: CUST_UID, ownerId: OWNER_UID, inviteCode: "C1", role: "CUSTOMER",
      displayName: "Sita", linkedCustomerId: "c1", createdAt: ts,
    });
    await db.collection("users").doc(OTHER_CUST_UID).set({
      userId: OTHER_CUST_UID, workspaceId: OWNER_UID, role: "CUSTOMER", linkedCustomerId: "c2",
      businessName: "Gorus Farm", ownerName: "Gita", defaultPricePerLitre: 110, language: "ne",
      createdAt: ts, updatedAt: ts,
    });
    await db.collection("users").doc(OWNER_UID).collection("members").doc(OTHER_CUST_UID).set({
      memberUid: OTHER_CUST_UID, ownerId: OWNER_UID, inviteCode: "C2", role: "CUSTOMER",
      displayName: "Gita", linkedCustomerId: "c2", createdAt: ts,
    });
  });

  // Owner adds 2 products: p1 visible to ALL, p2 visible only to c1 (Sita)
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("products").doc("p1").set({
      userId: OWNER_UID,
      name: "Pure Cow Ghee",
      category: "GHEE",
      description: "Homemade pure ghee",
      price: 1200,
      unit: "Kg",
      available: true,
      deliveryAvailable: true,
      visibleToIds: ["ALL"],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("products").doc("p2").set({
      userId: OWNER_UID,
      name: "Organic Cow Dung Compost",
      category: "COW_DUNG",
      description: "Garden manure sack",
      price: 250,
      unit: "Sack",
      available: true,
      deliveryAvailable: false,
      visibleToIds: ["c1"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Sita queries products visible to ALL or c1 -> succeeds; Gita trying to get p2 -> fails!
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("products")
      .where("visibleToIds", "array-contains-any", ["ALL", "c1"])
      .get()
  );
  await assertFails(otherCustDb.collection("users").doc(OWNER_UID).collection("products").doc("p2").get());

  // Sita places order & sends chat message; Owner updates order status
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord1").set({
      userId: OWNER_UID,
      customerId: "c1",
      customerAuthUid: CUST_UID,
      customerName: "Sita",
      itemsSummary: "1x Pure Cow Ghee",
      totalAmount: 1200,
      fulfillmentType: "DELIVERY",
      deliveryAddress: "Lalitpur",
      paymentMethod: "ESEWA",
      paymentStatus: "PENDING",
      orderStatus: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("orders").doc("ord1").update({
      orderStatus: "CONFIRMED",
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("chats").doc("c1").set({
      userId: OWNER_UID,
      customerId: "c1",
      customerAuthUid: CUST_UID,
      customerName: "Sita",
      lastMessage: "Bihana 2 litre purai dinu hola",
      lastSenderRole: "CUSTOMER",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("chats").doc("c1")
      .collection("messages").doc("m1").set({
        userId: OWNER_UID,
        threadId: "c1",
        customerId: "c1",
        customerAuthUid: CUST_UID,
        senderUid: CUST_UID,
        senderName: "Sita",
        senderRole: "CUSTOMER",
        text: "Bihana 2 litre purai dinu hola",
        createdAt: ts,
      })
  );

  // Personal finance & Patro events strictly isolated per UID
  await assertSucceeds(
    custDb.collection("users").doc(CUST_UID).collection("personalTransactions").doc("pt1").set({
      userId: CUST_UID,
      type: "EXPENSE",
      category: "SCHOOL_FEES",
      title: "Children School Fee",
      amount: 4500,
      transactionDate: "2026-12-10",
      source: "VOICE_AI",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(ownerDb.collection("users").doc(CUST_UID).collection("personalTransactions").get());
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("patroEvents").doc("ev1").set({
      userId: OWNER_UID,
      bsYear: 2083,
      bsMonth: 8,
      bsDay: 25,
      adDate: "2026-12-10",
      title: "Vet checkup for cow",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Developer Admin verification: unverified email spoof rejected, verified email and admin phone succeed", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "rambhaktapandey47@gmail.com",
    email_verified: false,
  }).firestore();
  const verifiedEmailAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "rambhaktapandey47@gmail.com",
    email_verified: true,
  }).firestore();
  const phoneAdminDb = testEnv.authenticatedContext("phone_admin_2", {
    phone_number: "+9779860981847",
  }).firestore();
  const ts = new Date(Date.now() - 5000);

  // Owner can create initial TRIAL subscription for own workspace, cannot self-approve ACTIVE
  await assertSucceeds(
    ownerDb.collection("subscriptions").doc(OWNER_UID).set({
      workspaceId: OWNER_UID,
      ownerId: OWNER_UID,
      ownerName: "Alice",
      businessName: "Gorus Farm",
      status: "TRIAL",
      trialEndsAtMs: Date.now() + 30 * 86400000,
      paidUntilMs: 0,
      disabledFeatures: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    ownerDb.collection("subscriptions").doc(OWNER_UID).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified email spoof MUST fail platform config & subscription approval
  await assertFails(
    spoofAdminDb.collection("config").doc("platform").set({
      defaultMonthlyPriceNpr: 0,
      trialDays: 365,
      disabledFeatures: [],
      updatedAt: ts,
    })
  );
  await assertFails(
    spoofAdminDb.collection("subscriptions").doc(OWNER_UID).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified Admin email & Admin phone succeed
  await assertSucceeds(
    verifiedEmailAdminDb.collection("config").doc("platform").set({
      defaultMonthlyPriceNpr: 499,
      trialDays: 30,
      disabledFeatures: [],
      paymentInstructions: "eSewa 9860981847",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    phoneAdminDb.collection("subscriptions").doc(OWNER_UID).update({
      status: "ACTIVE",
      paidUntilMs: Date.now() + 30 * 86400000,
      customMonthlyPriceNpr: 399,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner submits subscription payment receipt, Admin approves
  await assertSucceeds(
    ownerDb.collection("subscriptionPayments").doc("sp1").set({
      workspaceId: OWNER_UID,
      ownerId: OWNER_UID,
      businessName: "Gorus Farm",
      amountNpr: 399,
      months: 1,
      method: "ESEWA",
      reference: "TXN-8821",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    verifiedEmailAdminDb.collection("subscriptionPayments").doc("sp1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
