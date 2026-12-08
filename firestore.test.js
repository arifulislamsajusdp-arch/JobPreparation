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

test("Unauthenticated users cannot read or write profiles, exams, bookmarks, or publicQuestions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("examAttempts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(unauthDb.collection("publicQuestions").where("published", "==", true).get());
});

test("Owner can create and partially update UserProfile matching Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ariful Islam",
      email: "ariful@gmail.com",
      preferredTheme: "SYSTEM",
      lastSyncedVersion: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredTheme: "DARK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field or immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice profile, exams, or bookmarks", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@gmail.com",
      preferredTheme: "LIGHT",
      lastSyncedVersion: 1,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("examAttempts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("ExamAttempt and UserBookmark creation, listing, and immutability rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("att_1001").set({
      userId: ALICE_UID,
      topicFilter: "SUBNETTING",
      difficultyFilter: "ALL",
      examMode: "MIXED",
      totalQuestions: 10,
      correctCount: 8,
      scorePercent: 80,
      durationSeconds: 320,
      topicBreakdown: { SUBNETTING: 80 },
      completedAt: now,
    })
  );

  // List query aligned with Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").orderBy("completedAt", "desc").get()
  );

  // ExamAttempt cannot be updated once submitted
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("att_1001").update({
      scorePercent: 100,
    })
  );

  // Reject invalid examMode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("att_bad_mode").set({
      userId: ALICE_UID,
      topicFilter: "OSI",
      difficultyFilter: "ALL",
      examMode: "INVALID_MODE",
      totalQuestions: 5,
      correctCount: 5,
      scorePercent: 100,
      durationSeconds: 100,
      topicBreakdown: { OSI: 100 },
      completedAt: now,
    })
  );

  // Reject future timestamp tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("att_1002").set({
      userId: ALICE_UID,
      topicFilter: "OSI",
      difficultyFilter: "ALL",
      examMode: "WRITTEN",
      totalQuestions: 5,
      correctCount: 5,
      scorePercent: 100,
      durationSeconds: 100,
      topicBreakdown: { OSI: 100 },
      completedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid bookmark create + list + delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("q_osi_001").set({
      userId: ALICE_UID,
      questionId: "q_osi_001",
      topic: "OSI",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("q_osi_001").delete()
  );
});

test("PublicQuestions enforces published == true query filter and blocks client writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("publicQuestions").doc("pub_1").set({
      topic: "OSI",
      questionType: "VIVA_SHORT",
      difficulty: "EASY",
      questionBn: "OSI লেয়ার কয়টি?",
      answerBn: "৭টি",
      explanationBn: "ব্যাখ্যা",
      version: 1,
      published: true,
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("publicQuestions").where("published", "==", true).limit(50).get()
  );
  await assertFails(aliceDb.collection("publicQuestions").get());
  await assertFails(
    aliceDb.collection("publicQuestions").doc("pub_2").set({ published: true })
  );
});

test("AttemptedQuestions saves per-user history and blocks cross-user access or invalid types", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attemptedQuestions").doc("q_osi_001").set({
      userId: ALICE_UID,
      questionId: "q_osi_001",
      topic: "OSI",
      questionType: "MCQ",
      attemptCount: 1,
      lastCorrect: true,
      lastAttemptedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attemptedQuestions").get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("attemptedQuestions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("attemptedQuestions").doc("q_osi_002").set({
      userId: BOB_UID,
      questionId: "q_osi_002",
      topic: "OSI",
      questionType: "MCQ",
      attemptCount: 1,
      lastCorrect: true,
      lastAttemptedAt: now,
    })
  );

  // Reject invalid questionType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attemptedQuestions").doc("q_osi_003").set({
      userId: ALICE_UID,
      questionId: "q_osi_003",
      topic: "OSI",
      questionType: "BAD_TYPE",
      attemptCount: 1,
      lastCorrect: true,
      lastAttemptedAt: now,
    })
  );
});

test("ReadQuestions isolates per-Gmail archive and supports large custom ExamAttempts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice marks a Computer Operator question as Read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("readQuestions").doc("op_excel_001").set({
      userId: ALICE_UID,
      questionId: "op_excel_001",
      track: "COMPUTER_OPERATOR",
      topic: "MS_EXCEL",
      questionType: "MCQ",
      difficulty: "EASY",
      questionBn: "MS Excel-এ ফর্মুলার শুরুতে কোন চিহ্ন বসে?",
      answerBn: "সমান (=) চিহ্ন।",
      explanationBn: "সমান ছাড়া ফর্মুলা কাজ করে না।",
      englishFormulaOrCli: "=SUM(A1:A10)",
      readAt: now,
    })
  );

  // Alice can list and delete her read archive
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("readQuestions").get()
  );

  // Bob cannot read or write Alice's read archive
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("readQuestions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("readQuestions").doc("op_excel_002").set({
      userId: BOB_UID,
      questionId: "op_excel_002",
      track: "COMPUTER_OPERATOR",
      topic: "MS_EXCEL",
      questionType: "MCQ",
      difficulty: "EASY",
      questionBn: "Test",
      answerBn: "Test",
      explanationBn: "",
      englishFormulaOrCli: "",
      readAt: now,
    })
  );

  // Reject invalid track or ghost field on readQuestions
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("readQuestions").doc("bad_track").set({
      userId: ALICE_UID,
      questionId: "bad_track",
      track: "OTHER_TRACK",
      topic: "MS_EXCEL",
      questionType: "MCQ",
      difficulty: "EASY",
      questionBn: "Test",
      answerBn: "Test",
      explanationBn: "",
      englishFormulaOrCli: "",
      readAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("readQuestions").doc("op_excel_001").delete()
  );

  // Massive custom exam attempt (80,000 questions) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("att_80000").set({
      userId: ALICE_UID,
      topicFilter: "ALL",
      difficultyFilter: "ALL",
      examMode: "MIXED",
      totalQuestions: 80000,
      correctCount: 64000,
      scorePercent: 80,
      durationSeconds: 18000,
      topicBreakdown: { MS_EXCEL: 85, SUBNETTING: 75 },
      completedAt: now,
    })
  );
});

