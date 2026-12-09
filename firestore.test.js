const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_001";
const ADMIN_EMAIL = "sptifi944@gmail.com";
const DELEGATED_ADMIN_UID = "admin_delegated_002";
const USER_ALICE_UID = "user_alice_123";
const USER_BOB_UID = "user_bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validCatalogPayload(ownerUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    title: "Despertar Cósmico",
    synopsis: "Sinopsis de prueba para película sci-fi.",
    mediaType: "movie",
    year: 2026,
    duration: "2h 14m",
    ageRating: "+13",
    rating: 8.9,
    genres: ["Ciencia Ficción", "Acción"],
    section: "trending",
    featured: true,
    topRank: 1,
    visibility: "published",
    posterUrl: "",
    backdropUrl: "",
    artworkKey: "cosmos",
    watchUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    watchMode: "stream",
    watchLabel: "Ver ahora",
    trailerUrl: "",
    seasonInfo: "",
    sourceHost: "Cloudflare R2",
    ownerId: ownerUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validSettingsPayload(adminUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    appTitle: "CINEPULSE",
    heroSubtitle: "Catálogo curado en alta definición",
    announcementBanner: "",
    accentTheme: "emerald",
    defaultWatchMode: "stream",
    showTopTen: true,
    showContinueWatching: true,
    showOriginals: true,
    maintenanceMode: false,
    maintenanceMessage: "En mantenimiento.",
    updatedBy: adminUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedUnverifiedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_uid_999", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function userDb(uid, email = `${uid}@example.com`) {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: true,
    })
    .firestore();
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

// --- 1. UNAUTHENTICATED DENIAL ---
test("Unauthenticated users are blocked from all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauth.collection("catalog").where("visibility", "==", "published").get()
  );
  await assertFails(unauth.collection("catalog").doc("m1").get());
  await assertFails(
    unauth.collection("catalog").doc("m1").set(validCatalogPayload("anon"))
  );
  await assertFails(unauth.collection("settings").doc("app_config").get());
  await assertFails(
    unauth.collection("users").doc(USER_ALICE_UID).collection("watchlist").get()
  );
  await assertFails(unauth.collection("admins").doc(ADMIN_UID).get());
});

// --- 2. EMAIL SPOOFING ATTACK ---
test("Spoofed admin email with email_verified=false is denied write & draft access", async () => {
  const spoof = spoofedUnverifiedAdminDb();
  await assertFails(
    spoof.collection("catalog").doc("m1").set(validCatalogPayload("spoof_uid_999"))
  );
  await assertFails(
    spoof
      .collection("settings")
      .doc("app_config")
      .set(validSettingsPayload("spoof_uid_999"))
  );
  await assertFails(spoof.collection("catalog").get());
});

// --- 3. VERIFIED ADMIN CRUD & ACTION-BASED UPDATES ---
test("Verified admin can create, quick-edit watch link, toggle visibility, and delete catalog items", async () => {
  const db = adminDb();
  await assertSucceeds(
    db.collection("catalog").doc("despertar_cosmico").set(validCatalogPayload(ADMIN_UID))
  );

  // Quick-edit watch link (matches CatalogRepository.quickUpdateWatchLink)
  await assertSucceeds(
    db.collection("catalog").doc("despertar_cosmico").update({
      watchUrl: "https://cdn.example.r2.dev/despertar.m3u8",
      watchMode: "webview",
      watchLabel: "Reproducir HD",
      sourceHost: "Cloudflare R2",
      updatedAt: pastDate(1000),
    })
  );

  // Toggle visibility to draft (matches CatalogRepository.toggleVisibility)
  await assertSucceeds(
    db.collection("catalog").doc("despertar_cosmico").update({
      visibility: "draft",
      featured: false,
      topRank: 0,
      section: "trending",
      updatedAt: pastDate(500),
    })
  );

  // Admin can list all items including drafts
  await assertSucceeds(db.collection("catalog").get());

  // Admin can delete
  await assertSucceeds(db.collection("catalog").doc("despertar_cosmico").delete());
});

