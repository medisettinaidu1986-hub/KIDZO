const express = require("express");
const crypto = require("node:crypto");
const { initializeApp, cert } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getAppCheck } = require("firebase-admin/app-check");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

// The key comes only from the Render environment variable. Never put it in GitHub.
initializeApp({ credential: cert(JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT)) });

const app = express();
app.use(express.json({ limit: "20kb" }));

const HTTP_STATUS = {
  "invalid-argument": 400, "failed-precondition": 400, unauthenticated: 401,
  "permission-denied": 403, "not-found": 404, "already-exists": 409, internal: 500,
};

class HttpsError extends Error {
  constructor(code, message) {
    super(message);
    this.code = code;
  }
}

// Same request/response format as a Firebase callable function.
function callable(name, handler) {
  app.post(`/${name}`, async (req, res) => {
    try {
      if (process.env.REQUIRE_APP_CHECK !== "false") {
        await getAppCheck()
          .verifyToken(req.get("X-Firebase-AppCheck") || "")
          .catch(() => { throw new HttpsError("unauthenticated", "App Check failed."); });
      }
      const idToken = (req.get("Authorization") || "").replace(/^Bearer /, "");
      const token = await getAuth()
        .verifyIdToken(idToken)
        .catch((e) => {
  console.error("TOKEN ERROR:", idToken ? "token received" : "no token", e.code, e.message);
  throw new HttpsError("unauthenticated", "Sign-in is required.");
});
      const result = await handler({ auth: { uid: token.uid, token }, data: req.body?.data });
      res.json({ result: result ?? null });
    } catch (err) {
      const known = err instanceof HttpsError;
      if (!known) console.error(name, err);
      const code = known ? err.code : "internal";
      res.status(HTTP_STATUS[code] || 500).json({
        error: {
          status: code.toUpperCase().replace(/-/g, "_"),
          message: known ? err.message : "Something went wrong.",
        },
      });
    }
  });
}

app.get("/", (req, res) => res.send("Kidzo server is running"));

const DATABASE_ID = "ai-studio-android-kidzo-8662168b-173e-43fa-9183-7fd87f250f4e";
const BOOTSTRAP_ADMIN_EMAIL = "medisettinaidu1986@gmail.com";
const LEGACY_PRIMARY_SCHOOL_ID = "school_legacy_1";

function getDb() {
  return getFirestore(DATABASE_ID);
}

function normalizeEmail(email) {
  return String(email || "").trim().toLowerCase();
}

function inviteDocIdForSchoolEmail(schoolId, email) {
  return crypto
    .createHash("sha256")
    .update(`${schoolId}:${normalizeEmail(email)}`)
    .digest("hex")
    .slice(0, 32);
}

function legacyInviteDocIdForEmail(email) {
  return crypto
    .createHash("sha256")
    .update(normalizeEmail(email))
    .digest("hex")
    .slice(0, 32);
}

function isValidId(id) {
  return typeof id === "string" && /^[a-zA-Z0-9_-]{1,64}$/.test(id);
}

async function assertCallerIsSchoolAdmin(request) {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign-in is required.");
  }
  const db = getDb();
  const adminDoc = await db.collection("admins").doc(request.auth.uid).get();
  if (!adminDoc.exists) {
    throw new HttpsError("permission-denied", "Only registered school admins can manage accounts.");
  }
  const adminData = adminDoc.data() || {};
  const schoolId = String(adminData.schoolId || "").trim();
  if (!schoolId) {
    throw new HttpsError("failed-precondition", "Complete School Registration before adding accounts.");
  }
  const schoolSnap = await db.collection("schools").doc(schoolId).get();
  const schoolDisplayName = String(schoolSnap.data()?.appDisplayName || adminData.schoolDisplayName || "").trim();
  return {
    uid: request.auth.uid,
    schoolId,
    schoolDisplayName,
  };
}

/**
 * Commits non-destructive merge updates in chunks safely below Firestore's 500-write batch limit.
 */
