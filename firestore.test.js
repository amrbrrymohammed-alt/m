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

function validProfile(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alice Creator",
    email: "alice@example.com",
    preferredLanguage: "en",
    storageUsedBytes: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validProject(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "Project Aurora",
    style: "Cinematic",
    aspectRatio: "16:9",
    resolutionLabel: "4K",
    fps: 30,
    status: "draft",
    durationMs: 12000,
    mediaCount: 1,
    captionCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validClip(uid, projectId) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    projectId,
    name: "clip_01.mp4",
    mediaType: "video",
    localUri: "content://media/external/video/1",
    mimeType: "video/mp4",
    durationMs: 5000,
    trimStartMs: 0,
    trimEndMs: 5000,
    timelineStartMs: 0,
    speed: 1.0,
    volume: 1.0,
    opacity: 1.0,
    orderIndex: 0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or list user profiles or projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
});

test("Authenticated user can create and read own profile and project", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProject(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());
});

test("Cross-user access is denied for profile, projects, and clips", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
    await adminDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProject(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProject(BOB_UID))
  );
});

test("Shadow update with ghost field and invalid enum are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProject(ALICE_UID))
  );

  // Ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_2").set({
      ...validProject(ALICE_UID),
      isProSubscriber: true,
    })
  );

  // Invalid resolution
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_3").set({
      ...validProject(ALICE_UID),
      resolutionLabel: "8K",
    })
  );
});

test("Clip creation succeeds for existing parent project and fails for orphaned project", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProject(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .collection("clips")
      .doc("clip_1")
      .set(validClip(ALICE_UID, "proj_1"))
  );

  // Orphaned clip on missing project
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("missing_proj")
      .collection("clips")
      .doc("clip_2")
      .set(validClip(ALICE_UID, "missing_proj"))
  );
});
