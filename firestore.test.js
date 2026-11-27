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

test("Unauthenticated user cannot read or write routines or quiz_results", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("routines").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("routines").doc("r1").set({
      userId: ALICE_UID,
      title: "সকালের ব্যায়াম",
      hour: 6,
      minute: 30,
      enabled: true,
      category: "HEALTH",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quiz_results").get());
});

test("Owner can create, list, toggle, edit, and delete routines with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const routineRef = aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r_1");
  await assertSucceeds(
    routineRef.set({
      userId: ALICE_UID,
      title: "সকালের পড়াশোনা",
      hour: 7,
      minute: 15,
      enabled: true,
      category: "STUDY",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches repository query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );

  // Partial toggle update
  await assertSucceeds(
    routineRef.update({
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full edit update preserving createdAt
  await assertSucceeds(
    routineRef.update({
      title: "রাতের পড়াশোনা",
      hour: 21,
      minute: 0,
      enabled: true,
      category: "STUDY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost fields, extra @DocumentId id field, immutable createdAt change, and future timestamps
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r_2").set({
      id: "r_2",
      userId: ALICE_UID,
      title: "Invalid ID Field",
      hour: 8,
      minute: 0,
      enabled: true,
      category: "WORK",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    routineRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r_future").set({
      userId: ALICE_UID,
      title: "Future Time",
      hour: 8,
      minute: 0,
      enabled: true,
      category: "WORK",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("r_bad_hour").set({
      userId: ALICE_UID,
      title: "Bad Hour",
      hour: 25,
      minute: 0,
      enabled: true,
      category: "WORK",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(routineRef.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's routines and quiz results", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("routines").doc("alice_r").set({
      userId: ALICE_UID,
      title: "Alice Routine",
      hour: 6,
      minute: 0,
      enabled: true,
      category: "HEALTH",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("quiz_results").doc("alice_q").set({
      userId: ALICE_UID,
      category: "BANGLADESH",
      score: 8,
      totalQuestions: 10,
      bestStreak: 5,
      createdAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routines").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routines").doc("alice_r").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").doc("alice_r").update({
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routines").doc("alice_r").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quiz_results").get());
});

test("Owner can create and read quiz_results, but cannot update or forge invalid scores", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 1000);
  const resRef = aliceDb.collection("users").doc(ALICE_UID).collection("quiz_results").doc("q_1");

  await assertSucceeds(
    resRef.set({
      userId: ALICE_UID,
      category: "SCIENCE",
      score: 9,
      totalQuestions: 10,
      bestStreak: 6,
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_results").get()
  );

  // Updates are forbidden on quiz_results
  await assertFails(resRef.update({ score: 10 }));

  // Score cannot exceed totalQuestions
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_results").doc("q_bad").set({
      userId: ALICE_UID,
      category: "SCIENCE",
      score: 12,
      totalQuestions: 10,
      bestStreak: 5,
      createdAt: created,
    })
  );
});