async function backfillCollectionSchoolId(db, collectionName, schoolId, options = {}) {
  const snap = await db.collection(collectionName).get();
  if (snap.empty) return 0;

  let updated = 0;
  let batch = db.batch();
  let opsInBatch = 0;

  for (const docSnap of snap.docs) {
    const data = docSnap.data() || {};
    if (data.schoolId && String(data.schoolId).trim().length > 0) {
      continue;
    }
    if (typeof options.shouldInclude === "function" && !options.shouldInclude(data, docSnap.id)) {
      continue;
    }
    const patch = {
      schoolId,
      ...(options.extraFields ? options.extraFields(data) : {}),
    };
    batch.set(docSnap.ref, patch, { merge: true });
    opsInBatch += 1;
    updated += 1;

    if (opsInBatch >= 400) {
      await batch.commit();
      batch = db.batch();
      opsInBatch = 0;
    }
  }
  if (opsInBatch > 0) {
    await batch.commit();
  }
  return updated;
}

/**
 * Callable Function: registers a new school for a verified Google user (Admin Login flow).
 * - Validates all 7 required fields (email comes strictly from request.auth.token.email).
 * - Rejects existing Drivers/Parents so they cannot hijack or create an admin role.
 * - Idempotently returns the caller's existing school if already registered.
 * - For the bootstrap admin email, runs a one-time, non-destructive backfill attaching all
 *   existing legacy records without deleting anything or changing existing QR/bus IDs.
 * - For every other new school, creates isolated school-prefixed starter buses.
 */
