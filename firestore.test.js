const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_apostolic_123";
const BOB_UID = "bob_apostolic_456";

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

test("Unauthenticated user cannot read or write any APP'stolic collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      testimonyScore: 70,
      crpBalance: 100,
      uusdBalance: 200,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserAccount create, partial update, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "João Gabriel",
      churchName: "Comunidade Atos 2",
      rnsIdentityHash: "<e4a91f0b7c2d8831a05f4c92b1e73d08>",
      testimonyScore: 68,
      zkpCommitmentHash: "zkp:0x8a1cf492",
      crpBalance: 142.5,
      uusdBalance: 250.0,
      brzBalance: 0.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      testimonyScore: 84,
      zkpCommitmentHash: "zkp:0x992ab301",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject score > 100 or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      testimonyScore: 150,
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

test("Authenticated owner: subcollections posts, entities, barter_items, dreams, caravans, rns_messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Post
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "João Gabriel",
      authorBadge: "Perfil Comum",
      category: "Testemunho",
      content: "Deus abriu portas no Barter!",
      verse: "Atos 2:44",
      amens: 1,
      praying: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      amens: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_2").set({
      id: "post_2",
      userId: ALICE_UID,
      authorName: "João",
      category: "Palavra",
      content: "Teste",
      amens: 0,
      praying: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Entity (Perfil / Página / Grupo)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entities").doc("ent_1").set({
      userId: ALICE_UID,
      entityType: "GRUPO",
      name: "Caravana Emaús",
      category: "Logística RNS",
      description: "Transporte solidário ao culto",
      memberCount: 12,
      joined: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Barter Listing & Terminal state locking
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("barter_items").doc("barter_1").set({
      userId: ALICE_UID,
      sellerName: "João Gabriel",
      sellerRnsHash: "<e4a91f0b>",
      title: "Mel Silvestre 2kg",
      seeking: "Café ou 30 CRP",
      category: "Bens",
      valueUusd: 25.0,
      escrowAsset: "UUSD / CRP",
      pureBarter: true,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("barter_items").doc("barter_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Terminal lock: cannot mutate once COMPLETED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("barter_items").doc("barter_1").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 4. Dream
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dreams").doc("dream_1").set({
      userId: ALICE_UID,
      authorName: "João Gabriel",
      title: "RNode Solar para Praça",
      description: "Levar rede mesh ao bairro",
      goalUusd: 150.0,
      raisedUusd: 25.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Caravan
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("caravans").doc("caravan_1").set({
      userId: ALICE_UID,
      name: "Caravana Sul",
      antennaLabel: "RNode-01 Sul",
      worshipPoint: "Igreja Atos 2 Central",
      logisticsSummary: "4 vagas + cestas Barter",
      seatsAvailable: 4,
      joined: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. RNS Message (create succeeds, update denied)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rns_messages").doc("msg_1").set({
      userId: ALICE_UID,
      peerId: "marcos",
      senderRole: "ME",
      content: "Graça e paz via RNode!",
      deliveryMode: "Link Direto",
      packetMeta: "Curve25519 • 1 hop • ACK",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rns_messages").doc("msg_1").update({
      content: "Tampered",
    })
  );

  // List queries succeed on own subcollections (even empty or populated)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("rns_messages").get());
});

test("Cross-user isolation: Bob cannot read or write Alice's private data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("posts").doc("p1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      category: "Testemunho",
      content: "Privado",
      amens: 1,
      praying: 0,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("p1").get());
});
