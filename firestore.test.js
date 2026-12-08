const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_devotee_1";
const BOB_UID = "bob_devotee_2";
const ADMIN_UID = "admin_moksha_1";
const STAFF_UID = "staff_manager_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate() {
  return new Date(Date.now() + 60000);
}

function adminDb() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "mokshavriksha@gmail.com",
    email_verified: true,
  }).firestore();
}

function spoofedAdminDb() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: "mokshavriksha@gmail.com",
    email_verified: false,
  }).firestore();
}

function devoteeDb(uid = ALICE_UID) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@example.com`,
    email_verified: true,
  }).firestore();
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("matha_config").doc("main").get());
  await assertFails(unauth.collection("events").where("published", "==", true).get());
  await assertFails(unauth.collection("blessings").where("published", "==", true).get());
  await assertFails(unauth.collection("material_requirements").where("active", "==", true).get());
  await assertFails(unauth.collection("hostel_updates").where("published", "==", true).get());
  await assertFails(unauth.collection("gallery_media").where("published", "==", true).get());
  await assertFails(unauth.collection("public_contributors").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      language: "kn",
      contributorType: "none",
      publicRecognition: false,
      reminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 30,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: owner create/partial update succeeds, cross-user & extra fields fail", async () => {
  const alice = devoteeDb(ALICE_UID);
  const bob = devoteeDb(BOB_UID);
  const ts = pastDate(10000);

  // Valid create matching UserProfile.toCreateMap()
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "ಶಿವಕುಮಾರ್",
      language: "kn",
      contributorType: "none",
      publicRecognition: false,
      reminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      language: "en",
      contributorType: "none",
      publicRecognition: false,
      reminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 30,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  // Reject @DocumentId "id" key leaked into document map
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      language: "en",
      contributorType: "none",
      publicRecognition: false,
      reminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      language: "en",
      reminderEnabled: false,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ language: "en", updatedAt: pastDate(500) }));
});

test("Donations: honest status bounds, cross-user isolation, and admin verification enforcement", async () => {
  const alice = devoteeDb(ALICE_UID);
  const bob = devoteeDb(BOB_UID);
  const admin = adminDb();
  const ts = pastDate(10000);

  // Alice cannot create a pre-verified donation or forge verificationSource
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_fake").set({
      userId: ALICE_UID,
      amountInr: 1,
      category: "daily_seva",
      paymentMethod: "upi_qr",
      paymentStatus: "verified",
      verificationSource: "Self claimed",
      publicAcknowledgement: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid create matching DonationRecord.toCreateMap()
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      amountInr: 1,
      category: "daily_seva",
      paymentMethod: "upi_qr",
      paymentStatus: "pending_verification",
      publicAcknowledgement: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can mark unverified_user_reported with optional referenceNote
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      paymentStatus: "unverified_user_reported",
      referenceNote: "UPI ref 4821",
      updatedAt: pastDate(2000),
    })
  );

  // Alice CANNOT mark her own donation as verified or change amountInr
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      paymentStatus: "verified",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      amountInr: 500,
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot read or list Alice's donations or run collectionGroup query
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("donations").get());
  await assertFails(bob.collectionGroup("donations").get());

  // Spoofed unverified admin cannot verify donations
  await assertFails(
    spoofedAdminDb().collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      paymentStatus: "verified",
      verificationSource: "Spoof",
      verifiedByAdminUid: "spoof_uid",
      updatedAt: pastDate(1000),
    })
  );

  // Verified admin CANNOT mark verified without verificationSource (>= 3 chars)
  await assertFails(
    admin.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      paymentStatus: "verified",
      verifiedByAdminUid: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Alice CANNOT create or inject receiptNumber on client side
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_receipt_hack").set({
      userId: ALICE_UID,
      amountInr: 1,
      category: "daily_seva",
      paymentMethod: "upi_intent",
      paymentStatus: "initiated",
      receiptNumber: "MV-RCP-FAKE-1",
      publicAcknowledgement: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can initiate UPI intent with date key & txn ref and cancel later
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_upi").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      amountInr: 1,
      category: "daily_seva",
      paymentMethod: "upi_intent",
      paymentStatus: "initiated",
      contributionDateKey: "2026-12-08",
      transactionRef: "MV123456789",
      publicAcknowledgement: false,
      isTestTransaction: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_upi").update({
      paymentStatus: "cancelled",
      updatedAt: pastDate(1500),
    })
  );

  // Verified admin CAN verify WITH verificationSource, verifiedByAdminUid & receiptNumber
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      paymentStatus: "verified",
      verificationSource: "SBI Passbook UTR 4821 matched",
      verifiedByAdminUid: ADMIN_UID,
      receiptNumber: "MV-RCP-20261208-DON1",
      updatedAt: pastDate(500),
    })
  );

  // Once verified, owner can no longer alter the record
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_1").update({
      paymentStatus: "failed",
      updatedAt: pastDate(100),
    })
  );

  // Admin collectionGroup read succeeds
  await assertSucceeds(admin.collectionGroup("donations").get());
});

test("Matha config: Guruji name guard & QR activation guard & admin spoof protection", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const ts = pastDate(10000);

  const validConfig = {
    gurujiName: "Abhinava Murughendra Shivacharya",
    gurujiTitleKn: "ಪರಮಪೂಜ್ಯ ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು",
    gurujiTitleEn: "Paramapujya Abhinava Murughendra Shivacharya",
    gurujiIntroKn: "ಪರಿಚಯ",
    gurujiIntroEn: "Intro",
    mathaNameKn: "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ",
    mathaNameEn: "Samsthana Hiremath, Shri Kshetra Shirshyad",
    mathaLocationKn: "ಶಿರಶ್ಯಾಡ, ಇಂಡಿ, ವಿಜಯಪುರ",
    mathaLocationEn: "Shirshyad, Indi, Vijayapura",
    aboutHistoryKn: "ಇತಿಹಾಸ",
    aboutHistoryEn: "History",
    contactPhone: "",
    contactDetailsKn: "ವಿಳಾಸ",
    contactDetailsEn: "Address",
    hostelTitleKn: "ವಿದ್ಯಾರ್ಥಿ ನಿಲಯ",
    hostelTitleEn: "Student Hostel",
    hostelStatusKn: "ನಿರ್ಮಾಣ ಹಂತದಲ್ಲಿದೆ",
    hostelStatusEn: "Under construction — nearing completion",
    hostelCapacityTextKn: "300 ವಿದ್ಯಾರ್ಥಿಗಳು",
    hostelCapacityTextEn: "Planned ~300 students",
    hostelFacilitiesKn: "ಸೌಲಭ್ಯಗಳು",
    hostelFacilitiesEn: "Facilities",
    hostelMilestonesKn: "ಮೈಲಿಗಲ್ಲು",
    hostelMilestonesEn: "Milestones",
    whatsappInviteUrl: "https://chat.whatsapp.com/BAvu8SWraTBBGPGuMLXYB1?mode=wwt",
    whatsappDescKn: "ಸಮುದಾಯ",
    whatsappDescEn: "Community",
    whatsappActive: false,
    dailyAmountInr: 1,
    monthlyAmountInr: 30,
    annualAmountInr: 365,
    updatedByUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  };

  // Reject superseded name at rules layer
  await assertFails(
    admin.collection("matha_config").doc("main").set({
      ...validConfig,
      gurujiName: "Abhinava Gurubasava Shivacharya",
    })
  );

  // Reject non-admin or spoofed unverified admin
  await assertFails(
    alice.collection("matha_config").doc("main").set({ ...validConfig, updatedByUid: ALICE_UID })
  );
  await assertFails(
    spoofedAdminDb().collection("matha_config").doc("main").set({ ...validConfig, updatedByUid: "spoof_uid" })
  );

  // Reject excluded pamphlet historical markers in mathaHistoryEn
  await assertFails(
    admin.collection("matha_config").doc("main").set({
      ...validConfig,
      mathaHistoryEn: "Shri Gangadhareshwara of Shirashyada Kshetra and Shivanubhava",
    })
  );

  // Admin valid config succeeds
  await assertSucceeds(admin.collection("matha_config").doc("main").set(validConfig));

  // Devotee can read config
  await assertSucceeds(alice.collection("matha_config").doc("main").get());

  // QR activation requires accountConfirmed == true, non-empty image, and beneficiaryName >= 3
  await assertFails(
    admin.collection("matha_config").doc("donation_qr").set({
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk",
      beneficiaryName: "Samsthana Hiremath Shirshyad Trust",
      upiOrBankSummary: "trust@bank",
      verificationNotes: "Pending confirmation",
      accountConfirmed: false,
      qrActive: true,
      updatedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    admin.collection("matha_config").doc("donation_qr").set({
      qrImageBase64: "",
      beneficiaryName: "",
      upiOrBankSummary: "",
      verificationNotes: "",
      accountConfirmed: true,
      qrActive: true,
      updatedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("matha_config").doc("donation_qr").set({
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk",
      beneficiaryName: "Samsthana Hiremath Shirshyad Trust",
      upiOrBankSummary: "trust@bank",
      upiId: "trust@bank",
      upiPaymentLink: "upi://pay?pa=trust@bank&pn=Samsthana%20Hiremath",
      qrClassification: "upi_id",
      verificationNotes: "Verified official bank QR",
      accountConfirmed: true,
      qrActive: true,
      updatedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Client query alignment & published filters across events, blessings, materials, hostel", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const ts = pastDate(10000);

  await assertSucceeds(
    admin.collection("events").doc("ev_pub").set({
      titleKn: "ಪ್ರಕಟಿತ ಕಾರ್ಯಕ್ರಮ",
      titleEn: "Published Event",
      descriptionKn: "ವಿವರ",
      descriptionEn: "Desc",
      category: "today",
      eventDateText: "Today",
      published: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("blessings").doc("bl_pub").set({
      titleKn: "ಆಶೀರ್ವಚನ",
      titleEn: "Blessing",
      descriptionKn: "ವಿವರ",
      descriptionEn: "Desc",
      category: "blessing",
      dateText: "Today",
      durationSeconds: 120,
      published: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("material_requirements").doc("mat_1").set({
      nameKn: "ಅಕ್ಕಿ",
      nameEn: "Rice",
      descriptionKn: "ವಿವರ",
      descriptionEn: "Desc",
      category: "Food supplies",
      requirementStatus: "needed",
      active: true,
      updatedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("hostel_updates").doc("hu_1").set({
      titleKn: "ಪ್ರಗತಿ",
      titleEn: "Progress",
      descriptionKn: "ವಿವರ",
      descriptionEn: "Desc",
      dateText: "Dec 2026",
      published: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("gallery_media").doc("gm_pub").set({
      titleKn: "ಪ್ರಕಟಿತ ಫೋಟೋ",
      titleEn: "Published Photo",
      descriptionKn: "ವಿವರ",
      descriptionEn: "Desc",
      captionKn: "ಶಿರಶ್ಯಾಡ",
      captionEn: "Shirshyad",
      mediaType: "photo",
      category: "matha",
      dateText: "Dec 2026",
      imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwC",
      durationSeconds: 0,
      published: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("gallery_media").doc("gm_draft").set({
      titleKn: "ಕರಡು ವೀಡಿಯೊ",
      titleEn: "Draft Video",
      mediaType: "video",
      category: "building_progress",
      dateText: "Dec 2026",
      mediaUrl: "https://example.org/hostel.mp4",
      durationSeconds: 95,
      published: false,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can mark events cancelled and toggle hostel update published flag
  await assertSucceeds(
    admin.collection("events").doc("ev_pub").update({
      cancelled: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    admin.collection("hostel_updates").doc("hu_1").update({
      titleEn: "Progress Updated",
      published: false,
      updatedAt: pastDate(500),
    })
  );

  // Filtered queries matching MathaRepository succeed for devotee
  await assertSucceeds(alice.collection("events").where("published", "==", true).get());
  await assertSucceeds(alice.collection("blessings").where("published", "==", true).get());
  await assertSucceeds(alice.collection("gallery_media").where("published", "==", true).get());
  await assertSucceeds(alice.collection("material_requirements").where("active", "==", true).get());
  await assertSucceeds(alice.collection("hostel_updates").where("published", "==", true).get());

  // Unfiltered queries & draft document gets MUST fail for ordinary devotee
  await assertFails(alice.collection("events").get());
  await assertFails(alice.collection("blessings").get());
  await assertFails(alice.collection("gallery_media").get());
  await assertFails(alice.collection("gallery_media").doc("gm_draft").get());
  await assertFails(alice.collection("material_requirements").get());
  await assertFails(alice.collection("hostel_updates").get());
  await assertFails(
    alice.collection("hostel_updates").doc("hu_1").update({
      published: true,
      updatedAt: pastDate(200),
    })
  );

  // Unfiltered admin queries succeed
  await assertSucceeds(admin.collection("events").get());
  await assertSucceeds(admin.collection("blessings").get());
  await assertSucceeds(admin.collection("gallery_media").get());
  await assertSucceeds(admin.collection("material_requirements").get());
  await assertSucceeds(admin.collection("hostel_updates").get());
});

test("Public contributors opt-in, admin delegation, and immutable audit logs", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const bob = devoteeDb(BOB_UID);
  const staff = devoteeDb(STAFF_UID);
  const ts = pastDate(10000);

  // Opt-in public contributor
  await assertSucceeds(
    alice.collection("public_contributors").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      contributorType: "monthly",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bob.collection("public_contributors").get());
  await assertFails(bob.collection("public_contributors").doc(ALICE_UID).delete());
  await assertSucceeds(alice.collection("public_contributors").doc(ALICE_UID).delete());

  // Ordinary devotee cannot self-promote to admin
  await assertFails(
    alice.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      label: "Fake Admin",
      addedByUid: ALICE_UID,
      createdAt: ts,
    })
  );

  // Bootstrap admin can add staff admin; staff admin can create audit log; nobody can edit/delete audit log
  await assertSucceeds(
    admin.collection("admins").doc(STAFF_UID).set({
      uid: STAFF_UID,
      email: "staff@example.com",
      label: "Matha Manager",
      addedByUid: ADMIN_UID,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    staff.collection("admin_audit_logs").doc("log_1").set({
      actorUid: STAFF_UID,
      actorEmail: "staff@example.com",
      action: "TEST_ACTION",
      targetPath: "events/ev_1",
      summary: "Staff audit entry",
      createdAt: ts,
    })
  );

  await assertFails(
    admin.collection("admin_audit_logs").doc("log_1").update({ summary: "Tampered" })
  );
  await assertFails(
    admin.collection("admin_audit_logs").doc("log_1").delete()
  );
  await assertFails(alice.collection("admin_audit_logs").get());
});

test("Material pledges: owner create/query/cancel & admin-only receipt confirmation", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const bob = devoteeDb(BOB_UID);
  const ts = pastDate(10000);

  // Alice cannot create an already-confirmed pledge
  await assertFails(
    alice.collection("material_pledges").doc("pl_fake").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      requirementId: "mat_1",
      requirementNameKn: "ಅಕ್ಕಿ",
      requirementNameEn: "Rice",
      category: "Food supplies",
      quantityOffered: "25 kg",
      deliveryNotes: "Tomorrow",
      enquiryStatus: "confirmed_received",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid devotee material enquiry
  await assertSucceeds(
    alice.collection("material_pledges").doc("pl_1").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      requirementId: "mat_1",
      requirementNameKn: "ಅಕ್ಕಿ",
      requirementNameEn: "Rice",
      category: "Food supplies",
      quantityOffered: "25 kg",
      deliveryNotes: "Will deliver Sunday morning",
      enquiryStatus: "submitted",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner scoped query succeeds; unfiltered query or Bob reading Alice's pledge fails
  await assertSucceeds(alice.collection("material_pledges").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("material_pledges").get());
  await assertFails(bob.collection("material_pledges").doc("pl_1").get());

  // Devotee cannot confirm receipt themselves
  await assertFails(
    alice.collection("material_pledges").doc("pl_1").update({
      enquiryStatus: "confirmed_received",
      updatedAt: pastDate(2000),
    })
  );

  // Admin cannot confirm without verificationSource >= 3 chars
  await assertFails(
    admin.collection("material_pledges").doc("pl_1").update({
      enquiryStatus: "confirmed_received",
      verifiedByAdminUid: ADMIN_UID,
      updatedAt: pastDate(1500),
    })
  );

  // Admin CAN confirm receipt WITH verificationSource
  await assertSucceeds(
    admin.collection("material_pledges").doc("pl_1").update({
      enquiryStatus: "confirmed_received",
      verificationSource: "Received by hostel warden, register #42",
      verifiedByAdminUid: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list all pledges
  await assertSucceeds(admin.collection("material_pledges").get());

  // Alice can cancel an unconfirmed submitted pledge
  await assertSucceeds(
    alice.collection("material_pledges").doc("pl_2").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      requirementId: "mat_1",
      requirementNameKn: "ಅಕ್ಕಿ",
      requirementNameEn: "Rice",
      category: "Food supplies",
      quantityOffered: "10 kg",
      deliveryNotes: "Evening",
      enquiryStatus: "submitted",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("material_pledges").doc("pl_2").update({
      enquiryStatus: "cancelled",
      updatedAt: pastDate(500),
    })
  );
});

test("Donations: optional receipt preference, independent privacy toggle, and post-verification lock", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const ts = pastDate(10000);

  // Donor can create donation choosing NO receipt (default) without extra fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      amountInr: 1,
      category: "daily_seva",
      paymentMethod: "upi_qr",
      paymentStatus: "pending_verification",
      publicAcknowledgement: false,
      wantsReceipt: false,
      hideDonorDetailsOnReceipt: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Donor can create donation requesting receipt AND hiding donor details (anonymous receipt)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_anon_rcp").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice Real Name",
      amountInr: 30,
      category: "monthly",
      paymentMethod: "upi_qr",
      paymentStatus: "unverified_user_reported",
      publicAcknowledgement: false,
      wantsReceipt: true,
      hideDonorDetailsOnReceipt: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // While unverified, owner can toggle receipt preference & privacy settings
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").update({
      wantsReceipt: true,
      hideDonorDetailsOnReceipt: false,
      receiptDonorName: "Alice Family",
      updatedAt: pastDate(2000),
    })
  );

  // Admin verifies the donation
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").update({
      paymentStatus: "verified",
      verificationSource: "Bank passbook UTR 8812",
      verifiedByAdminUid: ADMIN_UID,
      receiptNumber: "MV-RCP-20261208-DONR",
      updatedAt: pastDate(1000),
    })
  );

  // Once verified, owner cannot tamper with receipt preferences or privacy flags
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").update({
      hideDonorDetailsOnReceipt: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Matha config: centralized trust settings, restore snapshot, and excluded marker checks", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const ts = pastDate(10000);

  const trustConfig = {
    gurujiName: "Abhinava Murughendra Shivacharya",
    gurujiTitleKn: "ಪರಮಪೂಜ್ಯ ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು",
    gurujiTitleEn: "Paramapujya Abhinava Murughendra Shivacharya",
    gurujiIntroKn: "ಪರಿಚಯ",
    gurujiIntroEn: "Intro",
    mathaNameKn: "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ",
    mathaNameEn: "Samsthana Hiremath, Shri Kshetra Shirshyad",
    mathaLocationKn: "ಶಿರಶ್ಯಾಡ, ಇಂಡಿ, ವಿಜಯಪುರ",
    mathaLocationEn: "Shirshyad, Indi, Vijayapura",
    aboutHistoryKn: "ಸೇವಾ ಚಟುವಟಿಕೆಗಳು",
    aboutHistoryEn: "Approved activities",
    contactPhone: "",
    contactDetailsKn: "ವಿಳಾಸ",
    contactDetailsEn: "Address",
    hostelTitleKn: "ವಿದ್ಯಾರ್ಥಿ ನಿಲಯ",
    hostelTitleEn: "Student Hostel",
    hostelStatusKn: "ನಿರ್ಮಾಣ ಹಂತದಲ್ಲಿದೆ",
    hostelStatusEn: "Under construction — nearing completion",
    hostelCapacityTextKn: "300 ವಿದ್ಯಾರ್ಥಿಗಳು",
    hostelCapacityTextEn: "Planned ~300 students",
    hostelFacilitiesKn: "ಸೌಲಭ್ಯಗಳು",
    hostelFacilitiesEn: "Facilities",
    hostelMilestonesKn: "ಮೈಲಿಗಲ್ಲು",
    hostelMilestonesEn: "Milestones",
    whatsappInviteUrl: "https://chat.whatsapp.com/BAvu8SWraTBBGPGuMLXYB1?mode=wwt",
    whatsappDescKn: "ಸಮುದಾಯ",
    whatsappDescEn: "Community",
    whatsappActive: false,
    dailyAmountInr: 1,
    monthlyAmountInr: 30,
    annualAmountInr: 365,
    trustNameKn: "ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ದತ್ತಿ ಟ್ರಸ್ಟ್",
    trustNameEn: "Shri Abhinava Murughendra Charitable Trust",
    trustDescriptionKn: "ಶಿಕ್ಷಣ ಮತ್ತು ಅನ್ನದಾನ ಟ್ರಸ್ಟ್",
    trustDescriptionEn: "Education and Free Food Charitable Trust",
    trustAddressKn: "ಶಿರಶ್ಯಾಡ, ತಾ. ಇಂಡಿ, ವಿಜಯಪುರ",
    trustAddressEn: "Shirshyad, Indi, Vijayapura",
    trustContactKn: "ಕಚೇರಿ ಸಮಯ 9am - 6pm",
    trustContactEn: "Office Hours 9am - 6pm",
    trustReceiptNotesKn: "ರಸೀದಿ ಸೂಚನೆ",
    trustReceiptNotesEn: "Official charitable acknowledgement",
    trustDetailsPublished: true,
    prevTrustNameKn: "ಹಿಂದಿನ ಟ್ರಸ್ಟ್ ಹೆಸರು",
    prevTrustNameEn: "Previous Trust Name",
    prevTrustDescriptionKn: "",
    prevTrustDescriptionEn: "",
    prevTrustAddressKn: "",
    prevTrustAddressEn: "",
    prevTrustContactKn: "",
    prevTrustContactEn: "",
    prevTrustReceiptNotesKn: "",
    prevTrustReceiptNotesEn: "",
    trustHasPreviousVersion: true,
    updatedByUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  };

  // Ordinary devotee cannot save trust settings
  await assertFails(
    alice.collection("matha_config").doc("main").set({ ...trustConfig, updatedByUid: ALICE_UID })
  );

  // Excluded pamphlet markers in trust description or receipt notes are rejected
  await assertFails(
    admin.collection("matha_config").doc("main").set({
      ...trustConfig,
      trustDescriptionEn: "History Behind Shri's Math and Shivanubhava",
    })
  );
  await assertFails(
    admin.collection("matha_config").doc("main").set({
      ...trustConfig,
      trustReceiptNotesEn: "Shri Gangadhareshwara of Shirashyada Kshetra",
    })
  );

  // Admin valid trust settings + previous snapshot succeeds
  await assertSucceeds(admin.collection("matha_config").doc("main").set(trustConfig));
});


test("Donations: optional receipt preference, independent privacy toggle, and post-verification lock", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const ts = pastDate(10000);

  // Donor can create donation choosing NO receipt (default) without extra fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice",
      amountInr: 1,
      category: "daily_seva",
      paymentMethod: "upi_qr",
      paymentStatus: "pending_verification",
      publicAcknowledgement: false,
      wantsReceipt: false,
      hideDonorDetailsOnReceipt: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Donor can create donation requesting receipt AND hiding donor details (anonymous receipt)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_anon_rcp").set({
      userId: ALICE_UID,
      donorDisplayName: "Alice Real Name",
      amountInr: 30,
      category: "monthly",
      paymentMethod: "upi_qr",
      paymentStatus: "unverified_user_reported",
      publicAcknowledgement: false,
      wantsReceipt: true,
      hideDonorDetailsOnReceipt: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // While unverified, owner can toggle receipt preference & privacy settings
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").update({
      wantsReceipt: true,
      hideDonorDetailsOnReceipt: false,
      receiptDonorName: "Alice Family",
      updatedAt: pastDate(2000),
    })
  );

  // Admin verifies the donation
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").update({
      paymentStatus: "verified",
      verificationSource: "Bank passbook UTR 8812",
      verifiedByAdminUid: ADMIN_UID,
      receiptNumber: "MV-RCP-20261208-DONR",
      updatedAt: pastDate(1000),
    })
  );

  // Once verified, owner cannot tamper with receipt preferences or privacy flags
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("donations").doc("don_no_rcp").update({
      hideDonorDetailsOnReceipt: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Matha config: centralized trust settings, restore snapshot, and excluded marker checks", async () => {
  const admin = adminDb();
  const alice = devoteeDb(ALICE_UID);
  const ts = pastDate(10000);

  const trustConfig = {
    gurujiName: "Abhinava Murughendra Shivacharya",
    gurujiTitleKn: "ಪರಮಪೂಜ್ಯ ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು",
    gurujiTitleEn: "Paramapujya Abhinava Murughendra Shivacharya",
    gurujiIntroKn: "ಪರಿಚಯ",
    gurujiIntroEn: "Intro",
    mathaNameKn: "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ",
    mathaNameEn: "Samsthana Hiremath, Shri Kshetra Shirshyad",
    mathaLocationKn: "ಶಿರಶ್ಯಾಡ, ಇಂಡಿ, ವಿಜಯಪುರ",
    mathaLocationEn: "Shirshyad, Indi, Vijayapura",
    aboutHistoryKn: "ಸೇವಾ ಚಟುವಟಿಕೆಗಳು",
    aboutHistoryEn: "Approved activities",
    contactPhone: "",
    contactDetailsKn: "ವಿಳಾಸ",
    contactDetailsEn: "Address",
    hostelTitleKn: "ವಿದ್ಯಾರ್ಥಿ ನಿಲಯ",
    hostelTitleEn: "Student Hostel",
    hostelStatusKn: "ನಿರ್ಮಾಣ ಹಂತದಲ್ಲಿದೆ",
    hostelStatusEn: "Under construction — nearing completion",
    hostelCapacityTextKn: "300 ವಿದ್ಯಾರ್ಥಿಗಳು",
    hostelCapacityTextEn: "Planned ~300 students",
    hostelFacilitiesKn: "ಸೌಲಭ್ಯಗಳು",
    hostelFacilitiesEn: "Facilities",
    hostelMilestonesKn: "ಮೈಲಿಗಲ್ಲು",
    hostelMilestonesEn: "Milestones",
    whatsappInviteUrl: "https://chat.whatsapp.com/BAvu8SWraTBBGPGuMLXYB1?mode=wwt",
    whatsappDescKn: "ಸಮುದಾಯ",
    whatsappDescEn: "Community",
    whatsappActive: false,
    dailyAmountInr: 1,
    monthlyAmountInr: 30,
    annualAmountInr: 365,
    trustNameKn: "ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ದತ್ತಿ ಟ್ರಸ್ಟ್",
    trustNameEn: "Shri Abhinava Murughendra Charitable Trust",
    trustDescriptionKn: "ಶಿಕ್ಷಣ ಮತ್ತು ಅನ್ನದಾನ ಟ್ರಸ್ಟ್",
    trustDescriptionEn: "Education and Free Food Charitable Trust",
    trustAddressKn: "ಶಿರಶ್ಯಾಡ, ತಾ. ಇಂಡಿ, ವಿಜಯಪುರ",
    trustAddressEn: "Shirshyad, Indi, Vijayapura",
    trustContactKn: "ಕಚೇರಿ ಸಮಯ 9am - 6pm",
    trustContactEn: "Office Hours 9am - 6pm",
    trustReceiptNotesKn: "ರಸೀದಿ ಸೂಚನೆ",
    trustReceiptNotesEn: "Official charitable acknowledgement",
    trustDetailsPublished: true,
    prevTrustNameKn: "ಹಿಂದಿನ ಟ್ರಸ್ಟ್ ಹೆಸರು",
    prevTrustNameEn: "Previous Trust Name",
    prevTrustDescriptionKn: "",
    prevTrustDescriptionEn: "",
    prevTrustAddressKn: "",
    prevTrustAddressEn: "",
    prevTrustContactKn: "",
    prevTrustContactEn: "",
    prevTrustReceiptNotesKn: "",
    prevTrustReceiptNotesEn: "",
    trustHasPreviousVersion: true,
    updatedByUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  };

  // Ordinary devotee cannot save trust settings
  await assertFails(
    alice.collection("matha_config").doc("main").set({ ...trustConfig, updatedByUid: ALICE_UID })
  );

  // Excluded pamphlet markers in trust description or receipt notes are rejected
  await assertFails(
    admin.collection("matha_config").doc("main").set({
      ...trustConfig,
      trustDescriptionEn: "History Behind Shri's Math and Shivanubhava",
    })
  );
  await assertFails(
    admin.collection("matha_config").doc("main").set({
      ...trustConfig,
      trustReceiptNotesEn: "Shri Gangadhareshwara of Shirashyada Kshetra",
    })
  );

  // Admin valid trust settings + previous snapshot succeeds
  await assertSucceeds(admin.collection("matha_config").doc("main").set(trustConfig));
});