callable("registerSchool", async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Please sign in with Google first.");
  }

  const uid = request.auth.uid;
  const email = normalizeEmail(request.auth.token.email);
  const emailVerified = request.auth.token.email_verified === true;
  if (!email || !emailVerified) {
    throw new HttpsError("permission-denied", "A verified Google email address is required.");
  }

  const data = request.data || {};
  const schoolName = String(data.schoolName || "").trim();
  const appDisplayName = String(data.appDisplayName || "").trim();
  const area = String(data.area || "").trim();
  const address = String(data.address || "").trim();
  const adminName = String(data.adminName || "").trim();
  const phone = String(data.phone || "").trim();

  if (!schoolName || schoolName.length > 120) {
    throw new HttpsError("invalid-argument", "Enter a valid School Name (1–120 characters).");
  }
  if (!appDisplayName || appDisplayName.length > 80) {
    throw new HttpsError("invalid-argument", "Enter a valid App Display Name (1–80 characters).");
  }
  if (!area || area.length > 100) {
    throw new HttpsError("invalid-argument", "Enter a valid Area (1–100 characters).");
  }
  if (!address || address.length > 260) {
    throw new HttpsError("invalid-argument", "Enter a valid Address (1–260 characters).");
  }
  if (!adminName || adminName.length > 100) {
    throw new HttpsError("invalid-argument", "Enter a valid Admin Name (1–100 characters).");
  }
  if (!phone || phone.length < 5 || phone.length > 40) {
    throw new HttpsError("invalid-argument", "Enter a valid Phone Number.");
  }

  const db = getDb();
  const auth = getAuth();

  // Check if user already belongs to a Driver/Parent account — refuse privilege escalation.
  const userRef = db.collection("users").doc(uid);
  const existingUserSnap = await userRef.get();
  if (existingUserSnap.exists) {
    const existingRole = String(existingUserSnap.data()?.role || "").toLowerCase();
    if (existingRole === "driver" || existingRole === "parent") {
      throw new HttpsError(
        "permission-denied",
        "This Google account is already registered as a Driver or Parent and cannot register a school."
      );
    }
  }

  // Idempotent return if this admin already registered a school.
  const adminRef = db.collection("admins").doc(uid);
  const existingAdminSnap = await adminRef.get();
  if (existingAdminSnap.exists && existingAdminSnap.data()?.schoolId) {
    const existingSchoolId = String(existingAdminSnap.data().schoolId);
    const schoolSnap = await db.collection("schools").doc(existingSchoolId).get();
    if (schoolSnap.exists) {
      const s = schoolSnap.data() || {};
      return {
        schoolId: existingSchoolId,
        schoolName: s.schoolName || schoolName,
        appDisplayName: s.appDisplayName || appDisplayName,
        area: s.area || area,
        address: s.address || address,
        adminName: s.adminName || adminName,
        phone: s.adminPhone || phone,
        email: s.adminEmail || email,
        migratedCount: 0,
        alreadyRegistered: true,
      };
    }
  }

  const isBootstrapAdmin = email === BOOTSTRAP_ADMIN_EMAIL;
  const schoolId = isBootstrapAdmin
    ? LEGACY_PRIMARY_SCHOOL_ID
    : `sch_${crypto.randomBytes(6).toString("hex")}`;

  const schoolRef = db.collection("schools").doc(schoolId);
  const existingSchoolSnap = await schoolRef.get();
  if (existingSchoolSnap.exists && existingSchoolSnap.data()?.adminUid !== uid) {
    throw new HttpsError("already-exists", "The primary school is already registered by another admin.");
  }

  const batch = db.batch();
  batch.set(
    schoolRef,
    {
      schoolId,
      schoolName,
      appDisplayName,
      area,
      address,
      adminUid: uid,
      adminName,
      adminPhone: phone,
      adminEmail: email,
      legacyMigrated: isBootstrapAdmin,
      ...(existingSchoolSnap.exists ? {} : { createdAt: FieldValue.serverTimestamp() }),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  batch.set(
    adminRef,
    {
      email,
      schoolId,
      schoolDisplayName: appDisplayName,
      ...(existingAdminSnap.exists ? {} : { createdAt: FieldValue.serverTimestamp() }),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  batch.set(
    userRef,
    {
      userId: uid,
      email,
      displayName: adminName,
      role: "admin",
      schoolId,
      schoolDisplayName: appDisplayName,
      ...(existingUserSnap.exists ? {} : { createdAt: FieldValue.serverTimestamp() }),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  // New non-bootstrap schools get isolated school-scoped starter buses.
  if (!isBootstrapAdmin) {
    [
      { id: `${schoolId}_bus_1`, name: "Bus 1" },
      { id: `${schoolId}_bus_2`, name: "Bus 2" },
    ].forEach(({ id, name }) => {
      batch.set(db.collection("buses").doc(id), {
        schoolId,
        name,
        routeLabel: "School route: start to school",
        driverUid: "",
        driverName: "Unassigned",
        driverPhone: "",
        parentUids: [],
        progressPercent: 0,
        playing: true,
        updatedAt: FieldValue.serverTimestamp(),
      });
      batch.set(db.collection("driverBuses").doc(id), {
        schoolId,
        name,
        routeLabel: "School route: start to school",
        driverUid: "",
        driverName: "Unassigned",
        progressPercent: 0,
        playing: true,
        updatedAt: FieldValue.serverTimestamp(),
      });
    });
  }

  await batch.commit();

  await auth.setCustomUserClaims(uid, {
    role: "admin",
    schoolId,
  });

  // One-time non-destructive backfill for bootstrap admin's existing data (never deletes anything).
  let migratedCount = 0;
  if (isBootstrapAdmin) {
    const collections = [
      "buses",
      "driverBuses",
      "drivers",
      "parents",
      "students",
      "driverRoster",
      "notifications",
      "driverEvents",
    ];
    for (const col of collections) {
      migratedCount += await backfillCollectionSchoolId(db, col, schoolId);
    }
    migratedCount += await backfillCollectionSchoolId(db, "accountInvites", schoolId, {
      extraFields: () => ({ schoolDisplayName: appDisplayName }),
    });
    migratedCount += await backfillCollectionSchoolId(db, "users", schoolId, {
      shouldInclude: (u) => u.role === "driver" || u.role === "parent",
      extraFields: () => ({ schoolDisplayName: appDisplayName }),
    });
  }

  return {
    schoolId,
    schoolName,
    appDisplayName,
    area,
    address,
    adminName,
    phone,
    email,
    migratedCount,
    alreadyRegistered: false,
  };
});

/**
 * School-Admin-only Callable Function:
 * Creates or updates a passwordless Google Sign-In account (Driver or Parent ONLY),
 * strictly scoped to the calling Admin's own schoolId.
 */
callable("provisionUserAccount", async (request) => {
  const adminCtx = await assertCallerIsSchoolAdmin(request);
  const { schoolId, schoolDisplayName } = adminCtx;

  const data = request.data || {};
  const role = String(data.role || "").trim().toLowerCase();
  const name = String(data.name || "").trim();
  const phone = String(data.phone || "").trim();
  const email = normalizeEmail(data.email);
  const loginId = String(data.loginId || "").trim();
  const busId = String(data.busId || "").trim();
  const busName = String(data.busName || "").trim();
  const address = String(data.address || "").trim();

  if (!["driver", "parent"].includes(role)) {
    throw new HttpsError("invalid-argument", "Role must be either 'driver' or 'parent'.");
  }
  if (!name || name.length > 100 || !phone || phone.length > 40 || !loginId || loginId.length > 80) {
    throw new HttpsError("invalid-argument", "Valid name, phone, and loginId are required.");
  }
  if (!email || !email.includes("@") || email.length > 254) {
    throw new HttpsError("invalid-argument", "A valid email address is required.");
  }
  if (email === BOOTSTRAP_ADMIN_EMAIL) {
    throw new HttpsError("permission-denied", "Cannot modify the admin account through this function.");
  }
  if (role === "driver" && (!isValidId(busId) || !busName || busName.length > 60)) {
    throw new HttpsError("invalid-argument", "Driver accounts require a valid busId and busName.");
  }
  if (role === "parent" && (!address || address.length > 240)) {
    throw new HttpsError("invalid-argument", "Parent accounts require a valid address.");
  }

  const db = getDb();
  if (role === "driver") {
    const busSnap = await db.collection("buses").doc(busId).get();
    if (!busSnap.exists || busSnap.data()?.schoolId !== schoolId) {
      throw new HttpsError("permission-denied", "Assigned bus does not exist in your school.");
    }
  }

  const auth = getAuth();
  let userRecord;

  try {
    userRecord = await auth.getUserByEmail(email);
    // Refuse to modify any admin account or any user belonging to another school.
    const existingAdminDoc = await db.collection("admins").doc(userRecord.uid).get();
    if (existingAdminDoc.exists || userRecord.customClaims?.role === "admin") {
      throw new HttpsError("permission-denied", "Cannot modify an existing admin account.");
    }
    const existingUserDoc = await db.collection("users").doc(userRecord.uid).get();
    if (existingUserDoc.exists) {
      const existingSchoolId = String(existingUserDoc.data()?.schoolId || "").trim();
      if (existingSchoolId && existingSchoolId !== schoolId) {
        throw new HttpsError(
          "permission-denied",
          "This Google email already belongs to another school."
        );
      }
    }
    userRecord = await auth.updateUser(userRecord.uid, {
      displayName: name,
      disabled: false,
    });
  } catch (err) {
    if (err instanceof HttpsError) {
      throw err;
    }
    if (err.code === "auth/user-not-found") {
      // Passwordless Auth user so the driver/parent signs in with Google only.
      userRecord = await auth.createUser({
        email,
        displayName: name,
        emailVerified: true,
        disabled: false,
      });
    } else {
      throw new HttpsError("internal", "Failed to look up or create Firebase Auth user.");
    }
  }

  const inviteId = inviteDocIdForSchoolEmail(schoolId, email);
  const inviteRef = db.collection("accountInvites").doc(inviteId);
  await inviteRef.set({
    schoolId,
    schoolDisplayName,
    email,
    role,
    name,
    phone,
    loginId,
    ...(role === "driver" ? { busId, busName } : { address }),
    status: "pending",
    createdByUid: request.auth.uid,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  await auth.setCustomUserClaims(userRecord.uid, {
    role,
    schoolId,
    ...(role === "driver" ? { assignedBusId: busId } : {}),
  });

  const batch = db.batch();
  const userRef = db.collection("users").doc(userRecord.uid);
  const existingUserSnap = await userRef.get();
  batch.set(
    userRef,
    {
      userId: userRecord.uid,
      email,
      displayName: name,
      role,
      schoolId,
      schoolDisplayName,
      ...(role === "driver" ? { assignedBusId: busId } : {}),
      ...(existingUserSnap.exists ? {} : { createdAt: FieldValue.serverTimestamp() }),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  if (role === "driver") {
    batch.set(db.collection("drivers").doc(userRecord.uid), {
      schoolId,
      driverUid: userRecord.uid,
      name,
      phone,
      email,
      loginId,
      busId,
      busName,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    batch.set(
      db.collection("buses").doc(busId),
      {
        schoolId,
        name: busName,
        driverUid: userRecord.uid,
        driverName: name,
        driverPhone: phone,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
    batch.set(
      db.collection("driverBuses").doc(busId),
      {
        schoolId,
        name: busName,
        driverUid: userRecord.uid,
        driverName: name,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  } else {
    batch.set(db.collection("parents").doc(userRecord.uid), {
      schoolId,
      parentUid: userRecord.uid,
      name,
      phone,
      email,
      loginId,
      address,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  batch.update(inviteRef, {
    status: "claimed",
    claimedByUid: userRecord.uid,
    updatedAt: FieldValue.serverTimestamp(),
  });

  await batch.commit();

  return {
    uid: userRecord.uid,
    schoolId,
    email,
    role,
    displayName: name,
    assignedBusId: role === "driver" ? busId : null,
    status: "provisioned",
  };
});

/**
 * Fans out driver-emitted events (/driverEvents) into parent-scoped /notifications
 * server-side with strict schoolId + driver/bus/student verification.
 */
const handleDriverEvent = async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const eventSchoolId = typeof data.schoolId === "string" ? data.schoolId.trim() : "";
    if (!eventSchoolId) return;

    const db = getDb();
    const isTripAlert = data.type === "dropped" || data.type === "picked_up";

    if (isTripAlert) {
      if (!data.studentId || typeof data.studentId !== "string") return;

      const studentSnap = await db.collection("students").doc(data.studentId).get();
      if (!studentSnap.exists) return;

      const student = studentSnap.data() || {};
      const parentUid = typeof student.parentUid === "string" ? student.parentUid.trim() : "";
      if (!parentUid || parentUid === "unassigned_parent") return;

      // Enforce strict same-school + assigned bus & driver verification
      if (
        student.schoolId !== eventSchoolId ||
        student.busId !== data.busId ||
        student.driverUid !== data.driverUid ||
        data.createdByUid !== data.driverUid
      ) {
        return;
      }

      const studentName = String(student.name || "Your child").trim().slice(0, 100);
      const stopName = String(student.stopName || "").trim().slice(0, 80);
      const homeLocation = stopName ? `Home (${stopName})` : "Home";
      const tripPeriod = data.tripPeriod === "evening" ? "evening" : "morning";
      const isPickup = data.type === "picked_up";

      const createdDate = event.data?.createTime ? new Date(event.data.createTime) : new Date();
      const safeDate = Number.isNaN(createdDate.getTime()) ? new Date() : createdDate;
      const fallbackDateKey = safeDate.toISOString().slice(0, 10);
      const dateKey =
        typeof data.dateKey === "string" && /^\d{4}-\d{2}-\d{2}$/.test(data.dateKey)
          ? data.dateKey
          : fallbackDateKey;

      const formattedDate = (() => {
        const [y, m, d] = dateKey.split("-").map((part) => parseInt(part, 10));
        const keyDate = new Date(Date.UTC(y, m - 1, d));
        if (Number.isNaN(keyDate.getTime())) return dateKey;
        return new Intl.DateTimeFormat("en-US", {
          month: "short",
          day: "numeric",
          year: "numeric",
          timeZone: "UTC",
        }).format(keyDate);
      })();

      const formattedTime = new Intl.DateTimeFormat("en-US", {
        hour: "numeric",
        minute: "2-digit",
        hour12: true,
        timeZone: "UTC",
        timeZoneName: "short",
      }).format(safeDate);

      let title;
      let location;
      let headline;
      if (tripPeriod === "morning" && isPickup) {
        title = "Picked Up";
        location = homeLocation.slice(0, 120);
        headline = `${studentName} was picked up from home and is on the bus.`;
      } else if (tripPeriod === "morning" && !isPickup) {
        title = "Dropped";
        location = "School";
        headline = `${studentName} was dropped at school.`;
      } else if (tripPeriod === "evening" && isPickup) {
        title = "Picked Up";
        location = "School";
        headline = `${studentName} was picked up from school and is on the bus.`;
      } else {
        title = "Dropped";
        location = homeLocation.slice(0, 120);
        headline = `${studentName} was dropped at home.`;
      }

      const bodyText = `${headline} (${formattedDate}, ${formattedTime} • Location: ${location})`;
      const notifId = `trip_${dateKey}_${data.studentId}_${tripPeriod}_${data.type}`
        .replace(/[^a-zA-Z0-9_-]/g, "_")
        .slice(0, 128);

      try {
        await db.collection("notifications").doc(notifId).create({
          schoolId: eventSchoolId,
          title,
          message: bodyText,
          busId: data.busId,
          busName: data.busName,
          type: data.type,
          studentId: data.studentId,
          studentName,
          location,
          tripPeriod,
          dateKey,
          droppedAt: FieldValue.serverTimestamp(),
          parentUid,
          driverUid: data.driverUid,
          createdByUid: data.createdByUid,
          createdAt: FieldValue.serverTimestamp(),
        });
      } catch (err) {
        if (err?.code === 6 || err?.code === "already-exists") {
          return;
        }
        throw err;
      }

      const tokensSnap = await db
        .collection("fcmTokens")
        .doc(parentUid)
        .collection("devices")
        .get();
      if (tokensSnap.empty) return;

      const tokenEntries = [];
      const seenTokens = new Set();
      tokensSnap.docs.forEach((docSnap) => {
        const token = docSnap.get("token");
        if (typeof token === "string" && token.length >= 20 && !seenTokens.has(token)) {
          seenTokens.add(token);
          tokenEntries.push({ ref: docSnap.ref, token });
        }
      });
      if (tokenEntries.length === 0) return;

      try {
        const response = await getMessaging().sendEachForMulticast({
          tokens: tokenEntries.map((entry) => entry.token),
          notification: {
            title,
            body: bodyText,
          },
          data: {
            type: data.type,
            tripPeriod,
            dateKey,
            notificationId: notifId,
            title,
            headline,
            message: bodyText,
            studentId: String(data.studentId).slice(0, 128),
            studentName,
            location,
            busName: String(data.busName || "").slice(0, 60),
            droppedAtMillis: String(safeDate.getTime()),
          },
          android: {
            priority: "high",
            notification: {
              channelId: "kidzo_dropped_alerts",
              tag: notifId,
            },
          },
        });

        const cleanupBatch = db.batch();
        let hasCleanup = false;
        response.responses.forEach((res, idx) => {
          const code = res.error?.code;
          if (
            code === "messaging/registration-token-not-registered" ||
            code === "messaging/invalid-registration-token"
          ) {
            cleanupBatch.delete(tokenEntries[idx].ref);
            hasCleanup = true;
          }
        });
        if (hasCleanup) {
          await cleanupBatch.commit();
        }
      } catch (err) {
        console.error("Failed to send trip FCM push notification", {
          notifId,
          code: err?.code || "unknown",
        });
      }
      return;
    }

    const targetParentUids = new Set();

    if (data.studentId) {
      const studentSnap = await db.collection("students").doc(data.studentId).get();
      const student = studentSnap.data() || {};
      if (student.schoolId === eventSchoolId) {
        const parentUid = student.parentUid;
        if (parentUid && parentUid !== "unassigned_parent") {
          targetParentUids.add(parentUid);
        }
      }
    } else if (data.busId) {
      const busSnap = await db.collection("buses").doc(data.busId).get();
      const bus = busSnap.data() || {};
      if (bus.schoolId === eventSchoolId) {
        const parentUids = bus.parentUids || [];
        parentUids.forEach((uid) => {
          if (uid) targetParentUids.add(uid);
        });
      }
    }

    if (targetParentUids.size === 0) return;

    const batch = db.batch();
    targetParentUids.forEach((parentUid) => {
      const notifRef = db.collection("notifications").doc(`evt_${event.id}_${parentUid}`);
      batch.set(notifRef, {
        schoolId: eventSchoolId,
        title: data.title,
        message: data.message,
        busId: data.busId,
        busName: data.busName,
        type: data.type,
        ...(data.studentId ? { studentId: data.studentId } : {}),
        parentUid,
        driverUid: data.driverUid,
        createdByUid: data.createdByUid,
        createdAt: FieldValue.serverTimestamp(),
      });
    });
    await batch.commit();
  };

// The app calls this right after it saves a driver event.
callable("driverEvent", async (request) => {
  const eventId = String(request.data?.eventId || "");
  if (!/^[a-zA-Z0-9_-]{1,128}$/.test(eventId)) {
    throw new HttpsError("invalid-argument", "A valid eventId is required.");
  }
  const snap = await getDb().collection("driverEvents").doc(eventId).get();
  if (!snap.exists) throw new HttpsError("not-found", "Event not found.");
  const event = snap.data();
  if (request.auth.token.role !== "driver" ||
      event.createdByUid !== request.auth.uid ||
      event.driverUid !== request.auth.uid ||
      event.schoolId !== request.auth.token.schoolId) {
    throw new HttpsError("permission-denied", "You cannot send this event.");
  }
  await handleDriverEvent({ id: eventId, data: snap });
  return { ok: true };
});

app.listen(process.env.PORT || 3000, () => console.log("Kidzo server started"));
