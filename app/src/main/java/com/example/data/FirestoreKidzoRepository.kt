package com.example.data

import android.content.Context
import com.example.R
import com.example.messaging.KidzoNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom

data class SessionAccess(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: KidzoRole,
    val assignedBusId: String = "",
    val schoolId: String = "",
    val schoolDisplayName: String = "",
    val schoolName: String = "",
)

data class SchoolRegistrationResult(
    val schoolId: String,
    val schoolName: String,
    val appDisplayName: String,
    val migratedCount: Int = 0,
    val alreadyRegistered: Boolean = false,
)

data class ProvisionedAccountResult(
    val id: String,
    val email: String,
    val role: String,
    val provisionedOnServer: Boolean = false,
    val statusNote: String? = null,
)

class FirestoreKidzoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val functions: FirebaseFunctions? = null,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("You must sign in with Google before accessing Kidzo data.")

    /**
     * Resolves verified server/admin role and schoolId from /admins/{uid} and /users/{uid}.
     * Clients can NEVER assign, override, or change their own role or schoolId.
     */
    suspend fun resolveSessionAccess(uid: String): Result<SessionAccess> = try {
        val currentUser = auth.currentUser ?: throw CancellationException("User signed out.")
        if (currentUser.uid != uid) throw CancellationException("Active user changed.")

        // Ensure Firebase Auth ID token is ready before Firestore evaluates request.auth rules.
        runCatching { currentUser.getIdToken(false).await() }
        if (auth.currentUser?.uid != uid) throw CancellationException("Active user changed.")

        val email = currentUser.email.orEmpty().trim().lowercase()
        val displayName = currentUser.displayName.orEmpty().ifBlank { email }

        val adminSnap = runCatching {
            db.collection("admins").document(uid).get().await()
        }.getOrNull()

        if (adminSnap != null && adminSnap.exists()) {
            val schoolId = adminSnap.getString("schoolId").orEmpty().trim()
            val storedDisplayName = adminSnap.getString("schoolDisplayName").orEmpty().trim()
            if (schoolId.isNotBlank()) {
                val schoolInfo = fetchSchoolInfo(schoolId)
                Result.success(
                    SessionAccess(
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        role = KidzoRole.ADMIN,
                        schoolId = schoolId,
                        schoolDisplayName = storedDisplayName.ifBlank { schoolInfo.first },
                        schoolName = schoolInfo.second,
                    ),
                )
            } else {
                // Legacy admin record without schoolId yet -> prompt School Registration form once.
                Result.success(
                    SessionAccess(
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        role = KidzoRole.ADMIN,
                        schoolId = "",
                    ),
                )
            }
        } else {
            val userSnap = try {
                db.collection("users").document(uid).get().await()
            } catch (e: FirebaseFirestoreException) {
                if (auth.currentUser?.uid != uid) throw CancellationException("Session ended.")
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    runCatching { auth.currentUser?.getIdToken(true)?.await() }
                    if (auth.currentUser?.uid != uid) throw CancellationException("Session ended.")
                    db.collection("users").document(uid).get().await()
                } else {
                    throw e
                }
            }
            if (!userSnap.exists()) {
                val claimedAccess = if (currentUser.isEmailVerified && email.isNotBlank()) {
                    tryClaimPendingInvite(
                        uid = uid,
                        normalizedEmail = email,
                        fallbackDisplayName = displayName,
                    )
                } else {
                    null
                }
                Result.success(
                    claimedAccess ?: SessionAccess(
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        role = KidzoRole.UNPROVISIONED,
                    ),
                )
            } else {
                val profile = userSnap.toObject(
                    UserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val role = KidzoRole.fromWire(profile?.role)
                val schoolId = profile?.schoolId.orEmpty().trim()
                val storedSchoolDisplay = profile?.schoolDisplayName.orEmpty().trim()
                val schoolInfo = if (schoolId.isNotBlank() && storedSchoolDisplay.isBlank()) {
                    fetchSchoolInfo(schoolId)
                } else {
                    storedSchoolDisplay to ""
                }
                Result.success(
                    SessionAccess(
                        uid = uid,
                        email = email,
                        displayName = profile?.displayName?.ifBlank { displayName } ?: displayName,
                        role = role,
                        assignedBusId = profile?.assignedBusId.orEmpty(),
                        schoolId = schoolId,
                        schoolDisplayName = storedSchoolDisplay.ifBlank { schoolInfo.first },
                        schoolName = schoolInfo.second,
                    ),
                )
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (auth.currentUser?.uid != uid) {
            throw CancellationException("Session ended.")
        }
        handleFirestoreError(e, OperationType.GET, "users/$uid")
        Result.failure(e)
    }

    private suspend fun fetchSchoolInfo(schoolId: String): Pair<String, String> {
        if (schoolId.isBlank()) return "" to ""
        return runCatching {
            val snap = db.collection("schools").document(schoolId).get().await()
            val display = snap.getString("appDisplayName").orEmpty().trim()
            val fullName = snap.getString("schoolName").orEmpty().trim()
            display to fullName
        }.getOrDefault("" to "")
    }

    /**
     * Calls the server-side registerSchool Cloud Function to register a new school (or migrate
     * legacy data non-destructively for the bootstrap admin), then refreshes the Auth ID token
     * so custom claims ({ role: "admin", schoolId }) are immediately active.
     */
    suspend fun registerSchool(
        schoolName: String,
        appDisplayName: String,
        area: String,
        address: String,
        adminName: String,
        phone: String,
    ): Result<SchoolRegistrationResult> = try {
        requireUserId()
        val fn = functions ?: return Result.failure(
            IllegalStateException("Cloud Functions are not available right now. Please deploy functions and try again."),
        )
        val payload = hashMapOf<String, Any>(
            "schoolName" to schoolName.trim(),
            "appDisplayName" to appDisplayName.trim(),
            "area" to area.trim(),
            "address" to address.trim(),
            "adminName" to adminName.trim(),
            "phone" to phone.trim(),
        )
        val response = fn.getHttpsCallable("registerSchool").call(payload).await()
        val map = response.getData() as? Map<*, *>
            ?: return Result.failure(IllegalStateException("Unexpected server response while registering school."))

        val schoolId = (map["schoolId"] as? String).orEmpty().trim()
        if (schoolId.isBlank()) {
            return Result.failure(IllegalStateException("Server did not return a valid school ID."))
        }
        val returnedSchoolName = (map["schoolName"] as? String).orEmpty().ifBlank { schoolName.trim() }
        val returnedDisplayName = (map["appDisplayName"] as? String).orEmpty().ifBlank { appDisplayName.trim() }
        val migratedCount = (map["migratedCount"] as? Number)?.toInt() ?: 0
        val alreadyRegistered = map["alreadyRegistered"] as? Boolean ?: false

        // Refresh ID token immediately so new custom claims { role: "admin", schoolId } apply.
        runCatching { auth.currentUser?.getIdToken(true)?.await() }

        Result.success(
            SchoolRegistrationResult(
                schoolId = schoolId,
                schoolName = returnedSchoolName,
                appDisplayName = returnedDisplayName,
                migratedCount = migratedCount,
                alreadyRegistered = alreadyRegistered,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFunctionsException) {
        val message = when (e.code) {
            FirebaseFunctionsException.Code.NOT_FOUND ->
                "School registration service is not deployed yet. Please deploy Cloud Functions."
            else -> e.message ?: "Could not register school. Please try again."
        }
        Result.failure(IllegalStateException(message, e))
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "functions/registerSchool")
        Result.failure(e)
    }

    /**
     * Looks up a pending invite matching the caller's verified email (ignoring case and spaces)
     * and atomically activates /users/{uid}, /drivers/{uid} or /parents/{uid}, and marks the
     * invite claimed. Enforced 1:1 in firestore.rules including schoolId parity.
     */
    private suspend fun tryClaimPendingInvite(
        uid: String,
        normalizedEmail: String,
        fallbackDisplayName: String,
    ): SessionAccess? {
        val inviteSnap = findPendingInviteForEmail(normalizedEmail) ?: return null
        val invite = inviteSnap.toObject(
            AccountInviteDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ) ?: return null

        val inviteEmailNormalized = invite.email.trim().lowercase()
        val role = KidzoRole.fromWire(invite.role)
        val schoolId = invite.schoolId.trim()
        val schoolDisplayName = invite.schoolDisplayName.trim()
        if (
            invite.status != "pending" ||
            inviteEmailNormalized != normalizedEmail ||
            schoolId.isBlank() ||
            (role != KidzoRole.DRIVER && role != KidzoRole.PARENT)
        ) {
            return null
        }

        val inviteId = inviteSnap.id
        val userName = invite.name.ifBlank { fallbackDisplayName }
        val userPayload = mutableMapOf<String, Any>(
            "schoolId" to schoolId,
            "schoolDisplayName" to schoolDisplayName,
            "userId" to uid,
            "email" to normalizedEmail,
            "displayName" to userName,
            "role" to role.wireValue,
            "inviteId" to inviteId,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (role == KidzoRole.DRIVER) {
            if (invite.busId.isBlank()) return null
            userPayload["assignedBusId"] = invite.busId
        }

        val batch = db.batch()
        batch.set(db.collection("users").document(uid), userPayload)
        if (role == KidzoRole.DRIVER) {
            batch.set(
                db.collection("drivers").document(uid),
                mapOf(
                    "schoolId" to schoolId,
                    "driverUid" to uid,
                    "name" to invite.name,
                    "phone" to invite.phone,
                    "email" to normalizedEmail,
                    "loginId" to invite.loginId,
                    "busId" to invite.busId,
                    "busName" to invite.busName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        } else {
            batch.set(
                db.collection("parents").document(uid),
                mapOf(
                    "schoolId" to schoolId,
                    "parentUid" to uid,
                    "name" to invite.name,
                    "phone" to invite.phone,
                    "email" to normalizedEmail,
                    "loginId" to invite.loginId,
                    "address" to invite.address,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.update(
            db.collection("accountInvites").document(inviteId),
            mapOf(
                "status" to "claimed",
                "claimedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.commit().await()

        // Best-effort bind to the assigned bus in driverBuses ONLY if it is currently unassigned.
        if (role == KidzoRole.DRIVER && invite.busId.isNotBlank()) {
            runCatching {
                db.collection("driverBuses").document(invite.busId).update(
                    mapOf(
                        "driverUid" to uid,
                        "driverName" to invite.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }

        val finalDisplayName = if (schoolDisplayName.isNotBlank()) {
            schoolDisplayName
        } else {
            fetchSchoolInfo(schoolId).first
        }

        return SessionAccess(
            uid = uid,
            email = normalizedEmail,
            displayName = userName,
            role = role,
            assignedBusId = if (role == KidzoRole.DRIVER) invite.busId else "",
            schoolId = schoolId,
            schoolDisplayName = finalDisplayName,
        )
    }

    private suspend fun findPendingInviteForEmail(normalizedEmail: String): DocumentSnapshot? {
        // Primary lookup: normalized email query handles school-scoped SHA-256 IDs & custom IDs.
        val querySnap = runCatching {
            db.collection("accountInvites")
                .whereEqualTo("email", normalizedEmail)
                .whereEqualTo("status", "pending")
                .limit(1)
                .get()
                .await()
        }.getOrNull()
        val queried = querySnap?.documents?.firstOrNull()
        if (queried != null) return queried

        // Fallback lookup: legacy deterministic SHA-256(email) doc ID.
        val hashedId = inviteDocIdForEmail(normalizedEmail)
        val directSnap = runCatching {
            db.collection("accountInvites").document(hashedId).get().await()
        }.getOrNull()
        if (directSnap != null && directSnap.exists()) {
            val status = directSnap.getString("status")
            val storedEmail = directSnap.getString("email").orEmpty().trim().lowercase()
            if (status == "pending" && storedEmail == normalizedEmail) {
                return directSnap
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // School- & role-scoped real-time snapshot streams (1:1 aligned with firestore.rules)
    // -------------------------------------------------------------------------

    fun observeBuses(access: SessionAccess): Flow<List<BusDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.ADMIN -> db.collection("buses")
                .whereEqualTo("schoolId", access.schoolId)
            KidzoRole.PARENT -> db.collection("buses")
                .whereEqualTo("schoolId", access.schoolId)
                .whereArrayContains("parentUids", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { it.toObjects(BusDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "buses") }
    }

    fun observeDriverBuses(access: SessionAccess): Flow<List<DriverBusDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.DRIVER -> db.collection("driverBuses")
                .whereEqualTo("schoolId", access.schoolId)
                .whereEqualTo("driverUid", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { it.toObjects(DriverBusDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "driverBuses") }
    }

    fun observeDrivers(access: SessionAccess): Flow<List<DriverDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.ADMIN -> db.collection("drivers")
                .whereEqualTo("schoolId", access.schoolId)
            KidzoRole.DRIVER -> db.collection("drivers")
                .whereEqualTo("schoolId", access.schoolId)
                .whereEqualTo("driverUid", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { it.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "drivers") }
    }

    fun observeParents(access: SessionAccess): Flow<List<ParentDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.ADMIN -> db.collection("parents")
                .whereEqualTo("schoolId", access.schoolId)
            KidzoRole.PARENT -> db.collection("parents")
                .whereEqualTo("schoolId", access.schoolId)
                .whereEqualTo("parentUid", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { it.toObjects(ParentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "parents") }
    }

    fun observeStudents(access: SessionAccess): Flow<List<StudentDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.ADMIN -> db.collection("students")
                .whereEqualTo("schoolId", access.schoolId)
            KidzoRole.PARENT -> db.collection("students")
                .whereEqualTo("schoolId", access.schoolId)
                .whereEqualTo("parentUid", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { it.toObjects(StudentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "students") }
    }

    fun observeDriverRoster(access: SessionAccess): Flow<List<DriverRosterDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.DRIVER -> db.collection("driverRoster")
                .whereEqualTo("schoolId", access.schoolId)
                .whereEqualTo("driverUid", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { it.toObjects(DriverRosterDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "driverRoster") }
    }

    fun observeNotifications(access: SessionAccess): Flow<List<NotificationDoc>> {
        if (access.schoolId.isBlank()) return flowOf(emptyList())
        val query = when (access.role) {
            KidzoRole.ADMIN -> db.collection("notifications")
                .whereEqualTo("schoolId", access.schoolId)
                .whereIn("type", listOf("boarded", "sos", "info"))
            KidzoRole.PARENT -> db.collection("notifications")
                .whereEqualTo("schoolId", access.schoolId)
                .whereEqualTo("parentUid", access.uid)
            else -> return flowOf(emptyList())
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(NotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error -> logFlowError(access.uid, error, "notifications") }
    }

    fun observeAccountInvites(access: SessionAccess): Flow<List<AccountInviteDoc>> {
        if (access.role != KidzoRole.ADMIN || access.schoolId.isBlank()) return flowOf(emptyList())
        return db.collection("accountInvites")
            .whereEqualTo("schoolId", access.schoolId)
            .snapshots()
            .map { it.toObjects(AccountInviteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error -> logFlowError(access.uid, error, "accountInvites") }
    }

    private fun logFlowError(uid: String, error: Throwable, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: (error as? Exception)
        if (root != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(root, OperationType.LIST, path)
        }
        throw error
    }

    // -------------------------------------------------------------------------
    // Admin Mutations (keep split driver projections atomically synced)
    // -------------------------------------------------------------------------

    private fun defaultBusPayload(schoolId: String, name: String): Map<String, Any> = mapOf(
        "schoolId" to schoolId,
        "name" to name.trim().ifBlank { "Bus" }.take(60),
        "routeLabel" to "School route: start to school",
        "driverUid" to "",
        "driverName" to "Unassigned",
        "driverPhone" to "",
        "parentUids" to emptyList<String>(),
        "progressPercent" to 0L,
        "playing" to true,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun driverBusPayloadFrom(schoolId: String, busSnap: DocumentSnapshot?, fallbackName: String): Map<String, Any> {
        val safeName = (busSnap?.getString("name") ?: fallbackName).trim().ifBlank { fallbackName }.take(60)
        val safeRoute = (busSnap?.getString("routeLabel") ?: "School route: start to school")
            .trim()
            .ifBlank { "School route: start to school" }
            .take(160)
        val safeDriverUid = busSnap?.getString("driverUid").orEmpty().take(128)
        val safeDriverName = (busSnap?.getString("driverName") ?: "Unassigned").take(100)
        val safeProgress = (busSnap?.getLong("progressPercent") ?: 0L).coerceIn(0L, 100L)
        val safePlaying = busSnap?.getBoolean("playing") ?: true
        return mapOf(
            "schoolId" to schoolId,
            "name" to safeName,
            "routeLabel" to safeRoute,
            "driverUid" to safeDriverUid,
            "driverName" to safeDriverName,
            "progressPercent" to safeProgress,
            "playing" to safePlaying,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
    }

    fun defaultBusId(schoolId: String, slot: Int): String =
        if (schoolId == LEGACY_PRIMARY_SCHOOL_ID) {
            if (slot == 2) BUS_2_ID else BUS_1_ID
        } else {
            "${schoolId}_bus_${if (slot == 2) 2 else 1}"
        }

    suspend fun ensureDefaultBuses(access: SessionAccess): Result<Unit> = try {
        requireUserId()
        val schoolId = access.schoolId.trim()
        require(schoolId.isNotEmpty()) { "School ID is required." }

        val batch = db.batch()
        var hasWrites = false
        listOf(
            defaultBusId(schoolId, 1) to "Bus 1",
            defaultBusId(schoolId, 2) to "Bus 2",
        ).forEach { (id, name) ->
            val busRef = db.collection("buses").document(id)
            val driverBusRef = db.collection("driverBuses").document(id)
            val busSnap = busRef.get().await()
            val driverBusSnap = driverBusRef.get().await()
            if (!busSnap.exists()) {
                batch.set(busRef, defaultBusPayload(schoolId, name))
                hasWrites = true
            }
            if (!driverBusSnap.exists()) {
                batch.set(driverBusRef, driverBusPayloadFrom(schoolId, busSnap.takeIf { it.exists() }, name))
                hasWrites = true
            }
        }
        if (hasWrites) {
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "buses")
        Result.failure(e)
    }

    suspend fun provisionDriverAccount(
        access: SessionAccess,
        name: String,
        phone: String,
        email: String,
        loginId: String,
        busId: String,
        busName: String,
    ): Result<ProvisionedAccountResult> {
        val normalizedEmail = email.trim().lowercase()
        val payload = hashMapOf<String, Any>(
            "role" to "driver",
            "name" to name.trim(),
            "phone" to phone.trim(),
            "email" to normalizedEmail,
            "loginId" to loginId.trim(),
            "busId" to busId,
            "busName" to busName,
        )
        return invokeProvisionFunctionOrInvite(
            role = "driver",
            normalizedEmail = normalizedEmail,
            payload = payload,
            fallbackInvite = {
                createDriverInvite(access, name, phone, normalizedEmail, loginId, busId, busName)
            },
        )
    }

    suspend fun provisionParentAccount(
        access: SessionAccess,
        name: String,
        phone: String,
        email: String,
        loginId: String,
        address: String,
    ): Result<ProvisionedAccountResult> {
        val normalizedEmail = email.trim().lowercase()
        val payload = hashMapOf<String, Any>(
            "role" to "parent",
            "name" to name.trim(),
            "phone" to phone.trim(),
            "email" to normalizedEmail,
            "loginId" to loginId.trim(),
            "address" to address.trim(),
        )
        return invokeProvisionFunctionOrInvite(
            role = "parent",
            normalizedEmail = normalizedEmail,
            payload = payload,
            fallbackInvite = {
                createParentInvite(access, name, phone, normalizedEmail, loginId, address)
            },
        )
    }

    private suspend fun invokeProvisionFunctionOrInvite(
        role: String,
        normalizedEmail: String,
        payload: Map<String, Any>,
        fallbackInvite: suspend () -> Result<String>,
    ): Result<ProvisionedAccountResult> = try {
        requireUserId()
        val fn = functions ?: return fallbackInvite().map { inviteId ->
            ProvisionedAccountResult(
                id = inviteId,
                email = normalizedEmail,
                role = role,
                provisionedOnServer = false,
                statusNote = "Saved on the server. They can sign in with Google using this email.",
            )
        }
        val response = fn.getHttpsCallable("provisionUserAccount").call(payload).await()
        val map = response.getData() as? Map<*, *>
        val uid = map?.get("uid") as? String ?: ""
        Result.success(
            ProvisionedAccountResult(
                id = uid,
                email = normalizedEmail,
                role = role,
                provisionedOnServer = true,
                statusNote = "Account ready. They can sign in with Google using this email. You stayed signed in as Admin.",
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFunctionsException) {
        val code = e.code
        if (code == FirebaseFunctionsException.Code.NOT_FOUND || code == FirebaseFunctionsException.Code.UNAVAILABLE) {
            fallbackInvite().map { inviteId ->
                ProvisionedAccountResult(
                    id = inviteId,
                    email = normalizedEmail,
                    role = role,
                    provisionedOnServer = false,
                    statusNote = "Saved on the server. They can sign in with Google using this email.",
                )
            }
        } else {
            Result.failure(e)
        }
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "functions/provisionUserAccount")
        Result.failure(e)
    }

    suspend fun createDriverInvite(
        access: SessionAccess,
        name: String,
        phone: String,
        email: String,
        loginId: String,
        busId: String,
        busName: String,
    ): Result<String> = try {
        val uid = requireUserId()
        val schoolId = access.schoolId.trim()
        require(schoolId.isNotEmpty()) { "School ID is required." }
        val normalizedEmail = email.trim().lowercase()
        val inviteId = inviteDocIdForSchoolEmail(schoolId, normalizedEmail)
        val payload = mapOf(
            "schoolId" to schoolId,
            "schoolDisplayName" to access.schoolDisplayName,
            "email" to normalizedEmail,
            "role" to "driver",
            "name" to name.trim(),
            "phone" to phone.trim(),
            "loginId" to loginId.trim(),
            "busId" to busId,
            "busName" to busName,
            "status" to "pending",
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("accountInvites").document(inviteId).set(payload).await()
        Result.success(inviteId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "accountInvites")
        Result.failure(e)
    }

    suspend fun createParentInvite(
        access: SessionAccess,
        name: String,
        phone: String,
        email: String,
        loginId: String,
        address: String,
    ): Result<String> = try {
        val uid = requireUserId()
        val schoolId = access.schoolId.trim()
        require(schoolId.isNotEmpty()) { "School ID is required." }
        val normalizedEmail = email.trim().lowercase()
        val inviteId = inviteDocIdForSchoolEmail(schoolId, normalizedEmail)
        val payload = mapOf(
            "schoolId" to schoolId,
            "schoolDisplayName" to access.schoolDisplayName,
            "email" to normalizedEmail,
            "role" to "parent",
            "name" to name.trim(),
            "phone" to phone.trim(),
            "loginId" to loginId.trim(),
            "address" to address.trim(),
            "status" to "pending",
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("accountInvites").document(inviteId).set(payload).await()
        Result.success(inviteId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "accountInvites")
        Result.failure(e)
    }

    suspend fun deleteAccountInvite(inviteId: String): Result<Unit> = try {
        requireUserId()
        db.collection("accountInvites").document(inviteId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "accountInvites/$inviteId")
        Result.failure(e)
    }

    suspend fun deleteDriver(driverId: String): Result<Unit> = try {
        requireUserId()
        db.collection("drivers").document(driverId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "drivers/$driverId")
        Result.failure(e)
    }

    suspend fun deleteParent(parentId: String): Result<Unit> = try {
        requireUserId()
        db.collection("parents").document(parentId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "parents/$parentId")
        Result.failure(e)
    }

    /**
     * Atomically writes /students/{id} (Admin+Parent) and /driverRoster/{id}
     * (Driver-safe projection with ZERO parent PII), scoped to schoolId.
     */
    suspend fun addStudent(
        schoolId: String,
        name: String,
        studentClass: String,
        parentUid: String,
        parentName: String,
        stopName: String,
        busId: String,
        busName: String,
        driverUid: String,
    ): Result<String> = try {
        requireUserId()
        val safeSchoolId = schoolId.trim()
        val safeName = name.trim()
        val safeClass = studentClass.trim()
        val safeParentName = parentName.trim()
        val safeStopName = stopName.trim()
        val safeBusId = busId.trim()
        val safeBusName = busName.trim()
        val safeParentUid = parentUid.trim().ifBlank { "unassigned_parent" }
        val safeDriverUid = driverUid.trim().ifBlank { "unassigned_driver" }

        require(safeSchoolId.isNotEmpty()) { "School ID is required." }
        require(safeName.isNotEmpty() && safeName.length <= 100) { "Student name must be 1 to 100 characters." }
        require(safeClass.isNotEmpty() && safeClass.length <= 40) { "Class must be 1 to 40 characters." }
        require(safeParentName.isNotEmpty() && safeParentName.length <= 100) { "Parent name must be 1 to 100 characters." }
        require(safeStopName.isNotEmpty() && safeStopName.length <= 120) { "Stop must be 1 to 120 characters." }
        require(safeBusId.isNotEmpty() && safeBusId.length <= 64) { "Invalid bus selected." }
        require(safeBusName.isNotEmpty() && safeBusName.length <= 60) { "Bus name must be 1 to 60 characters." }
        require(safeParentUid.length <= 128 && safeDriverUid.length <= 128) { "Invalid account ID." }

        val qrId = generateStudentQrId()
        val studentId = db.collection("students").document().id
        val busRef = db.collection("buses").document(safeBusId)
        val driverBusRef = db.collection("driverBuses").document(safeBusId)
        val busSnap = busRef.get().await()
        val driverBusSnap = driverBusRef.get().await()

        val batch = db.batch()
        if (!busSnap.exists()) {
            batch.set(busRef, defaultBusPayload(safeSchoolId, safeBusName))
        }
        if (!driverBusSnap.exists()) {
            batch.set(driverBusRef, driverBusPayloadFrom(safeSchoolId, busSnap.takeIf { it.exists() }, safeBusName))
        }
        batch.set(
            db.collection("students").document(studentId),
            mapOf(
                "schoolId" to safeSchoolId,
                "qrId" to qrId,
                "name" to safeName,
                "studentClass" to safeClass,
                "parentUid" to safeParentUid,
                "parentName" to safeParentName,
                "stopName" to safeStopName,
                "busId" to safeBusId,
                "busName" to safeBusName,
                "driverUid" to safeDriverUid,
                "boarded" to false,
                "photoConsent" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.set(
            db.collection("driverRoster").document(studentId),
            mapOf(
                "schoolId" to safeSchoolId,
                "qrId" to qrId,
                "name" to safeName,
                "stopName" to safeStopName,
                "busId" to safeBusId,
                "busName" to safeBusName,
                "driverUid" to safeDriverUid,
                "boarded" to false,
                "photoConsent" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.commit().await()

        if (safeParentUid != "unassigned_parent") {
            runCatching {
                busRef.update(
                    mapOf(
                        "parentUids" to FieldValue.arrayUnion(safeParentUid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }
        Result.success(qrId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "students")
        Result.failure(e)
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        batch.delete(db.collection("students").document(studentId))
        batch.delete(db.collection("driverRoster").document(studentId))
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "students/$studentId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Driver Mutations (driverRoster + driverEvents ONLY — zero parent PII!)
    // -------------------------------------------------------------------------

    suspend fun recordDriverTripAction(
        student: DriverRosterDoc,
        isPickup: Boolean,
        tripPeriodWire: String,
        dateKey: String,
    ): Result<String> = try {
        val uid = requireUserId()
        val schoolId = student.schoolId.trim()
        require(schoolId.isNotEmpty()) { "Missing school assignment for this student." }
        val safeTripPeriod = if (tripPeriodWire == "evening") "evening" else "morning"
        val type = if (isPickup) "picked_up" else "dropped"
        val title = if (isPickup) "Picked Up" else "Dropped"
        val stop = student.stopName.trim()
        val homeLocation = if (stop.isNotBlank()) "Home ($stop)" else "Home"
        val location = when {
            safeTripPeriod == "morning" && isPickup -> homeLocation
            safeTripPeriod == "morning" && !isPickup -> "School"
            safeTripPeriod == "evening" && isPickup -> "School"
            else -> homeLocation
        }.take(120)

        val message = when {
            safeTripPeriod == "morning" && isPickup ->
                "${student.name} was picked up from home and is on the bus."
            safeTripPeriod == "morning" && !isPickup ->
                "${student.name} was dropped at school."
            safeTripPeriod == "evening" && isPickup ->
                "${student.name} was picked up from school and is on the bus."
            else ->
                "${student.name} was dropped at home."
        }.take(400)

        val eventId = "evt_${dateKey}_${student.studentId}_${safeTripPeriod}_$type"
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(128)

        db.collection("driverEvents").document(eventId).set(
            mapOf(
                "schoolId" to schoolId,
                "title" to title,
                "message" to message,
                "busId" to student.busId,
                "busName" to student.busName,
                "type" to type,
                "studentId" to student.studentId,
                "location" to location,
                "tripPeriod" to safeTripPeriod,
                "dateKey" to dateKey,
                "driverUid" to student.driverUid,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()

        db.collection("driverRoster").document(student.studentId).update(
            mapOf(
                "boarded" to isPickup,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()

        Result.success(message)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "driverRoster/${student.studentId}")
        Result.failure(e)
    }

    suspend fun setRosterStudentBoarded(student: DriverRosterDoc, boarded: Boolean): Result<Unit> {
        val dateKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        return recordDriverTripAction(
            student = student,
            isPickup = boarded,
            tripPeriodWire = "morning",
            dateKey = dateKey,
        ).map { }
    }

    suspend fun logDriverSosDemoAlert(bus: DriverBusDoc): Result<Unit> = try {
        val uid = requireUserId()
        val schoolId = bus.schoolId.trim()
        require(schoolId.isNotEmpty()) { "Missing school assignment for this bus." }
        db.collection("driverEvents").document().set(
            mapOf(
                "schoolId" to schoolId,
                "title" to "SOS pressed (demo)",
                "message" to "SOS pressed on ${bus.name} (demo — in an emergency, call 112).",
                "busId" to bus.busId,
                "busName" to bus.name,
                "type" to "sos",
                "driverUid" to bus.driverUid.ifBlank { uid },
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "driverEvents")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Parent Photo Consent (atomically syncs /students & /driverRoster)
    // -------------------------------------------------------------------------

    suspend fun updateParentPhotoConsent(student: StudentDoc, consentGranted: Boolean): Result<Unit> = try {
        requireUserId()
        val studentUpdates = mutableMapOf<String, Any>(
            "photoConsent" to consentGranted,
            "photoConsentUpdatedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val rosterUpdates = mutableMapOf<String, Any>(
            "photoConsent" to consentGranted,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!consentGranted) {
            studentUpdates["photoUrl"] = ""
            rosterUpdates["photoUrl"] = ""
        }
        val batch = db.batch()
        batch.update(db.collection("students").document(student.studentId), studentUpdates)
        batch.update(db.collection("driverRoster").document(student.studentId), rosterUpdates)
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "students/${student.studentId}")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Parent-only FCM device tokens (/fcmTokens/{uid}/devices/{hash})
    // -------------------------------------------------------------------------

    suspend fun registerParentFcmToken(uid: String, token: String): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Active user changed." }
        val safeToken = token.trim()
        require(safeToken.length in 20..4096) { "Invalid push notification token." }
        val deviceId = KidzoNotificationHelper.tokenDocId(safeToken)
        db.collection("fcmTokens")
            .document(uid)
            .collection("devices")
            .document(deviceId)
            .set(
                mapOf(
                    "userId" to uid,
                    "token" to safeToken,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "fcmTokens/$uid/devices")
        Result.failure(e)
    }

    suspend fun unregisterParentFcmToken(uid: String, token: String): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Active user changed." }
        val safeToken = token.trim()
        if (safeToken.isEmpty()) return Result.success(Unit)
        val deviceId = KidzoNotificationHelper.tokenDocId(safeToken)
        db.collection("fcmTokens")
            .document(uid)
            .collection("devices")
            .document(deviceId)
            .delete()
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "fcmTokens/$uid/devices")
        Result.failure(e)
    }

    fun generateStudentQrId(): String {
        val bytes = ByteArray(12)
        secureRandom.nextBytes(bytes)
        return "KZ-" + bytes.joinToString("") { "%02x".format(it) }
    }

    private fun inviteDocIdForEmail(email: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(email.trim().lowercase().toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun inviteDocIdForSchoolEmail(schoolId: String, email: String): String {
        val input = "${schoolId.trim()}:${email.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