// --- 4. SHADOW UPDATE / IMMUTABLE FIELDS / VALUE POISONING ---
test("Admin writes reject ghost keys, @DocumentId id field, immutable changes, and invalid URLs", async () => {
  const db = adminDb();

  // Reject embedded @DocumentId `id` field
  await assertFails(
    db
      .collection("catalog")
      .doc("item_with_id")
      .set(validCatalogPayload(ADMIN_UID, { id: "item_with_id" }))
  );

  // Reject ghost field
  await assertFails(
    db
      .collection("catalog")
      .doc("item_ghost")
      .set(validCatalogPayload(ADMIN_UID, { isVerified: true }))
  );

  // Reject javascript: XSS scheme in watchUrl
  await assertFails(
    db
      .collection("catalog")
      .doc("item_xss")
      .set(validCatalogPayload(ADMIN_UID, { watchUrl: "javascript:alert(1)" }))
  );

  // Reject tampered future timestamp
  await assertFails(
    db
      .collection("catalog")
      .doc("item_future")
      .set(
        validCatalogPayload(ADMIN_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Create valid doc then verify immutable createdAt & ownerId cannot change
  await assertSucceeds(
    db.collection("catalog").doc("valid_doc").set(validCatalogPayload(ADMIN_UID))
  );
  await assertFails(
    db.collection("catalog").doc("valid_doc").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    db.collection("catalog").doc("valid_doc").update({
      ownerId: USER_ALICE_UID,
      updatedAt: pastDate(100),
    })
  );
  // Value poisoning: rating out of bounds
  await assertFails(
    db.collection("catalog").doc("valid_doc").update({
      rating: 15.0,
      updatedAt: pastDate(100),
    })
  );
});

// --- 5. READ-ONLY REGULAR USERS ON CATALOG ---
test("Regular users can only read published catalog items via filtered query and cannot mutate anything", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("catalog")
      .doc("pub_1")
      .set(validCatalogPayload(ADMIN_UID, { visibility: "published" }));
    await db
      .collection("catalog")
      .doc("draft_1")
      .set(validCatalogPayload(ADMIN_UID, { visibility: "draft" }));
  });

  const alice = userDb(USER_ALICE_UID);

  // Filtered published query succeeds (matches CatalogRepository.observeCatalog(false))
  await assertSucceeds(
    alice.collection("catalog").where("visibility", "==", "published").get()
  );
  await assertSucceeds(alice.collection("catalog").doc("pub_1").get());

  // Unfiltered list or draft queries are strictly rejected
  await assertFails(alice.collection("catalog").get());
  await assertFails(
    alice.collection("catalog").where("visibility", "==", "draft").get()
  );
  await assertFails(alice.collection("catalog").doc("draft_1").get());

  // All write attempts denied
  await assertFails(
    alice.collection("catalog").doc("alice_movie").set(validCatalogPayload(USER_ALICE_UID))
  );
  await assertFails(
    alice.collection("catalog").doc("pub_1").update({
      watchUrl: "https://evil.example/stream.mp4",
      watchMode: "external",
      watchLabel: "Ver",
      sourceHost: "Evil",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(alice.collection("catalog").doc("pub_1").delete());
});

// --- 6. GLOBAL APP SETTINGS ---
test("Global settings/app_config is readable by signed-in users but writable only by admin", async () => {
  const admin = adminDb();
  const alice = userDb(USER_ALICE_UID);

  await assertFails(
    alice
      .collection("settings")
      .doc("app_config")
      .set(validSettingsPayload(USER_ALICE_UID))
  );

  await assertSucceeds(
    admin
      .collection("settings")
      .doc("app_config")
      .set(validSettingsPayload(ADMIN_UID))
  );

  await assertSucceeds(alice.collection("settings").doc("app_config").get());
  await assertFails(alice.collection("settings").get()); // list disabled
  await assertFails(
    alice.collection("settings").doc("app_config").update({
      accentTheme: "crimson",
      updatedBy: USER_ALICE_UID,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    admin.collection("settings").doc("app_config").update({
      appTitle: "STREAMPRO",
      accentTheme: "crimson",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  // Delete always denied
  await assertFails(admin.collection("settings").doc("app_config").delete());
});

// --- 7. PRIVATE PER-USER WATCHLIST ISOLATION & ORPHAN GUARD ---
test("Users manage only their own watchlist entries and cannot create orphaned references", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("catalog")
      .doc("pub_1")
      .set(validCatalogPayload(ADMIN_UID));
  });

  const alice = userDb(USER_ALICE_UID);
  const bob = userDb(USER_BOB_UID);
  const ts = pastDate(5000);

  // Empty list query succeeds
  await assertSucceeds(
    alice.collection("users").doc(USER_ALICE_UID).collection("watchlist").get()
  );

  // Orphaned catalog reference fails
  await assertFails(
    alice
      .collection("users")
      .doc(USER_ALICE_UID)
      .collection("watchlist")
      .doc("does_not_exist")
      .set({
        catalogItemId: "does_not_exist",
        bookmarked: true,
        progressPercent: 0,
        episodeLabel: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Valid bookmark create & progress update succeed
  await assertSucceeds(
    alice
      .collection("users")
      .doc(USER_ALICE_UID)
      .collection("watchlist")
      .doc("pub_1")
      .set({
        catalogItemId: "pub_1",
        bookmarked: true,
        progressPercent: 0,
        episodeLabel: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    alice
      .collection("users")
      .doc(USER_ALICE_UID)
      .collection("watchlist")
      .doc("pub_1")
      .update({
        progressPercent: 45,
        episodeLabel: "T1 · E2",
        updatedAt: pastDate(1000),
      })
  );

  // Cross-user read/write denied
  await assertFails(
    bob.collection("users").doc(USER_ALICE_UID).collection("watchlist").get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(USER_ALICE_UID)
      .collection("watchlist")
      .doc("pub_1")
      .get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(USER_ALICE_UID)
      .collection("watchlist")
      .doc("pub_1")
      .delete()
  );
});

// --- 8. ADMIN REGISTRY ANTI-SELF-ASSIGNMENT ---
test("Regular users cannot self-assign admin role; verified admin can delegate & revoke", async () => {
  const admin = adminDb();
  const alice = userDb(USER_ALICE_UID);

  // Self-escalation blocked
  await assertFails(
    alice.collection("admins").doc(USER_ALICE_UID).set({
      email: "alice@example.com",
      addedBy: USER_ALICE_UID,
      createdAt: pastDate(1000),
    })
  );
  await assertFails(alice.collection("admins").get());

  // Primary admin can add a delegated admin
  await assertSucceeds(
    admin.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      email: "co-admin@example.com",
      addedBy: ADMIN_UID,
      createdAt: pastDate(1000),
    })
  );

  // Delegated admin can create catalog items
  const coAdmin = userDb(DELEGATED_ADMIN_UID, "co-admin@example.com");
  await assertSucceeds(
    coAdmin
      .collection("catalog")
      .doc("coadmin_item")
      .set(validCatalogPayload(DELEGATED_ADMIN_UID))
  );

  // Primary admin revokes delegated admin -> access immediately lost
  await assertSucceeds(admin.collection("admins").doc(DELEGATED_ADMIN_UID).delete());
  await assertFails(
    coAdmin.collection("catalog").doc("coadmin_item").delete()
  );
});
