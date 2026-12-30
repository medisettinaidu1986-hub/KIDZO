const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const SCHOOL_A = "school_legacy_1";
const SCHOOL_B = "sch_second_2";

const ADMIN_EMAIL = "medisettinaidu1986@gmail.com";
const ADMIN_UID = "admin_uid_1";
const ADMIN_B_EMAIL = "adminb@secondschool.test";
const ADMIN_B_UID = "admin_uid_b";
const SPOOFED_ADMIN_UID = "spoofed_admin_uid";
const STRANGER_UID = "stranger_uid_999";
const DRIVER_1_UID = "driver_1_uid";
const DRIVER_2_UID = "driver_2_uid";
const DRIVER_B_UID = "driver_b_uid";
const PARENT_A_UID = "parent_a_uid";
const PARENT_B_UID = "parent_b_uid";
const PARENT_S2_UID = "parent_s2_uid";

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

async function seedWorld() {
  const created = pastDate(20000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    // Schools
    await db.collection("schools").doc(SCHOOL_A).set({
      schoolId: SCHOOL_A,
      schoolName: "Sunrise Public School",
      appDisplayName: "Sunrise",
      area: "Downtown",
      address: "100 Main St",
      adminUid: ADMIN_UID,
      adminName: "Primary Admin",
      adminPhone: "555-1000",
      adminEmail: ADMIN_EMAIL,
      legacyMigrated: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("schools").doc(SCHOOL_B).set({
      schoolId: SCHOOL_B,
      schoolName: "Greenfield Academy",
      appDisplayName: "Greenfield",
      area: "Northside",
      address: "200 Oak Ave",
      adminUid: ADMIN_B_UID,
      adminName: "Second Admin",
      adminPhone: "555-2000",
      adminEmail: ADMIN_B_EMAIL,
      legacyMigrated: false,
      createdAt: created,
      updatedAt: created,
    });

    // Admins
    await db.collection("admins").doc(ADMIN_UID).set({
      email: ADMIN_EMAIL,
      schoolId: SCHOOL_A,
      schoolDisplayName: "Sunrise",
      createdAt: created,
    });
    await db.collection("admins").doc(ADMIN_B_UID).set({
      email: ADMIN_B_EMAIL,
      schoolId: SCHOOL_B,
      schoolDisplayName: "Greenfield",
      createdAt: created,
    });

    // School A users
    await db.collection("users").doc(DRIVER_1_UID).set({
      schoolId: SCHOOL_A,
      schoolDisplayName: "Sunrise",
      userId: DRIVER_1_UID,
      email: "driver1@school.test",
      displayName: "Driver One",
      role: "driver",
      assignedBusId: "bus_1",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(DRIVER_2_UID).set({
      schoolId: SCHOOL_A,
      schoolDisplayName: "Sunrise",
      userId: DRIVER_2_UID,
      email: "driver2@school.test",
      displayName: "Driver Two",
      role: "driver",
      assignedBusId: "bus_2",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(PARENT_A_UID).set({
      schoolId: SCHOOL_A,
      schoolDisplayName: "Sunrise",
      userId: PARENT_A_UID,
      email: "parenta@school.test",
      displayName: "Parent A",
      role: "parent",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(PARENT_B_UID).set({
      schoolId: SCHOOL_A,
      schoolDisplayName: "Sunrise",
      userId: PARENT_B_UID,
      email: "parentb@school.test",
      displayName: "Parent B",
      role: "parent",
      createdAt: created,
      updatedAt: created,
    });

    // School B users
    await db.collection("users").doc(DRIVER_B_UID).set({
      schoolId: SCHOOL_B,
      schoolDisplayName: "Greenfield",
      userId: DRIVER_B_UID,
      email: "driverb@secondschool.test",
      displayName: "Driver B",
      role: "driver",
      assignedBusId: `${SCHOOL_B}_bus_1`,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(PARENT_S2_UID).set({
      schoolId: SCHOOL_B,
      schoolDisplayName: "Greenfield",
      userId: PARENT_S2_UID,
      email: "parents2@secondschool.test",
      displayName: "Parent S2",
      role: "parent",
      createdAt: created,
      updatedAt: created,
    });

    // School A buses & driverBuses
    await db.collection("buses").doc("bus_1").set({
      schoolId: SCHOOL_A,
      name: "Bus 1",
      routeLabel: "Start to school",
      driverUid: DRIVER_1_UID,
      driverName: "Driver One",
      driverPhone: "555-0101",
      parentUids: [PARENT_A_UID],
      progressPercent: 10,
      playing: true,
      updatedAt: created,
    });
    await db.collection("buses").doc("bus_2").set({
      schoolId: SCHOOL_A,
      name: "Bus 2",
      routeLabel: "West route",
      driverUid: DRIVER_2_UID,
      driverName: "Driver Two",
      driverPhone: "555-0102",
      parentUids: [PARENT_B_UID],
      progressPercent: 20,
      playing: true,
      updatedAt: created,
    });
    await db.collection("driverBuses").doc("bus_1").set({
      schoolId: SCHOOL_A,
      name: "Bus 1",
      routeLabel: "Start to school",
      driverUid: DRIVER_1_UID,
      driverName: "Driver One",
      progressPercent: 10,
      playing: true,
      updatedAt: created,
    });
    await db.collection("driverBuses").doc("bus_2").set({
      schoolId: SCHOOL_A,
      name: "Bus 2",
      routeLabel: "West route",
      driverUid: DRIVER_2_UID,
      driverName: "Driver Two",
      progressPercent: 20,
      playing: true,
      updatedAt: created,
    });

    // School B bus & driverBus
    await db.collection("buses").doc(`${SCHOOL_B}_bus_1`).set({
      schoolId: SCHOOL_B,
      name: "Bus 1",
      routeLabel: "North route",
      driverUid: DRIVER_B_UID,
      driverName: "Driver B",
      driverPhone: "555-2101",
      parentUids: [PARENT_S2_UID],
      progressPercent: 30,
      playing: true,
      updatedAt: created,
    });
    await db.collection("driverBuses").doc(`${SCHOOL_B}_bus_1`).set({
      schoolId: SCHOOL_B,
      name: "Bus 1",
      routeLabel: "North route",
      driverUid: DRIVER_B_UID,
      driverName: "Driver B",
      progressPercent: 30,
      playing: true,
      updatedAt: created,
    });

    // Drivers & parents
    await db.collection("drivers").doc(DRIVER_1_UID).set({
      schoolId: SCHOOL_A,
      driverUid: DRIVER_1_UID,
      name: "Driver One",
      phone: "555-0101",
      email: "driver1@school.test",
      loginId: "driver1",
      busId: "bus_1",
      busName: "Bus 1",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("drivers").doc(DRIVER_B_UID).set({
      schoolId: SCHOOL_B,
      driverUid: DRIVER_B_UID,
      name: "Driver B",
      phone: "555-2101",
      email: "driverb@secondschool.test",
      loginId: "driverB",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("parents").doc(PARENT_A_UID).set({
      schoolId: SCHOOL_A,
      parentUid: PARENT_A_UID,
      name: "Parent A",
      phone: "555-0201",
      email: "parenta@school.test",
      loginId: "parentA",
      address: "14 Maple Lane",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("parents").doc(PARENT_S2_UID).set({
      schoolId: SCHOOL_B,
      parentUid: PARENT_S2_UID,
      name: "Parent S2",
      phone: "555-2201",
      email: "parents2@secondschool.test",
      loginId: "parentS2",
      address: "88 Cedar Rd",
      createdAt: created,
      updatedAt: created,
    });

    // Students & driverRoster
    await db.collection("students").doc("student_a").set({
      schoolId: SCHOOL_A,
      qrId: "KZ-DEMO-1",
      name: "Child A",
      studentClass: "3A",
      parentUid: PARENT_A_UID,
      parentName: "Parent A",
      stopName: "Maple Corner",
      busId: "bus_1",
      busName: "Bus 1",
      driverUid: DRIVER_1_UID,
      boarded: false,
      photoConsent: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("driverRoster").doc("student_a").set({
      schoolId: SCHOOL_A,
      qrId: "KZ-DEMO-1",
      name: "Child A",
      stopName: "Maple Corner",
      busId: "bus_1",
      busName: "Bus 1",
      driverUid: DRIVER_1_UID,
      boarded: false,
      photoConsent: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("students").doc("student_b").set({
      schoolId: SCHOOL_A,
      qrId: "KZ-DEMO-2",
      name: "Child B",
      studentClass: "4B",
      parentUid: PARENT_B_UID,
      parentName: "Parent B",
      stopName: "Oak Gate",
      busId: "bus_2",
      busName: "Bus 2",
      driverUid: DRIVER_2_UID,
      boarded: false,
      photoConsent: true,
      photoConsentUpdatedAt: created,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("driverRoster").doc("student_b").set({
      schoolId: SCHOOL_A,
      qrId: "KZ-DEMO-2",
      name: "Child B",
      stopName: "Oak Gate",
      busId: "bus_2",
      busName: "Bus 2",
      driverUid: DRIVER_2_UID,
      boarded: false,
      photoConsent: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("students").doc("student_s2").set({
      schoolId: SCHOOL_B,
      qrId: "KZ-S2-1",
      name: "Child S2",
      studentClass: "2C",
      parentUid: PARENT_S2_UID,
      parentName: "Parent S2",
      stopName: "Cedar Gate",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      driverUid: DRIVER_B_UID,
      boarded: false,
      photoConsent: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("driverRoster").doc("student_s2").set({
      schoolId: SCHOOL_B,
      qrId: "KZ-S2-1",
      name: "Child S2",
      stopName: "Cedar Gate",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      driverUid: DRIVER_B_UID,
      boarded: false,
      photoConsent: false,
      createdAt: created,
      updatedAt: created,
    });

    // Notifications & events
    await db.collection("notifications").doc("notif_a").set({
      schoolId: SCHOOL_A,
      title: "Student boarded",
      message: "Child A boarded Bus 1",
      busId: "bus_1",
      busName: "Bus 1",
      type: "boarded",
      studentId: "student_a",
      parentUid: PARENT_A_UID,
      driverUid: DRIVER_1_UID,
      createdByUid: DRIVER_1_UID,
      createdAt: created,
    });
    await db.collection("notifications").doc("notif_b").set({
      schoolId: SCHOOL_A,
      title: "Student boarded",
      message: "Child B boarded Bus 2",
      busId: "bus_2",
      busName: "Bus 2",
      type: "boarded",
      studentId: "student_b",
      parentUid: PARENT_B_UID,
      driverUid: DRIVER_2_UID,
      createdByUid: DRIVER_2_UID,
      createdAt: created,
    });
    await db.collection("notifications").doc("notif_s2").set({
      schoolId: SCHOOL_B,
      title: "Student boarded",
      message: "Child S2 boarded Bus 1",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      type: "boarded",
      studentId: "student_s2",
      parentUid: PARENT_S2_UID,
      driverUid: DRIVER_B_UID,
      createdByUid: DRIVER_B_UID,
      createdAt: created,
    });
    await db.collection("driverEvents").doc("evt_s2").set({
      schoolId: SCHOOL_B,
      title: "SOS Alert",
      message: "School B demo alert",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      type: "sos",
      driverUid: DRIVER_B_UID,
      createdByUid: DRIVER_B_UID,
      createdAt: created,
    });
    await db.collection("accountInvites").doc("inv_s2").set({
      schoolId: SCHOOL_B,
      schoolDisplayName: "Greenfield",
      email: "pending.s2@secondschool.test",
      role: "parent",
      name: "Pending S2",
      phone: "555-2999",
      loginId: "pendingS2",
      address: "1 Pine St",
      status: "pending",
      createdByUid: ADMIN_B_UID,
      createdAt: created,
      updatedAt: created,
    });
  });
}

test("Unauthenticated user is denied all reads and writes", async () => {
  await seedWorld();
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("schools").doc(SCHOOL_A).get());
  await assertFails(db.collection("users").doc(PARENT_A_UID).get());
  await assertFails(db.collection("buses").doc("bus_1").get());
  await assertFails(db.collection("driverBuses").doc("bus_1").get());
  await assertFails(db.collection("students").doc("student_a").get());
  await assertFails(db.collection("driverRoster").doc("student_a").get());
  await assertFails(db.collection("drivers").doc(DRIVER_1_UID).get());
  await assertFails(db.collection("parents").doc(PARENT_A_UID).get());
  await assertFails(db.collection("notifications").doc("notif_a").get());
  await assertFails(db.collection("driverEvents").get());
  await assertFails(db.collection("accountInvites").get());
});

test("Unprovisioned user cannot self-register or claim any role", async () => {
  await seedWorld();
  const db = testEnv.authenticatedContext(STRANGER_UID, {
    email: "stranger@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);

  await assertFails(
    db.collection("users").doc(STRANGER_UID).set({
      schoolId: SCHOOL_A,
      userId: STRANGER_UID,
      email: "stranger@example.com",
      displayName: "Stranger",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    db.collection("admins").doc(STRANGER_UID).set({
      email: "stranger@example.com",
      schoolId: SCHOOL_A,
      createdAt: now,
    })
  );
  await assertFails(db.collection("schools").doc(SCHOOL_A).get());
  await assertFails(db.collection("students").doc("student_a").get());
  await assertFails(db.collection("driverRoster").doc("student_a").get());
  await assertFails(db.collection("buses").doc("bus_1").get());
  await assertFails(db.collection("driverBuses").doc("bus_1").get());
  await assertFails(db.collection("accountInvites").get());
});

test("Bootstrap admin email WITHOUT /admins/{uid} doc is denied until school registration", async () => {
  await seedWorld();
  const unregDb = testEnv.authenticatedContext(SPOOFED_ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(unregDb.collection("schools").doc(SCHOOL_A).get());
  await assertFails(unregDb.collection("students").where("schoolId", "==", SCHOOL_A).get());
  await assertFails(unregDb.collection("buses").where("schoolId", "==", SCHOOL_A).get());
  await assertFails(unregDb.collection("accountInvites").where("schoolId", "==", SCHOOL_A).get());
});

test("Users cannot change their own role, assignedBusId, or schoolId", async () => {
  await seedWorld();
  const parentDb = testEnv.authenticatedContext(PARENT_A_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_1_UID).firestore();

  await assertFails(
    parentDb.collection("users").doc(PARENT_A_UID).update({
      role: "admin",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    driverDb.collection("users").doc(DRIVER_1_UID).update({
      role: "admin",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    driverDb.collection("users").doc(DRIVER_1_UID).update({
      assignedBusId: "bus_2",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    driverDb.collection("users").doc(DRIVER_1_UID).update({
      schoolId: SCHOOL_B,
      updatedAt: pastDate(1000),
    })
  );
});

test("Parent can read ONLY own child, own bus, own school, and own notifications", async () => {
  await seedWorld();
  const parentADb = testEnv.authenticatedContext(PARENT_A_UID).firestore();

  await assertSucceeds(parentADb.collection("schools").doc(SCHOOL_A).get());
  await assertSucceeds(parentADb.collection("students").doc("student_a").get());
  await assertSucceeds(
    parentADb.collection("students")
      .where("schoolId", "==", SCHOOL_A)
      .where("parentUid", "==", PARENT_A_UID)
      .get()
  );
  await assertSucceeds(parentADb.collection("buses").doc("bus_1").get());
  await assertSucceeds(
    parentADb.collection("buses")
      .where("schoolId", "==", SCHOOL_A)
      .where("parentUids", "array-contains", PARENT_A_UID)
      .get()
  );
  await assertSucceeds(
    parentADb.collection("notifications")
      .where("schoolId", "==", SCHOOL_A)
      .where("parentUid", "==", PARENT_A_UID)
      .get()
  );
  await assertSucceeds(parentADb.collection("parents").doc(PARENT_A_UID).get());

  // Denied cross-parent, unfiltered, cross-school, and driver-only reads
  await assertFails(parentADb.collection("schools").doc(SCHOOL_B).get());
  await assertFails(parentADb.collection("schools").get());
  await assertFails(parentADb.collection("students").doc("student_b").get());
  await assertFails(parentADb.collection("students").get());
  await assertFails(parentADb.collection("buses").doc("bus_2").get());
  await assertFails(parentADb.collection("buses").get());
  await assertFails(parentADb.collection("notifications").doc("notif_b").get());
  await assertFails(parentADb.collection("notifications").get());
  await assertFails(parentADb.collection("drivers").doc(DRIVER_1_UID).get());
  await assertFails(parentADb.collection("driverBuses").doc("bus_1").get());
  await assertFails(parentADb.collection("driverRoster").doc("student_a").get());
  await assertFails(parentADb.collection("driverEvents").get());
  await assertFails(parentADb.collection("accountInvites").get());

  await assertFails(
    parentADb.collection("students").doc("student_a").update({
      boarded: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    parentADb.collection("buses").doc("bus_1").update({
      routeLabel: "Hacked",
      updatedAt: pastDate(1000),
    })
  );
});

test("Driver is isolated to own school driverBuses, driverRoster, and driverEvents — zero parent PII", async () => {
  await seedWorld();
  const driver1Db = testEnv.authenticatedContext(DRIVER_1_UID).firestore();
  const now = pastDate(1000);

  await assertSucceeds(driver1Db.collection("schools").doc(SCHOOL_A).get());
  await assertSucceeds(driver1Db.collection("driverBuses").doc("bus_1").get());
  await assertSucceeds(
    driver1Db.collection("driverBuses")
      .where("schoolId", "==", SCHOOL_A)
      .where("driverUid", "==", DRIVER_1_UID)
      .get()
  );
  await assertSucceeds(
    driver1Db.collection("driverRoster")
      .where("schoolId", "==", SCHOOL_A)
      .where("driverUid", "==", DRIVER_1_UID)
      .get()
  );
  await assertSucceeds(
    driver1Db.collection("driverRoster").doc("student_a").update({
      boarded: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    driver1Db.collection("driverBuses").doc("bus_1").update({
      progressPercent: 45,
      playing: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    driver1Db.collection("driverEvents").doc("evt_1").set({
      schoolId: SCHOOL_A,
      title: "Student boarded",
      message: "Child A boarded Bus 1",
      busId: "bus_1",
      busName: "Bus 1",
      type: "boarded",
      studentId: "student_a",
      driverUid: DRIVER_1_UID,
      createdByUid: DRIVER_1_UID,
      createdAt: now,
    })
  );

  // Strict denial of parent PII and cross-school docs
  await assertFails(driver1Db.collection("schools").doc(SCHOOL_B).get());
  await assertFails(driver1Db.collection("buses").doc("bus_1").get());
  await assertFails(driver1Db.collection("students").doc("student_a").get());
  await assertFails(driver1Db.collection("parents").doc(PARENT_A_UID).get());
  await assertFails(driver1Db.collection("notifications").doc("notif_a").get());
  await assertFails(driver1Db.collection("driverBuses").doc("bus_2").get());
  await assertFails(driver1Db.collection("driverRoster").doc("student_b").get());
  await assertFails(driver1Db.collection("driverBuses").doc(`${SCHOOL_B}_bus_1`).get());
  await assertFails(driver1Db.collection("driverRoster").doc("student_s2").get());

  // Cannot emit event claiming another schoolId or bus from another school
  await assertFails(
    driver1Db.collection("driverEvents").doc("evt_cross_school").set({
      schoolId: SCHOOL_B,
      title: "Spoof",
      message: "Wrong school",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      type: "sos",
      driverUid: DRIVER_1_UID,
      createdByUid: DRIVER_1_UID,
      createdAt: now,
    })
  );
  await assertFails(
    driver1Db.collection("driverEvents").doc("evt_cross_bus_school").set({
      schoolId: SCHOOL_A,
      title: "Spoof",
      message: "Wrong bus school",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      type: "sos",
      driverUid: DRIVER_1_UID,
      createdByUid: DRIVER_1_UID,
      createdAt: now,
    })
  );
});

test("Strict multi-school tenant isolation: School A Admin CANNOT read or mutate School B data", async () => {
  await seedWorld();
  const adminADb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const adminBDb = testEnv.authenticatedContext(ADMIN_B_UID, {
    email: ADMIN_B_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);

  // Own school reads SUCCEED
  await assertSucceeds(adminADb.collection("schools").doc(SCHOOL_A).get());
  await assertSucceeds(adminADb.collection("buses").where("schoolId", "==", SCHOOL_A).get());
  await assertSucceeds(adminADb.collection("students").where("schoolId", "==", SCHOOL_A).get());
  await assertSucceeds(adminADb.collection("drivers").where("schoolId", "==", SCHOOL_A).get());
  await assertSucceeds(adminADb.collection("parents").where("schoolId", "==", SCHOOL_A).get());
  await assertSucceeds(adminADb.collection("accountInvites").where("schoolId", "==", SCHOOL_A).get());

  await assertSucceeds(adminBDb.collection("schools").doc(SCHOOL_B).get());
  await assertSucceeds(adminBDb.collection("buses").where("schoolId", "==", SCHOOL_B).get());
  await assertSucceeds(adminBDb.collection("students").where("schoolId", "==", SCHOOL_B).get());
  await assertSucceeds(adminBDb.collection("driverRoster").where("schoolId", "==", SCHOOL_B).get());

  // School listing & client writes strictly DENIED
  await assertFails(adminADb.collection("schools").get());
  await assertFails(adminADb.collection("schools").doc(SCHOOL_A).update({ appDisplayName: "Tamper" }));
  await assertFails(adminADb.collection("schools").doc("sch_fake").set({ schoolId: "sch_fake", schoolName: "Fake" }));

  // Cross-school GETs strictly DENIED for School A Admin
  await assertFails(adminADb.collection("schools").doc(SCHOOL_B).get());
  await assertFails(adminADb.collection("admins").doc(ADMIN_B_UID).get());
  await assertFails(adminADb.collection("users").doc(DRIVER_B_UID).get());
  await assertFails(adminADb.collection("users").doc(PARENT_S2_UID).get());
  await assertFails(adminADb.collection("buses").doc(`${SCHOOL_B}_bus_1`).get());
  await assertFails(adminADb.collection("driverBuses").doc(`${SCHOOL_B}_bus_1`).get());
  await assertFails(adminADb.collection("drivers").doc(DRIVER_B_UID).get());
  await assertFails(adminADb.collection("parents").doc(PARENT_S2_UID).get());
  await assertFails(adminADb.collection("students").doc("student_s2").get());
  await assertFails(adminADb.collection("driverRoster").doc("student_s2").get());
  await assertFails(adminADb.collection("notifications").doc("notif_s2").get());
  await assertFails(adminADb.collection("driverEvents").doc("evt_s2").get());
  await assertFails(adminADb.collection("accountInvites").doc("inv_s2").get());

  // Cross-school LISTs & unfiltered LISTs strictly DENIED
  await assertFails(adminADb.collection("buses").get());
  await assertFails(adminADb.collection("buses").where("schoolId", "==", SCHOOL_B).get());
  await assertFails(adminADb.collection("students").where("schoolId", "==", SCHOOL_B).get());
  await assertFails(adminADb.collection("drivers").where("schoolId", "==", SCHOOL_B).get());
  await assertFails(adminADb.collection("parents").where("schoolId", "==", SCHOOL_B).get());
  await assertFails(adminADb.collection("accountInvites").where("schoolId", "==", SCHOOL_B).get());

  // Cross-school CREATE / UPDATE / DELETE strictly DENIED
  await assertFails(
    adminADb.collection("buses").doc(`${SCHOOL_B}_bus_1`).update({
      routeLabel: "Hijacked",
      updatedAt: now,
    })
  );
  await assertFails(
    adminADb.collection("students").doc("student_s2").delete()
  );
  await assertFails(
    adminADb.collection("drivers").doc("cross_drv").set({
      schoolId: SCHOOL_A,
      driverUid: "cross_drv",
      name: "Cross Driver",
      phone: "555-9999",
      loginId: "crossdrv",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminADb.collection("students").doc("cross_stu").set({
      schoolId: SCHOOL_A,
      qrId: "KZ-CROSS-1",
      name: "Cross Kid",
      studentClass: "1A",
      parentUid: PARENT_A_UID,
      parentName: "Parent A",
      stopName: "Stop",
      busId: `${SCHOOL_B}_bus_1`,
      busName: "Bus 1",
      driverUid: DRIVER_B_UID,
      boarded: false,
      photoConsent: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminADb.collection("accountInvites").doc("inv_s2").update({
      status: "revoked",
      updatedAt: now,
    })
  );
  await assertFails(
    adminADb.collection("accountInvites").doc("inv_s2").delete()
  );
  await assertFails(
    adminADb.collection("users").doc(DRIVER_B_UID).delete()
  );
});

test("Parent photo consent strictly governs photoUrl in BOTH /students and /driverRoster", async () => {
  await seedWorld();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const parentADb = testEnv.authenticatedContext(PARENT_A_UID).firestore();
  const driver1Db = testEnv.authenticatedContext(DRIVER_1_UID).firestore();
  const now = pastDate(1000);

  await assertFails(
    adminDb.collection("students").doc("student_a").update({
      photoUrl: "https://example.com/student_a.jpg",
      updatedAt: now,
    })
  );
  await assertFails(
    driver1Db.collection("driverRoster").doc("student_a").update({
      boarded: true,
      photoUrl: "https://example.com/student_a.jpg",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentADb.collection("students").doc("student_a").update({
      photoConsent: true,
      photoConsentUpdatedAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentADb.collection("driverRoster").doc("student_a").update({
      photoConsent: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentADb.collection("students").doc("student_a").update({
      photoUrl: "https://example.com/student_a.jpg",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    parentADb.collection("driverRoster").doc("student_a").update({
      photoUrl: "https://example.com/student_a.jpg",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    parentADb.collection("students").doc("student_a").update({
      photoConsent: false,
      photoConsentUpdatedAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    parentADb.collection("students").doc("student_a").update({
      photoConsent: false,
      photoUrl: "",
      photoConsentUpdatedAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    parentADb.collection("driverRoster").doc("student_a").update({
      photoConsent: false,
      photoUrl: "",
      updatedAt: pastDate(100),
    })
  );
});

test("Verified user can claim ONLY own pending invite with matching schoolId", async () => {
  await seedWorld();
  const created = pastDate(10000);
  const now = pastDate(1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("buses").doc("bus_3").set({
      schoolId: SCHOOL_A,
      name: "Bus 3",
      routeLabel: "East route",
      driverUid: "",
      driverName: "Unassigned",
      driverPhone: "",
      parentUids: [],
      progressPercent: 0,
      playing: true,
      updatedAt: created,
    });
    await db.collection("driverBuses").doc("bus_3").set({
      schoolId: SCHOOL_A,
      name: "Bus 3",
      routeLabel: "East route",
      driverUid: "",
      driverName: "Unassigned",
      progressPercent: 0,
      playing: true,
      updatedAt: created,
    });
    await db.collection("accountInvites").doc("inv_driver_case").set({
      schoolId: SCHOOL_A,
      schoolDisplayName: "Sunrise",
      email: "new.driver@school.test",
      role: "driver",
      name: "Case Driver",
      phone: "555-0401",
      loginId: "drv_case",
      busId: "bus_3",
      busName: "Bus 3",
      status: "pending",
      createdByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    });
  });

  const NEW_DRV_UID = "new_drv_uid";
  const newDrvDb = testEnv.authenticatedContext(NEW_DRV_UID, {
    email: "new.driver@school.test",
    email_verified: true,
  }).firestore();

  // Attempt to claim into wrong schoolId MUST FAIL
  const wrongSchoolBatch = newDrvDb.batch();
  wrongSchoolBatch.set(newDrvDb.collection("users").doc(NEW_DRV_UID), {
    schoolId: SCHOOL_B,
    schoolDisplayName: "Greenfield",
    userId: NEW_DRV_UID,
    email: "new.driver@school.test",
    displayName: "Case Driver",
    role: "driver",
    assignedBusId: "bus_3",
    inviteId: "inv_driver_case",
    createdAt: now,
    updatedAt: now,
  });
  wrongSchoolBatch.set(newDrvDb.collection("drivers").doc(NEW_DRV_UID), {
    schoolId: SCHOOL_B,
    driverUid: NEW_DRV_UID,
    name: "Case Driver",
    phone: "555-0401",
    email: "new.driver@school.test",
    loginId: "drv_case",
    busId: "bus_3",
    busName: "Bus 3",
    createdAt: now,
    updatedAt: now,
  });
  wrongSchoolBatch.update(newDrvDb.collection("accountInvites").doc("inv_driver_case"), {
    status: "claimed",
    claimedByUid: NEW_DRV_UID,
    updatedAt: now,
  });
  await assertFails(wrongSchoolBatch.commit());

  // Valid claim with matching schoolId SUCCEEDS
  const validDrvBatch = newDrvDb.batch();
  validDrvBatch.set(newDrvDb.collection("users").doc(NEW_DRV_UID), {
    schoolId: SCHOOL_A,
    schoolDisplayName: "Sunrise",
    userId: NEW_DRV_UID,
    email: "new.driver@school.test",
    displayName: "Case Driver",
    role: "driver",
    assignedBusId: "bus_3",
    inviteId: "inv_driver_case",
    createdAt: now,
    updatedAt: now,
  });
  validDrvBatch.set(newDrvDb.collection("drivers").doc(NEW_DRV_UID), {
    schoolId: SCHOOL_A,
    driverUid: NEW_DRV_UID,
    name: "Case Driver",
    phone: "555-0401",
    email: "new.driver@school.test",
    loginId: "drv_case",
    busId: "bus_3",
    busName: "Bus 3",
    createdAt: now,
    updatedAt: now,
  });
  validDrvBatch.update(newDrvDb.collection("accountInvites").doc("inv_driver_case"), {
    status: "claimed",
    claimedByUid: NEW_DRV_UID,
    updatedAt: now,
  });
  await assertSucceeds(validDrvBatch.commit());
});

test("Dropped and Picked Up notifications stay strictly parent-only within their school", async () => {
  await seedWorld();
  const created = pastDate(5000);
  const now = pastDate(1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("notifications").doc("trip_2026-12-29_student_a_morning_picked_up").set({
      schoolId: SCHOOL_A,
      title: "Picked Up",
      message: "Child A was picked up from home and is on the bus.",
      busId: "bus_1",
      busName: "Bus 1",
      type: "picked_up",
      studentId: "student_a",
      studentName: "Child A",
      location: "Home (Maple Corner)",
      tripPeriod: "morning",
      dateKey: "2026-12-29",
      droppedAt: created,
      parentUid: PARENT_A_UID,
      driverUid: DRIVER_1_UID,
      createdByUid: DRIVER_1_UID,
      createdAt: created,
    });
  });

  const parentADb = testEnv.authenticatedContext(PARENT_A_UID).firestore();
  const parentS2Db = testEnv.authenticatedContext(PARENT_S2_UID).firestore();
  const driver1Db = testEnv.authenticatedContext(DRIVER_1_UID).firestore();
  const adminADb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const adminBDb = testEnv.authenticatedContext(ADMIN_B_UID, {
    email: ADMIN_B_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(parentADb.collection("notifications").doc("trip_2026-12-29_student_a_morning_picked_up").get());
  await assertFails(parentS2Db.collection("notifications").doc("trip_2026-12-29_student_a_morning_picked_up").get());
  await assertFails(driver1Db.collection("notifications").doc("trip_2026-12-29_student_a_morning_picked_up").get());
  await assertFails(adminADb.collection("notifications").doc("trip_2026-12-29_student_a_morning_picked_up").get());
  await assertFails(adminBDb.collection("notifications").doc("trip_2026-12-29_student_a_morning_picked_up").get());

  await assertSucceeds(
    driver1Db.collection("driverEvents").doc("evt_pickup_valid").set({
      schoolId: SCHOOL_A,
      title: "Picked Up",
      message: "Child A was picked up from home and is on the bus.",
      busId: "bus_1",
      busName: "Bus 1",
      type: "picked_up",
      studentId: "student_a",
      location: "Home (Maple Corner)",
      tripPeriod: "morning",
      dateKey: "2026-12-29",
      driverUid: DRIVER_1_UID,
      createdByUid: DRIVER_1_UID,
      createdAt: now,
    })
  );
  await assertFails(
    adminADb.collection("notifications").doc("drop_spoof").set({
      schoolId: SCHOOL_A,
      title: "Dropped",
      message: "Fake",
      busId: "bus_1",
      busName: "Bus 1",
      type: "dropped",
      studentId: "student_a",
      studentName: "Child A",
      location: "Home",
      droppedAt: now,
      parentUid: PARENT_A_UID,
      driverUid: DRIVER_1_UID,
      createdByUid: ADMIN_UID,
      createdAt: now,
    })
  );
});

test("FCM device tokens remain isolated to the owning parent", async () => {
  await seedWorld();
  const now = pastDate(1000);
  const validToken = "fcm_valid_test_token_0123456789abcdef";
  const deviceDocId = "a1b2c3d4e5f60718293a4b5c6d7e8f90";

  const parentADb = testEnv.authenticatedContext(PARENT_A_UID).firestore();
  const parentS2Db = testEnv.authenticatedContext(PARENT_S2_UID).firestore();
  const adminBDb = testEnv.authenticatedContext(ADMIN_B_UID, {
    email: ADMIN_B_EMAIL,
    email_verified: true,
  }).firestore();

  const ref = (db) => db.collection("fcmTokens").doc(PARENT_A_UID).collection("devices").doc(deviceDocId);
  await assertSucceeds(ref(parentADb).set({ userId: PARENT_A_UID, token: validToken, updatedAt: now }));
  await assertSucceeds(ref(parentADb).get());
  await assertFails(ref(parentS2Db).get());
  await assertFails(ref(adminBDb).get());
  await assertSucceeds(ref(parentADb).delete());
});
