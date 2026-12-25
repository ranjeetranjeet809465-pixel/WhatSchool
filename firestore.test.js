const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "ranjeetranjeet809465@gmail.com";
const ADMIN_UID = "admin_owner_1";
const STUDENT_A_UID = "student_alice_1";
const STUDENT_B_UID = "student_bob_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext(emailVerified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: emailVerified,
  });
}

function studentContext(uid = STUDENT_A_UID) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@example.com`,
    email_verified: true,
  });
}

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

test("Unauthenticated student can read published notes and quizzes but cannot write or access drafts/attempts", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("notes").doc("pub_open_1").set({
      classLevel: 10,
      subjectId: "science",
      chapterNumber: 1,
      chapterTitle: "रासायनिक अभिक्रियाएँ",
      content: "सार्वजनिक नोट्स सामग्री",
      published: true,
      authorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notes").doc("draft_hidden_1").set({
      classLevel: 10,
      subjectId: "science",
      chapterNumber: 2,
      chapterTitle: "ड्राफ्ट नोट्स",
      content: "गुप्त सामग्री",
      published: false,
      authorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("quizzes").doc("pub_quiz_1").set({
      classLevel: 10,
      subjectId: "science",
      chapterNumber: 1,
      chapterTitle: "क्विज़ 1",
      questions: [{ question: "Q?", options: ["A", "B"], correctIndex: 0 }],
      published: true,
      authorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("notes").where("published", "==", true).get());
  await assertSucceeds(unauthDb.collection("notes").doc("pub_open_1").get());
  await assertSucceeds(unauthDb.collection("quizzes").where("published", "==", true).get());
  await assertSucceeds(unauthDb.collection("quizzes").doc("pub_quiz_1").get());

  await assertFails(unauthDb.collection("notes").doc("draft_hidden_1").get());
  await assertFails(unauthDb.collection("notes").get());
  await assertFails(unauthDb.collection("quizzes").get());
  await assertFails(unauthDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").get());
  await assertFails(unauthDb.collection("notes").doc("note_1").set({
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 1,
    chapterTitle: "Unauthorized",
    content: "Content",
    published: true,
    authorId: "hacker",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Admin with verified email can create, update, list, and delete notes", async () => {
  const db = adminContext(true).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(db.collection("notes").doc("c10_science_ch1").set({
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 1,
    chapterTitle: "रासायनिक अभिक्रियाएँ एवं समीकरण",
    content: "# परिचय\nरासायनिक अभिक्रिया वह प्रक्रिया है...",
    examTip: "संतुलित समीकरण में दोनों ओर परमाणुओं की संख्या समान रखें।",
    published: true,
    authorId: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(db.collection("notes").doc("c10_science_ch1").update({
    chapterTitle: "रासायनिक अभिक्रियाएँ और समीकरण (संशोधित)",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Immutable createdAt cannot change
  await assertFails(db.collection("notes").doc("c10_science_ch1").update({
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Extra ghost field rejected
  await assertFails(db.collection("notes").doc("c10_science_ch2").set({
    id: "c10_science_ch2",
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 2,
    chapterTitle: "Ghost field test",
    content: "Body",
    published: true,
    authorId: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  }));

  // Future timestamp rejected
  await assertFails(db.collection("notes").doc("c10_science_ch3").set({
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 3,
    chapterTitle: "Future timestamp",
    content: "Body",
    published: true,
    authorId: ADMIN_UID,
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  }));

  await assertSucceeds(db.collection("notes").doc("c10_science_ch1").delete());
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoofDb = adminContext(false).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(spoofDb.collection("notes").doc("spoof_note").set({
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 1,
    chapterTitle: "Spoof",
    content: "Bad",
    published: true,
    authorId: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  }));
});

test("Student can read published notes only and cannot write or list drafts", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("notes").doc("pub_note").set({
      classLevel: 12,
      subjectId: "hindi_sahitya",
      bookId: "antra",
      bookName: "अंतरा",
      chapterNumber: 1,
      chapterTitle: "देवसेना का गीत",
      content: "जयशंकर प्रसाद की प्रसिद्ध कविता...",
      published: true,
      authorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notes").doc("draft_note").set({
      classLevel: 12,
      subjectId: "hindi_sahitya",
      bookId: "antra",
      bookName: "अंतरा",
      chapterNumber: 2,
      chapterTitle: "ड्राफ्ट पाठ",
      content: "अभी तैयार नहीं",
      published: false,
      authorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const stuDb = studentContext(STUDENT_A_UID).firestore();
  await assertSucceeds(stuDb.collection("notes").where("published", "==", true).get());
  await assertSucceeds(stuDb.collection("notes").doc("pub_note").get());
  await assertFails(stuDb.collection("notes").doc("draft_note").get());
  await assertFails(stuDb.collection("notes").get());
  await assertFails(stuDb.collection("notes").doc("pub_note").delete());
});

test("Admin can manage quizzes with native question maps; invalid quiz rejected", async () => {
  const db = adminContext(true).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(db.collection("quizzes").doc("c10_science_q1").set({
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 1,
    chapterTitle: "रासायनिक अभिक्रियाएँ एवं समीकरण",
    questions: [
      {
        question: "जल का रासायनिक सूत्र क्या है?",
        options: ["CO2", "H2O", "NaCl", "O2"],
        correctIndex: 1,
        explanation: "जल में 2 हाइड्रोजन और 1 ऑक्सीजन परमाणु होते हैं।",
      },
    ],
    published: true,
    authorId: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  }));

  // Invalid correctIndex out of range
  await assertFails(db.collection("quizzes").doc("bad_q1").set({
    classLevel: 10,
    subjectId: "science",
    chapterNumber: 1,
    chapterTitle: "Bad Quiz",
    questions: [
      {
        question: "Q?",
        options: ["A", "B"],
        correctIndex: 3,
      },
    ],
    published: true,
    authorId: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  }));

  const stuDb = studentContext(STUDENT_A_UID).firestore();
  await assertSucceeds(stuDb.collection("quizzes").where("published", "==", true).get());
});

test("Quiz attempts are strictly isolated per user and immutable", async () => {
  const aliceDb = studentContext(STUDENT_A_UID).firestore();
  const bobDb = studentContext(STUDENT_B_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").doc("att_1").set({
      quizId: "c10_science_q1",
      chapterTitle: "रासायनिक अभिक्रियाएँ",
      classLevel: 10,
      subjectId: "science",
      score: 4,
      totalQuestions: 5,
      completedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").get()
  );

  // Score > totalQuestions rejected
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").doc("att_bad").set({
      quizId: "c10_science_q1",
      chapterTitle: "Invalid",
      classLevel: 10,
      subjectId: "science",
      score: 6,
      totalQuestions: 5,
      completedAt: now,
    })
  );

  // Updates forbidden on attempts
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").doc("att_1").update({
      score: 5,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").doc("att_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(STUDENT_A_UID).collection("quiz_attempts").get()
  );
});

test("Admin marker cannot be written or listed by clients", async () => {
  const stuDb = studentContext(STUDENT_A_UID).firestore();
  await assertFails(stuDb.collection("admins").doc(STUDENT_A_UID).set({ enabled: true }));
  await assertFails(stuDb.collection("admins").get());
  await assertSucceeds(stuDb.collection("admins").doc(STUDENT_A_UID).get());
});
