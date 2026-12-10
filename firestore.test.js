const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const CHARLIE_UID = "charlie_uid_03";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function artistPayload(uid, handle = "aria_lin", displayName = "Aria Lin") {
  const ts = pastDate(5000);
  return {
    userId: uid,
    handle,
    displayName,
    university: "School of Visual Arts",
    discipline: "Sketch & Fine Art",
    bio: "Charcoal portraits and architectural ink studies.",
    avatarKey: "charcoal",
    openForCommissions: true,
    startingPriceUsd: 45,
    commissionSummary: "Custom charcoal portrait or campus sketch within 5 days.",
    visibility: "campus",
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function postPayload(authorId, mediaType = "ARTWORK") {
  const ts = pastDate(4000);
  return {
    authorId,
    authorName: "Aria Lin",
    authorHandle: "aria_lin",
    authorDiscipline: "Sketch & Fine Art",
    authorAvatarKey: "charcoal",
    mediaType,
    title: mediaType === "MUSIC" ? "Campus Nocturne" : "North Quad Study",
    caption: "Evening light study from the main courtyard.",
    discipline: mediaType === "MUSIC" ? "Music & Audio" : "Sketch & Fine Art",
    artworkKey: mediaType === "MUSIC" ? "vinyl" : "charcoal",
    audioTrackKey: mediaType === "MUSIC" ? "campus_nocturne" : "",
    audioDurationSec: mediaType === "MUSIC" ? 18 : 0,
    commissionOpen: true,
    commissionPriceUsd: 45,
    visibility: "campus",
    likesCount: 0,
    commentsCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("artists").where("visibility", "==", "campus").get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "campus").get());
  await assertFails(unauth.collection("artists").doc(ALICE_UID).set(artistPayload(ALICE_UID)));
  await assertFails(unauth.collection("commissions").where("participantIds", "array-contains", ALICE_UID).get());
});

test("Artist profile creation, PII isolation, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid artist profile succeeds
  await assertSucceeds(aliceDb.collection("artists").doc(ALICE_UID).set(artistPayload(ALICE_UID)));

  // Private PII account isolated to owner
  const ts = pastDate(2000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "aria@campus.edu",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );

  // Reject ghost field / non-zero starting counters / unfiltered list
  await assertFails(
    bobDb.collection("artists").doc(BOB_UID).set({
      ...artistPayload(BOB_UID, "bob_sound", "Bob Sound"),
      isVerified: true,
    })
  );
  await assertFails(
    bobDb.collection("artists").doc(BOB_UID).set({
      ...artistPayload(BOB_UID, "bob_sound", "Bob Sound"),
      followersCount: 999,
    })
  );
  await assertFails(aliceDb.collection("artists").get());
  await assertSucceeds(aliceDb.collection("artists").where("visibility", "==", "campus").get());
});

test("Follow graph enforces atomic batch sync and prevents arbitrary follower tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("artists").doc(ALICE_UID).set(artistPayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("artists").doc(BOB_UID).set(artistPayload(BOB_UID, "bob_sound", "Bob Sound")));

  // Bob follows Alice via batch
  const batch = bobDb.batch();
  batch.set(bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID), {
    artistId: ALICE_UID,
    createdAt: pastDate(1000),
  });
  batch.update(bobDb.collection("artists").doc(ALICE_UID), {
    followersCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Bob cannot inflate Alice's followersCount without following or by +10
  await assertFails(
    bobDb.collection("artists").doc(ALICE_UID).update({
      followersCount: 10,
      updatedAt: pastDate(500),
    })
  );
  // Bob cannot edit Alice's bio
  await assertFails(
    bobDb.collection("artists").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: pastDate(500),
    })
  );
});

test("Posts, atomic likes, comments, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("posts").doc("post_1").set(postPayload(ALICE_UID, "MUSIC")));

  // Reject unfiltered posts query; aligned query succeeds
  await assertFails(bobDb.collection("posts").get());
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "campus").get());

  // Bob likes post_1 atomically
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("likedPosts").doc("post_1"), {
    userId: BOB_UID,
    postId: "post_1",
    createdAt: pastDate(1000),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Bob comments atomically
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1"), {
    authorId: BOB_UID,
    authorName: "Bob Sound",
    authorHandle: "bob_sound",
    postId: "post_1",
    text: "Incredible chord voicings!",
    createdAt: pastDate(800),
  });
  commentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentsCount: 1,
    updatedAt: pastDate(800),
  });
  await assertSucceeds(commentBatch.commit());

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      ...postPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Direct messaging and commission lifecycle with terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const ts = pastDate(3000);
  const convId = "conv_alice_bob";

  // Bob creates conversation with Alice
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Aria Lin", [BOB_UID]: "Bob Sound" },
      participantHandles: { [ALICE_UID]: "aria_lin", [BOB_UID]: "bob_sound" },
      lastMessage: "Commission request sent",
      lastSenderId: BOB_UID,
      hasActiveCommission: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read or list Alice-Bob conversation
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").get());

  // Bob sends message
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      senderName: "Bob Sound",
      text: "Hi Aria, would love a charcoal cover sketch for my EP!",
      messageType: "COMMISSION_REQUEST",
      commissionId: "comm_1",
      createdAt: pastDate(2000),
    })
  );

  // Charlie cannot read messages in Alice-Bob thread (direct doc or unfiltered query)
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").get()
  );
  // Bob can query messages with aligned participantIds filter
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantIds", "array-contains", BOB_UID).get()
  );

  // Bob creates commission for Alice
  await assertSucceeds(
    bobDb.collection("commissions").doc("comm_1").set({
      clientId: BOB_UID,
      clientName: "Bob Sound",
      artistId: ALICE_UID,
      artistName: "Aria Lin",
      participantIds: [BOB_UID, ALICE_UID],
      title: "EP Cover Charcoal Illustration",
      brief: "Moody architectural campus night sketch in charcoal, 1:1 ratio.",
      discipline: "Sketch & Fine Art",
      budgetUsd: 65,
      deadlineLabel: "7 days",
      status: "REQUESTED",
      conversationId: convId,
      createdAt: pastDate(1800),
      updatedAt: pastDate(1800),
    })
  );

  // Bob (client) cannot self-accept commission; Alice (artist) can
  await assertFails(
    bobDb.collection("commissions").doc("comm_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("commissions").doc("comm_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("commissions").doc("comm_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("commissions").doc("comm_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: once COMPLETED, cannot revert or modify
  await assertFails(
    aliceDb.collection("commissions").doc("comm_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(100),
    })
  );
});
