const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_veeresh";
const ADMIN_EMAIL = "kmveeresh349@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validEbookPayload(createdBy = ADMIN_UID, price = 249) {
  const now = new Date(Date.now() - 2000);
  return {
    titleEn: "Digital Marketing Mastery",
    titleKn: "ಡಿಜಿಟಲ್ ಮಾರ್ಕೆಟಿಂಗ್",
    author: "Arjun Rao",
    category: "DIGITAL_MARKETING",
    descriptionEn: "Complete digital marketing guide.",
    descriptionKn: "ಸಂಪೂರ್ಣ ಡಿಜಿಟಲ್ ಮಾರ್ಕೆಟಿಂಗ್ ಕೈಪಿಡಿ.",
    priceInr: price,
    originalPriceInr: 599,
    languageTag: "EN_KN",
    pageCount: 148,
    fileSizeLabel: "4.8 MB",
    coverImageKey: "res:cover_marketing",
    previewTextEn: "Chapter 1 preview",
    previewTextKn: "ಅಧ್ಯಾಯ 1 ಮಾದರಿ",
    rating: 4.9,
    featured: true,
    published: true,
    createdBy,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("ebooks").where("published", "==", true).get());
  await assertFails(unauth.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("ebook_assets").doc("book_1").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "en",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin email spoofing with email_verified=false is rejected", async () => {
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofedAdmin.collection("ebooks").doc("dm_test").set(validEbookPayload("spoof_uid"))
  );
});

test("Verified Admin can publish eBooks & protected assets; regular user cannot modify catalog or read unpurchased assets", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("ebooks").doc("dm_test").set(validEbookPayload(ADMIN_UID, 249))
  );
  await assertSucceeds(
    adminDb.collection("ebook_assets").doc("dm_test").set({
      pdfSourceType: "BUNDLED_PRO_PDF",
      pdfUrl: "bundled://dm_test.pdf",
      sampleSummary: "Summary",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can query published eBooks, cannot run unfiltered query, cannot write eBooks, cannot read unpurchased PDF asset
  await assertSucceeds(aliceDb.collection("ebooks").where("published", "==", true).get());
  await assertFails(aliceDb.collection("ebooks").get());
  await assertFails(aliceDb.collection("ebooks").doc("alice_book").set(validEbookPayload(ALICE_UID)));
  await assertFails(aliceDb.collection("ebook_assets").doc("dm_test").get());
});

test("Zero-Trust UPI Order flow: price spoofing & client self-verification blocked; Admin verification unlocks PDF asset", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("ebooks").doc("dm_test").set(validEbookPayload(ADMIN_UID, 249))
  );
  await assertSucceeds(
    adminDb.collection("ebook_assets").doc("dm_test").set({
      pdfSourceType: "BUNDLED_PRO_PDF",
      pdfUrl: "bundled://dm_test.pdf",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const now = new Date(Date.now() - 1000);

  // Reject spoofed amount (1 INR instead of 249 INR)
  await assertFails(
    aliceDb.collection("orders").doc("ord_spoof").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      ebookId: "dm_test",
      ebookTitle: "Digital Marketing Mastery",
      amountInr: 1,
      upiTransactionRef: "",
      paymentMethod: "UPI",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject client attempting to create VERIFIED order directly
  await assertFails(
    aliceDb.collection("orders").doc("ord_cheat").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      ebookId: "dm_test",
      ebookTitle: "Digital Marketing Mastery",
      amountInr: 249,
      upiTransactionRef: "432198765432",
      paymentMethod: "UPI",
      status: "VERIFIED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject client attempting to grant herself library entry directly
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("dm_test").set({
      userId: ALICE_UID,
      ebookId: "dm_test",
      orderId: "ord_1",
      ebookTitle: "Digital Marketing Mastery",
      author: "Arjun Rao",
      coverImageKey: "res:cover_marketing",
      category: "DIGITAL_MARKETING",
      languageTag: "EN_KN",
      lastOpenedPage: 0,
      grantedAt: now,
    })
  );

  // Valid pending order creation succeeds
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      ebookId: "dm_test",
      ebookTitle: "Digital Marketing Mastery",
      amountInr: 249,
      upiTransactionRef: "",
      paymentMethod: "UPI",
      status: "PENDING_VERIFICATION",
      verificationNote: "Awaiting UPI payment",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can submit UTR, cannot escalate status to VERIFIED
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      upiTransactionRef: "432198765432",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "VERIFIED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Cross-user isolation on orders
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("orders").get());

  // Admin verifies order and grants library entitlement
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "VERIFIED",
      verificationNote: "Verified",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("library").doc("dm_test").set({
      userId: ALICE_UID,
      ebookId: "dm_test",
      orderId: "ord_1",
      ebookTitle: "Digital Marketing Mastery",
      author: "Arjun Rao",
      coverImageKey: "res:cover_marketing",
      category: "DIGITAL_MARKETING",
      languageTag: "EN_KN",
      lastOpenedPage: 0,
      grantedAt: new Date(Date.now() - 300),
    })
  );

  // Now Alice can read her library, update reading progress, AND access the protected PDF asset!
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("library").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("dm_test").update({
      lastOpenedPage: 2,
    })
  );
  await assertSucceeds(aliceDb.collection("ebook_assets").doc("dm_test").get());
  // Bob still cannot read Alice's library or unpurchased asset
  await assertFails(bobDb.collection("ebook_assets").doc("dm_test").get());
});

test("User profiles & Support tickets enforce strict ownership and future timestamp rejection", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "kn",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_bad").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "Future timestamp",
      message: "Should fail",
      status: "OPEN",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid ticket & Admin reply
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "Payment help",
      message: "Please verify UTR 432198765432",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Self resolved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Verified and unlocked in your library!",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
