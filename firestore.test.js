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

test("Unauthenticated user cannot read or write any FLOWX collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workflows").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("integrations").doc("youtube").set({
      userId: ALICE_UID,
      platform: "YOUTUBE",
      status: "DEMO_CONNECTED",
      accountName: "FlowX Demo",
      followersCount: 1000,
      viewsCount: 5000,
      demoData: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin-aligned Integration create and update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("integrations").doc("youtube").set({
      userId: ALICE_UID,
      platform: "YOUTUBE",
      status: "DEMO_CONNECTED",
      accountName: "FlowX Studio Channel",
      accountHandle: "@flowxstudio",
      channelOrPageId: "UC_DEMO_123",
      followersCount: 14200,
      viewsCount: 128400,
      demoData: true,
      permissionsNote: "Demo mode active. Connect Google OAuth 2.0 for live uploads.",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("integrations").doc("youtube").update({
      status: "DISCONNECTED",
      accountName: "Not Connected",
      demoData: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable field change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("integrations").doc("youtube").update({
      platform: "TIKTOK",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid ScheduledPost create, reschedule update, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      title: "Product Launch Reel",
      caption: "Create once, automate everywhere with FLOWX.",
      hashtags: ["#automation", "#saas"],
      platforms: ["YOUTUBE", "INSTAGRAM"],
      youtubeTitle: "Product Launch Short",
      youtubePrivacy: "PUBLIC",
      mediaType: "VIDEO",
      status: "SCHEDULED",
      scheduledEpochMs: Date.now() + 86400000,
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      demoData: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Drag-and-drop reschedule update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      scheduledEpochMs: Date.now() + 172800000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject unsupported social media platform
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_bad").set({
      userId: ALICE_UID,
      title: "Unsupported Platform",
      caption: "Should fail",
      hashtags: [],
      platforms: ["TWITTER"],
      mediaType: "TEXT",
      status: "DRAFT",
      scheduledEpochMs: Date.now(),
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      demoData: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject @DocumentId `id` field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_id_err").set({
      id: "post_id_err",
      userId: ALICE_UID,
      title: "Bad ID Field",
      caption: "Has id field",
      hashtags: [],
      platforms: ["FACEBOOK"],
      mediaType: "TEXT",
      status: "DRAFT",
      scheduledEpochMs: Date.now(),
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      demoData: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner: valid AutomationWorkflow, ExecutionRecord, and AppNotification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workflows").doc("wf_1").set({
      userId: ALICE_UID,
      name: "Morning Omnichannel Pipeline",
      description: "Triggers daily, generates AI captions, checks viral threshold, publishes.",
      status: "ACTIVE",
      nodes: [
        { nodeId: "n1", type: "SCHEDULE_TRIGGER", title: "Schedule Trigger", subtitle: "Every morning", x: 0.5, y: 0.1, enabled: true, status: "SUCCESS" },
        { nodeId: "n2", type: "IF_ELSE", title: "Check Engagement", subtitle: "Score > 80%", x: 0.5, y: 0.35, enabled: true, status: "IDLE" },
      ],
      edges: [
        { fromId: "n1", toId: "n2", label: "" },
      ],
      lastRunStatus: "SUCCESS",
      runCount: 4,
      retryEnabled: true,
      maxRetries: 3,
      demoData: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("executions").doc("exec_1").set({
      userId: ALICE_UID,
      workflowId: "wf_1",
      workflowName: "Morning Omnichannel Pipeline",
      status: "SUCCESS",
      summary: "Published scheduled draft in Demo Mode.",
      durationMs: 1240,
      retryAttempt: 0,
      demoData: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Workflow Completed",
      message: "Morning Omnichannel Pipeline finished with 0 errors.",
      category: "PUBLISH_SUCCESS",
      readFlag: false,
      demoData: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      readFlag: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).collection("posts").doc("alice_post").set({
      userId: ALICE_UID,
      title: "Alice Private Draft",
      caption: "Top secret launch",
      hashtags: [],
      platforms: ["YOUTUBE"],
      mediaType: "VIDEO",
      status: "DRAFT",
      scheduledEpochMs: Date.now(),
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      demoData: false,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("alice_post").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("alice_post").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
