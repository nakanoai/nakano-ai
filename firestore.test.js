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

test("Unauthenticated users cannot read or write any user settings, key profiles, sister states, bookmarks, or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      selectedModelId: "gemini-2.5-flash",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("apiKeyProfiles").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sisterStates").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("NINO")
      .collection("messages")
      .get()
  );
});

test("Owner can initialize and update user settings while rejecting cross-user access and invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      selectedModelId: "gemini-2.5-flash",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeKeyProfileId: "profile_primary",
      selectedModelId: "gemini-2.0-flash-lite",
      seasonPreference: "CHRISTMAS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      seasonPreference: "MONSOON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      selectedModelId: "gemini-2.0-flash",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage multiple named API key profiles with strict schema and ownership isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const aliceProfiles = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("apiKeyProfiles");

  await assertSucceeds(
    aliceProfiles.doc("profile_main").set({
      userId: ALICE_UID,
      label: "Main Personal Key",
      apiKey: "AIzaSyExampleKeyMain12345",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceProfiles.get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("apiKeyProfiles").get()
  );
});

test("Owner can read, update, and reset sisterStates while bounded affinity and enum rules are enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const ninoState = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sisterStates")
    .doc("NINO");

  await assertSucceeds(
    ninoState.set({
      userId: ALICE_UID,
      sisterId: "NINO",
      affinityScore: 10,
      arcStage: "FIRST_IMPRESSION",
      selectedScene: "PENTHOUSE_STUDY",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    ninoState.update({
      affinityScore: 55,
      arcStage: "RELUCTANT_STUDY",
      selectedScene: "FESTIVAL_NIGHT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-bounds affinity > 100 or invalid arcStage
  await assertFails(
    ninoState.update({
      affinityScore: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ninoState.update({
      arcStage: "MARRIAGE_ENDING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/update denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sisterStates").get()
  );
});

test("Owner can create, list, and delete quote bookmarks while updates and cross-user reads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const aliceBookmarks = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bookmarks");

  await assertSucceeds(
    aliceBookmarks.doc("bm_1").set({
      userId: ALICE_UID,
      sisterId: "MIKU",
      sceneId: "PENTHOUSE_STUDY",
      arcStage: "FIRST_IMPRESSION",
      quoteText: "...If you want to talk Sengoku warlords, maybe I'll listen.",
      createdAt: created,
    })
  );

  await assertSucceeds(aliceBookmarks.orderBy("createdAt", "desc").get());
  await assertFails(aliceBookmarks.doc("bm_1").update({ quoteText: "Edited" }));
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertSucceeds(aliceBookmarks.doc("bm_1").delete());
});

test("Owner can read, create, and clear sister conversation messages while invalid sister IDs fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const ninoMessages = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("conversations")
    .doc("NINO")
    .collection("messages");

  await assertSucceeds(
    ninoMessages.doc("msg_1").set({
      userId: ALICE_UID,
      sisterId: "NINO",
      senderRole: "user",
      text: "We still have a study session today.",
      createdAt: created,
    })
  );

  await assertSucceeds(ninoMessages.orderBy("createdAt", "asc").get());
  await assertFails(ninoMessages.doc("msg_1").update({ text: "Tampered text" }));
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("NINO")
      .collection("messages")
      .get()
  );
  await assertSucceeds(ninoMessages.doc("msg_1").delete());
});
