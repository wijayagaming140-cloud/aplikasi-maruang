const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kos_123";
const BOB_UID = "bob_kos_456";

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

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wallets").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("wallets").doc("DANA").set({
      userId: ALICE_UID,
      type: "DANA",
      name: "Dompet DANA",
      balance: 150000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savings_goals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reminders").get());
});

test("Wallets: owner CRUD with Kotlin payloads succeeds; invalid types or cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create DANA wallet matching Kotlin WalletRepository payload (no `id`, optional nulls omitted)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("DANA").set({
      userId: ALICE_UID,
      type: "DANA",
      name: "Dompet DANA",
      balance: 250000,
      accountNumber: "081234567890",
      danaLink: "https://link.dana.id/minta?full_url=example",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection query matching Kotlin observeWallets
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );

  // Partial update on DANA wallet
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("DANA").update({
      balance: 300000,
      accountNumber: "081299998888",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable type change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("DANA").update({
      type: "BANK",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("CASH").set({
      id: "CASH",
      userId: ALICE_UID,
      type: "CASH",
      name: "Tunai",
      balance: 100000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user read/write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallets").doc("DANA").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallets").doc("DANA").update({
      balance: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Transactions: owner create, partial update, query, and negative bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 18000,
      walletId: "DANA",
      category: "Makan",
      note: "Warteg malam",
      occurredAtEpochMs: Date.now() - 3600000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Transfer to DANA (includes targetWalletId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      type: "TRANSFER",
      amount: 100000,
      walletId: "BANK",
      targetWalletId: "DANA",
      category: "Top Up DANA",
      occurredAtEpochMs: Date.now() - 1800000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Negative: zero or negative amount, tampered future timestamp, cross-user delete
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 0,
      walletId: "CASH",
      category: "Makan",
      occurredAtEpochMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 15000,
      walletId: "CASH",
      category: "Makan",
      occurredAtEpochMs: Date.now(),
      createdAt: new Date(Date.now() + 120000),
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("Savings goals & Reminders: owner create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savings_goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Dana Darurat Kos",
      targetAmount: 1500000,
      currentAmount: 350000,
      weeklyTarget: 75000,
      targetDateEpochMs: Date.now() + 30 * 24 * 3600 * 1000,
      iconKey: "EMERGENCY",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savings_goals").doc("goal_1").update({
      currentAmount: 425000,
      targetDateEpochMs: Date.now() + 45 * 24 * 3600 * 1000,
      completed: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savings_goals").doc("goal_bad_date").set({
      userId: ALICE_UID,
      title: "Invalid Date",
      targetAmount: 500000,
      currentAmount: 0,
      weeklyTarget: 50000,
      targetDateEpochMs: -1,
      iconKey: "PIGGY",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_kos_1").set({
      userId: ALICE_UID,
      kind: "KOS_BILL",
      title: "Bayar Sewa Kos Bulanan",
      amount: 850000,
      walletId: "DANA",
      hour: 9,
      minute: 0,
      dayOfWeek: 1,
      dayOfMonth: 5,
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_kos_1").update({
      lastPaidPeriod: "2026-11",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid reminder kind & cross-user reads
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_bad").set({
      userId: ALICE_UID,
      kind: "INVALID_KIND",
      title: "Bad",
      amount: 0,
      walletId: "DANA",
      hour: 9,
      minute: 0,
      dayOfWeek: 1,
      dayOfMonth: 1,
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savings_goals").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
});

test("Budgets, Debts & Transaction edits: owner CRUD succeeds and invalid/cross-user writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Budgets CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("TOTAL").set({
      userId: ALICE_UID,
      category: "TOTAL",
      limitAmount: 1500000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("TOTAL").update({
      limitAmount: 1800000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("BAD").set({
      userId: ALICE_UID,
      category: "Makan",
      limitAmount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );

  // Debts CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set({
      userId: ALICE_UID,
      kind: "PIUTANG",
      personName: "Budi Kos",
      title: "Patungan Galon & Token",
      amount: 35000,
      walletId: "DANA",
      dueDateEpochMs: Date.now() + 7 * 24 * 3600 * 1000,
      settled: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      settled: true,
      settledAtEpochMs: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_bad").set({
      userId: ALICE_UID,
      kind: "UNKNOWN",
      personName: "Budi",
      title: "Pinjam",
      amount: 10000,
      walletId: "CASH",
      settled: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("debts").get()
  );

  // Transaction update (edit existing transfer -> expense)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_edit").set({
      userId: ALICE_UID,
      type: "TRANSFER",
      amount: 50000,
      walletId: "BANK",
      targetWalletId: "DANA",
      category: "Top Up DANA",
      note: "Top up awal",
      occurredAtEpochMs: Date.now() - 2000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_edit").update({
      type: "EXPENSE",
      amount: 45000,
      walletId: "DANA",
      targetWalletId: null,
      category: "Makan",
      note: "Revisi makan malam",
      occurredAtEpochMs: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
