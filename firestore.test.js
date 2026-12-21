const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_astra_01";
const BOB_UID = "bob_astra_02";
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

test("Unauthenticated users cannot read or write any ASTRA collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("agentTasks").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("videoProjects").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("lifeItems").get());
});

test("Owner can create, update, list, and delete conversations & messages matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");

  await assertSucceeds(convRef.set({
    userId: ALICE_UID,
    title: "Space exploration ideas",
    mode: "SMART",
    pinned: false,
    lastMessage: "",
    messageCount: 0,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(convRef.update({
    pinned: true,
    lastMessage: "Here are 5 concepts",
    messageCount: 2,
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get());

  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(msgRef.set({
    userId: ALICE_UID,
    role: "user",
    text: "Hello ASTRA!",
    mode: "SMART",
    modelUsed: "user",
    hasImage: false,
    createdAt: now,
    updatedAt: now,
  }));

  // Reject extra `id` field
  await assertFails(convRef.collection("messages").doc("msg_2").set({
    id: "msg_2",
    userId: ALICE_UID,
    role: "user",
    text: "Bad payload",
    mode: "SMART",
    modelUsed: "user",
    hasImage: false,
    createdAt: now,
    updatedAt: now,
  }));

  // Cross-user denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").delete());
});

test("Owner can manage memories, agentTasks, videoProjects, and lifeItems safely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      title: "Preferred language",
      content: "User likes Bangla and English responses.",
      category: "PREFERENCE",
      importance: 4,
      privateEntry: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_future").set({
      userId: ALICE_UID,
      title: "Bad ts",
      content: "Tampered timestamp",
      category: "FACT",
      importance: 2,
      privateEntry: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentTasks").doc("task_1").set({
      userId: ALICE_UID,
      goal: "Create AI YouTube video",
      status: "AWAITING_APPROVAL",
      summary: "5-step plan",
      steps: [{ stepTitle: "Research", tool: "web_search", status: "DISCONNECTED_TOOL", requiresApproval: true, detail: "Needs search API" }],
      logs: ["Plan generated"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("videoProjects").doc("vid_1").set({
      userId: ALICE_UID,
      title: "AI Future Short",
      mode: "YOUTUBE_SHORTS",
      prompt: "Explain neural assistants in 30s",
      script: "Scene 1 narration...",
      aspectRatio: "9:16",
      durationSec: 30,
      visualStyle: "Cinematic Sci-Fi",
      language: "English",
      voiceover: "Nova Warm",
      subtitlesEnabled: true,
      status: "SCRIPT_READY",
      scenes: [{ sceneNumber: 1, visualPrompt: "Glowing orb", narration: "Meet ASTRA", cameraMove: "Slow zoom", durationSec: 6 }],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lifeItems").doc("life_1").set({
      userId: ALICE_UID,
      itemType: "EXPENSE",
      title: "Cloud VPS",
      details: "Monthly reserve",
      category: "Expenses",
      completed: false,
      amount: 12.5,
      dueLabel: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("videoProjects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lifeItems").doc("life_1").delete());
});

test("Owner can manage Cloudinary mediaAssets metadata; invalid URLs and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mediaAssets").doc("asset_1").set({
      userId: ALICE_UID,
      title: "ASTRA Avatar",
      publicId: "astra/alice/avatar_01",
      secureUrl: "https://res.cloudinary.com/demo/image/upload/v1/astra/avatar_01.jpg",
      thumbnailUrl: "https://res.cloudinary.com/demo/image/upload/c_fill,w_400,f_auto,q_auto/astra/avatar_01.jpg",
      resourceType: "IMAGE",
      purpose: "AVATAR",
      format: "jpg",
      bytes: 124500,
      width: 1024,
      height: 1024,
      durationSec: 0,
      uploadMode: "UNSIGNED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject non-HTTPS URL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mediaAssets").doc("asset_bad").set({
      userId: ALICE_UID,
      title: "Insecure URL",
      publicId: "astra/bad",
      secureUrl: "http://example.com/file.jpg",
      thumbnailUrl: "",
      resourceType: "IMAGE",
      purpose: "GALLERY",
      format: "jpg",
      bytes: 100,
      width: 10,
      height: 10,
      durationSec: 0,
      uploadMode: "UNSIGNED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allow renaming title/purpose
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mediaAssets").doc("asset_1").update({
      title: "My Custom Avatar",
      purpose: "PROFILE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mediaAssets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mediaAssets").doc("asset_1").delete());
});
