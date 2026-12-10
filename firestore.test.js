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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("habits").doc("h1").set({
      title: "شرب الماء",
      category: "PHYSICAL",
      streak: 0,
      lastCompletedDate: "",
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserProfile: owner can create and update water/focus, cross-user & shadow fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      dailyWaterCups: 2,
      waterGoalCups: 8,
      lastWaterDate: "2026-12-10",
      totalFocusMinutes: 25,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Allowed partial update: dailyWaterCups
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyWaterCups: 3,
      lastWaterDate: "2026-12-10",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyWaterCups: 4,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyWaterCups: 4,
      lastWaterDate: "2026-12-10",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user get/update and collection list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "مخترق",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Habits: owner CRUD mirrors Kotlin payloads, rejects id field & cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Mirror HabitRepository.addHabit (without @DocumentId "id")
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      title: "قراءة 20 دقيقة",
      category: "SELF_DEV",
      targetNote: "قبل النوم",
      streak: 0,
      lastCompletedDate: "",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection (even when queried)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );

  // Partial update: toggle completion streak
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      streak: 1,
      lastCompletedDate: "2026-12-10",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject writing explicit "id" field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_2").set({
      id: "habit_2",
      title: "مشي صباحي",
      category: "PHYSICAL",
      streak: 0,
      lastCompletedDate: "",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_3").set({
      title: "عادة غير صالحة",
      category: "INVALID_CAT",
      streak: 0,
      lastCompletedDate: "",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_4").set({
      title: "تاريخ مستقبلي",
      category: "MENTAL",
      streak: 0,
      lastCompletedDate: "",
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").delete());
});

test("JournalEntries, StudySessions & TipStates: enforce schemas and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  // JournalEntry create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journalEntries").doc("j_1").set({
      mood: "CALM",
      note: "شعور جيد بعد التأمل الصباحي",
      gratitude: "ممتن لصحتي وعائلتي",
      sleepHours: 7,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journalEntries").doc("j_1").update({
      mood: "HAPPY",
      note: "أنجزت أهدافي اليومية",
      gratitude: "ممتن لصحتي وعائلتي",
      sleepHours: 8,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // StudySession create succeeds, update denied (immutable)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studySessions").doc("s_1").set({
      subject: "الرياضيات المتقدمة",
      durationMinutes: 25,
      technique: "POMODORO",
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("studySessions").doc("s_1").update({
      durationMinutes: 90,
    })
  );

  // TipUserState create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tipStates").doc("tip_mental_1").set({
      tipId: "tip_mental_1",
      bookmarked: true,
      completed: false,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tipStates").doc("tip_mental_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Mismatched tipId in body vs docId rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tipStates").doc("tip_mental_2").set({
      tipId: "tip_other",
      bookmarked: true,
      completed: false,
      updatedAt: created,
    })
  );

  // Bob cannot list or read Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("journalEntries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("studySessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tipStates").get());
});
