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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated users are denied on all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("creator_locations").where("sharingLocation", "==", true).get());
});

test("User profile PII isolation and partial update enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creates",
      displayName: "Alice",
      email: "alice@example.com",
      bio: "Creator",
      avatarKey: "avatar_coral",
      interests: ["Photography", "Music"],
      postsCount: 0,
      totalLikesReceived: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creates",
      displayName: "Alice",
      bio: "Creator",
      avatarKey: "avatar_coral",
      interests: ["Photography", "Music"],
      postsCount: 0,
      followersCount: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's private user doc (PII)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Bob CAN read Alice's public profile (no PII)
  await assertSucceeds(bobDb.collection("public_profiles").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("public_profiles").where("visibility", "==", "public").get());

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial update succeeds including custom avatarBase64
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio",
      avatarBase64: "dGVzdF9hdmF0YXJfYmFzZTY0",
      interests: ["Photography", "Travel"],
      updatedAt: pastDate(1000),
    })
  );

  // Oversized avatarBase64 (>120000 chars) is rejected
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      avatarBase64: "x".repeat(120001),
      updatedAt: pastDate(500),
    })
  );
});

test("Post creation, atomic like/unlike, and comment increments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Reject post payload containing @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorId: ALICE_UID,
      authorHandle: "alice_creates",
      authorDisplayName: "Alice",
      caption: "Invalid id field",
      category: "Photography",
      tags: ["Neon"],
      mediaType: "REEL",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid Kotlin-mirrored post create
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorHandle: "alice_creates",
      authorDisplayName: "Alice",
      authorAvatarKey: "avatar_coral",
      caption: "Midnight neon alley",
      category: "Photography",
      tags: ["Neon", "Street"],
      mediaType: "REEL",
      mediaKey: "preset:neon_city",
      localVideoUri: "file:///data/user/0/com.aistudio.pulsereel.mxtqvk/cache/edited_reel.mp4",
      videoDurationMs: 12000,
      audioTrack: "Tokyo Rain",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query aligned with rules succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("posts").get());

  // Standalone likesCount inflation without atomic like doc MUST fail
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 99,
      updatedAt: pastDate(1000),
    })
  );

  // Atomic batch like by Bob succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    postId: "post_1",
    createdAt: pastDate(1000),
  });
  likeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1"), {
    userId: BOB_UID,
    postId: "post_1",
    category: "Photography",
    tags: ["Neon", "Street"],
    createdAt: pastDate(1000),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Atomic batch unlike by Bob succeeds
  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID));
  unlikeBatch.delete(bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1"));
  unlikeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 0,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Atomic comment creation by Bob succeeds
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1"), {
    postId: "post_1",
    postVisibility: "public",
    authorId: BOB_UID,
    authorHandle: "bob_456",
    text: "Love the reflections!",
    createdAt: pastDate(400),
  });
  commentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentsCount: 1,
    updatedAt: pastDate(400),
  });
  await assertSucceeds(commentBatch.commit());

  // Aligned comment query succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("postVisibility", "==", "public").get()
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  // Alice can delete her own post
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").delete());
});

test("Atomic follow / unfollow updates public_profiles followersCount", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creates",
      displayName: "Alice",
      interests: ["Photography"],
      postsCount: 0,
      followersCount: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const followBatch = bobDb.batch();
  followBatch.set(bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID), {
    userId: BOB_UID,
    targetUserId: ALICE_UID,
    targetHandle: "alice_creates",
    createdAt: pastDate(1000),
  });
  followBatch.set(bobDb.collection("public_profiles").doc(ALICE_UID).collection("followers").doc(BOB_UID), {
    userId: ALICE_UID,
    followerUserId: BOB_UID,
    followerHandle: "bob_456",
    createdAt: pastDate(1000),
  });
  followBatch.update(bobDb.collection("public_profiles").doc(ALICE_UID), {
    followersCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(followBatch.commit());

  // Both Alice and Bob can list Alice's followers
  await assertSucceeds(aliceDb.collection("public_profiles").doc(ALICE_UID).collection("followers").get());

  // Bob cannot spoof a follower record on Alice's behalf for a third user
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).collection("followers").doc("charlie_999").set({
      userId: ALICE_UID,
      followerUserId: "charlie_999",
      followerHandle: "charlie",
      createdAt: pastDate(500),
    })
  );

  // Atomic unfollow removes both following and follower docs and decrements followersCount
  const unfollowBatch = bobDb.batch();
  unfollowBatch.delete(bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID));
  unfollowBatch.delete(bobDb.collection("public_profiles").doc(ALICE_UID).collection("followers").doc(BOB_UID));
  unfollowBatch.update(bobDb.collection("public_profiles").doc(ALICE_UID), {
    followersCount: 0,
    updatedAt: pastDate(400),
  });
  await assertSucceeds(unfollowBatch.commit());

  // Reading a non-existent public_profiles doc succeeds cleanly (needed for toggleFollow existence probe)
  await assertSucceeds(aliceDb.collection("public_profiles").doc("missing_user_777").get());

  // Alice follows back Bob even when Bob has no public_profiles doc yet
  const followBackMissingProfileBatch = aliceDb.batch();
  followBackMissingProfileBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID), {
    userId: ALICE_UID,
    targetUserId: BOB_UID,
    targetHandle: "bob_456",
    createdAt: pastDate(300),
  });
  followBackMissingProfileBatch.set(aliceDb.collection("public_profiles").doc(BOB_UID).collection("followers").doc(ALICE_UID), {
    userId: BOB_UID,
    followerUserId: ALICE_UID,
    followerHandle: "alice_creates",
    createdAt: pastDate(300),
  });
  await assertSucceeds(followBackMissingProfileBatch.commit());

  // Legacy public_profiles doc lacking followersCount can still be initialized to 1 on follow
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      handle: "bob_456",
      displayName: "Bob",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(BOB_UID).update({
      followersCount: 1,
      updatedAt: pastDate(200),
    })
  );
});

test("Creator location sharing opt-in, privacy filtering, and ownership enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);

  // Invalid coordinates must be rejected
  await assertFails(
    aliceDb.collection("creator_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creates",
      displayName: "Alice",
      interests: ["Photography"],
      latitude: 120.0,
      longitude: -122.4194,
      sharingLocation: true,
      updatedAt: ts,
    })
  );

  // Alice opts in to share location
  await assertSucceeds(
    aliceDb.collection("creator_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "alice_creates",
      displayName: "Alice",
      avatarKey: "avatar_coral",
      interests: ["Photography", "Travel"],
      latitude: 37.7749,
      longitude: -122.4194,
      cityLabel: "San Francisco",
      statusMessage: "Golden hour photo walk",
      approximateOnly: false,
      sharingLocation: true,
      updatedAt: ts,
    })
  );

  // Bob cannot impersonate or overwrite Alice's location
  await assertFails(
    bobDb.collection("creator_locations").doc(ALICE_UID).update({
      statusMessage: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Aligned query succeeds; unfiltered list fails
  await assertSucceeds(bobDb.collection("creator_locations").where("sharingLocation", "==", true).get());
  await assertFails(bobDb.collection("creator_locations").get());

  // Bob cannot delete Alice's location
  await assertFails(bobDb.collection("creator_locations").doc(ALICE_UID).delete());

  // Alice can turn off location sharing by deleting her pin
  await assertSucceeds(aliceDb.collection("creator_locations").doc(ALICE_UID).delete());
});
