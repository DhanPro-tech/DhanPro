const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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

test("Unauthenticated users cannot read or write any workspace collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/todos`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/roadmap_folders/folder_1`).set({
      userId: ALICE_UID,
      name: "Backend",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}/notes/note_1`).set({
      userId: ALICE_UID,
      folderId: "",
      title: "Private Note",
      content: "Top secret",
      category: "Personal",
      paperColor: "WHITE",
      pinned: true,
      checklist: [],
      photoUris: [],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/notes`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/notes/note_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/notes/note_1`).update({
      title: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/notes/note_1`).delete());
});

test("Owner CRUD succeeds on folders, roadmaps, roadmap_nodes, and roadmap_edges", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_folders/rf_1`).set({
      userId: ALICE_UID,
      name: "Android Architecture",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_folders/rf_1`).update({
      name: "Mobile Engineering",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/roadmaps/rm_1`).set({
      userId: ALICE_UID,
      folderId: "rf_1",
      title: "Kotlin & Compose Mastery",
      description: "Structured track",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_nodes/rn_1`).set({
      userId: ALICE_UID,
      roadmapId: "rm_1",
      parentId: "",
      title: "Jetpack Compose Foundations",
      status: "IN_PROGRESS",
      notes: "State hoisting and recomposition",
      summary: "Core concepts",
      referenceLinks: ["https://developer.android.com/compose"],
      checklist: [{ id: "c1", text: "Read docs", checked: true }],
      milestoneDate: "2026-12-20",
      orderIndex: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_edges/re_1`).set({
      userId: ALICE_UID,
      roadmapId: "rm_1",
      sourceNodeId: "rn_1",
      targetNodeId: "rn_2",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/roadmaps`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/roadmap_nodes`).get());
});

test("Owner CRUD succeeds on mind_maps, notes, chat_sessions, chat_messages, todos, calendar_events, personal_wishes, focus_sessions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/mind_maps/mm_1`).set({
      userId: ALICE_UID,
      folderId: "",
      title: "Product Strategy",
      nodes: [{ id: "root", parentId: "", text: "DhanPro", color: "INDIGO", x: 0.5, y: 0.5 }],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/notes/n_1`).set({
      userId: ALICE_UID,
      folderId: "",
      title: "Architecture Decisions",
      content: "Modern Architectural Grid principles.",
      category: "Design",
      paperColor: "CREAM",
      pinned: false,
      checklist: [{ id: "1", text: "Verify grid contrast", checked: false }],
      photoUris: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/chat_sessions/cs_1`).set({
      userId: ALICE_UID,
      title: "Susun Roadmap Kotlin",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/chat_messages/cm_1`).set({
      userId: ALICE_UID,
      sessionId: "cs_1",
      role: "USER",
      content: "Buatkan roadmap Jetpack Compose",
      orderIndex: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/todos/t_1`).set({
      userId: ALICE_UID,
      title: "Review PRs",
      notes: "Focus on state management",
      dueDate: "2026-12-06",
      timeSlot: "09:00",
      category: "Kerja",
      priority: "HIGH",
      reminderTime: "08:45",
      completed: false,
      completedDate: "",
      focusMinutes: 25,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/todos/t_1`).update({
      completed: true,
      completedDate: "2026-12-06",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/calendar_events/ev_1`).set({
      userId: ALICE_UID,
      title: "Sprint Planning",
      date: "2026-12-08",
      timeSlot: "10:00",
      category: "Agenda",
      notes: "Quarterly review",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/personal_wishes/w_1`).set({
      userId: ALICE_UID,
      title: "Launch DhanPro v1",
      notes: "Ship a refined personal tool",
      status: "IN_PROGRESS",
      reflections: ["Completed architectural design system"],
      leafX: 0.45,
      leafY: 0.32,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/focus_sessions/fs_1`).set({
      userId: ALICE_UID,
      date: "2026-12-06",
      durationMinutes: 25,
      topic: "Compose Layout",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Hardened rules reject ghost fields, @DocumentId 'id', immutable mutations, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  // Reject 'id' field (must never be written when @DocumentId is used)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_folders/rf_bad`).set({
      id: "rf_bad",
      userId: ALICE_UID,
      name: "Bad",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/todos/t_ghost`).set({
      userId: ALICE_UID,
      title: "Ghost",
      notes: "",
      dueDate: "2026-12-06",
      timeSlot: "",
      category: "Umum",
      priority: "LOW",
      reminderTime: "",
      completed: false,
      completedDate: "",
      focusMinutes: 0,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_folders/rf_future`).set({
      userId: ALICE_UID,
      name: "Future",
      createdAt: future,
      updatedAt: future,
    })
  );

  // Reject immutable createdAt update
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_folders/rf_ok`).set({
      userId: ALICE_UID,
      name: "Valid",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/roadmap_folders/rf_ok`).update({
      name: "Changed",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
