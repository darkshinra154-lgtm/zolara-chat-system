const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";
const CHARLIE = "charlie_789";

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

const past = () => new Date(Date.now() - 5000);
const future = () => new Date(Date.now() + 60000);

test("Unauthenticated users are denied everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("public_profiles").get());
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("posts").where("privacyLevel", "in", ["public", "friends"]).get());
  await assertFails(unauth.collection("conversations").where("memberUids", "array-contains", ALICE).get());
});

test("Public profiles: signed-in read, owner-only write, no ghost fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("public_profiles").doc(ALICE).set({
      userId: ALICE,
      fullName: "Alice Nguyen",
      searchName: "alice nguyen",
      bio: "Hello Zolara",
      gender: "FEMALE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read Alice's public profile and list with aligned non-empty userId filter
  await assertSucceeds(bob.collection("public_profiles").doc(ALICE).get());
  const profilesSnap = await assertSucceeds(
    bob.collection("public_profiles").where("userId", ">", "").get()
  );
  assert.equal(profilesSnap.size, 1);
  // Unfiltered list is rejected because rules are not filters
  await assertFails(bob.collection("public_profiles").get());
  // Bob cannot overwrite Alice's profile
  await assertFails(
    bob.collection("public_profiles").doc(ALICE).update({
      fullName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Ghost field rejected
  await assertFails(
    alice.collection("public_profiles").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Future timestamp rejected
  await assertFails(
    alice.collection("public_profiles").doc(ALICE).update({
      bio: "Future",
      updatedAt: future(),
    })
  );
});

test("Private users/{uid} and ai_messages isolate PII and AI history", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("users").doc(ALICE).set({
      userId: ALICE,
      email: "alice@example.com",
      blockStrangers: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE).get());
  await assertSucceeds(alice.collection("users").doc(ALICE).get());

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("ai_messages").doc("msg1").set({
      role: "user",
      text: "Hello Zolara AI",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("ai_messages").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE).collection("ai_messages").get()
  );
});

test("Friendships: pending creation, receiver accept, outsider denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("friendships").doc("alice_bob").set({
      senderId: ALICE,
      receiverId: BOB,
      participantUids: [ALICE, BOB],
      status: "PENDING",
      introduce: "Hi Bob!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query aligned with rules
  await assertSucceeds(
    bob.collection("friendships").where("participantUids", "array-contains", BOB).get()
  );
  // Unfiltered list rejected
  await assertFails(charlie.collection("friendships").get());
  // Sender cannot self-accept
  await assertFails(
    alice.collection("friendships").doc("alice_bob").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Receiver can accept
  await assertSucceeds(
    bob.collection("friendships").doc("alice_bob").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Outsider cannot read
  await assertFails(charlie.collection("friendships").doc("alice_bob").get());
});

test("Conversations & messages enforce membership and flat list queries", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("conversations").doc("dm_alice_bob").set({
      type: "USER",
      creatorId: ALICE,
      memberUids: [ALICE, BOB],
      adminUids: [ALICE, BOB],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bob.collection("conversations").where("memberUids", "array-contains", BOB).get()
  );
  await assertFails(charlie.collection("conversations").doc("dm_alice_bob").get());

  await assertSucceeds(
    alice.collection("conversations").doc("dm_alice_bob").collection("messages").doc("m1").set({
      senderId: ALICE,
      memberUids: [ALICE, BOB],
      text: "Hey Bob!",
      mediaType: "NONE",
      recalled: false,
      forwarded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member query succeeds; outsider fails
  await assertSucceeds(
    bob.collection("conversations").doc("dm_alice_bob").collection("messages")
      .where("memberUids", "array-contains", BOB).get()
  );
  await assertFails(
    charlie.collection("conversations").doc("dm_alice_bob").collection("messages").doc("m1").get()
  );
  await assertFails(
    charlie.collection("conversations").doc("dm_alice_bob").collection("messages").get()
  );
  const charlieSnap = await assertSucceeds(
    charlie.collection("conversations").doc("dm_alice_bob").collection("messages")
      .where("memberUids", "array-contains", CHARLIE).get()
  );
  assert.equal(charlieSnap.empty, true);

  // Bob can react to Alice's message
  await assertSucceeds(
    bob.collection("conversations").doc("dm_alice_bob").collection("messages").doc("m1").update({
      reactions: { [BOB]: "LOVE" },
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob cannot recall Alice's message
  await assertFails(
    bob.collection("conversations").doc("dm_alice_bob").collection("messages").doc("m1").update({
      recalled: true,
      text: "Message recalled",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Alice can recall her own message
  await assertSucceeds(
    alice.collection("conversations").doc("dm_alice_bob").collection("messages").doc("m1").update({
      recalled: true,
      text: "Message recalled",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Posts and comments enforce privacy and owner-only edits", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("posts").doc("p1").set({
      authorId: ALICE,
      authorName: "Alice",
      content: "Hello world!",
      privacyLevel: "public",
      likeCount: 0,
      likedByUids: [],
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("posts").doc("p_priv").set({
      authorId: ALICE,
      authorName: "Alice",
      content: "Secret note",
      privacyLevel: "private",
      likeCount: 0,
      likedByUids: [],
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public feed query succeeds
  await assertSucceeds(
    bob.collection("posts").where("privacyLevel", "in", ["public", "friends"]).get()
  );
  // Bob cannot read private post
  await assertFails(bob.collection("posts").doc("p_priv").get());
  // Alice can query her own posts
  await assertSucceeds(
    alice.collection("posts").where("authorId", "==", ALICE).get()
  );

  // Bob can like public post and add comment
  await assertSucceeds(
    bob.collection("posts").doc("p1").update({
      likeCount: 1,
      likedByUids: [BOB],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bob.collection("posts").doc("p1").collection("comments").doc("c1").set({
      postId: "p1",
      postPrivacyLevel: "public",
      postAuthorId: ALICE,
      authorId: BOB,
      authorName: "Bob",
      content: "Nice post!",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("posts").doc("p1").collection("comments")
      .where("postPrivacyLevel", "in", ["public", "friends"]).get()
  );
  // Bob cannot edit Alice's post content
  await assertFails(
    bob.collection("posts").doc("p1").update({
      content: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Calls signaling, typing, read receipts, and QR group join enforce strict security", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE).firestore();
  const ts = past();

  await assertSucceeds(
    alice.collection("conversations").doc("grp_open").set({
      type: "GROUP",
      name: "Open Group",
      description: "Welcome!",
      creatorId: ALICE,
      memberUids: [ALICE],
      adminUids: [ALICE],
      qrJoinEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlie.collection("conversations").doc("grp_open").update({
      memberUids: [ALICE, CHARLIE],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    charlie.collection("conversations").doc("grp_open").update({
      typingUids: [CHARLIE],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    alice.collection("conversations").doc("grp_closed").set({
      type: "GROUP",
      name: "Closed Group",
      creatorId: ALICE,
      memberUids: [ALICE, BOB],
      adminUids: [ALICE],
      qrJoinEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    charlie.collection("conversations").doc("grp_closed").update({
      memberUids: [ALICE, BOB, CHARLIE],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    alice.collection("calls").doc("call1").set({
      callerId: ALICE,
      receiverId: BOB,
      participantUids: [ALICE, BOB],
      callType: "VIDEO",
      status: "RINGING",
      durationSec: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(charlie.collection("calls").doc("call1").get());
  await assertSucceeds(
    bob.collection("calls").doc("call1").update({
      status: "CONNECTED",
      startedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    alice.collection("calls").where("participantUids", "array-contains", ALICE).get()
  );
});

