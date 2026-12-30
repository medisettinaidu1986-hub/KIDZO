package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountInviteDoc
import com.example.data.BUS_1_ID
import com.example.data.BUS_2_ID
import com.example.data.BusDoc
import com.example.data.DriverBusDoc
import com.example.data.DriverDoc
import com.example.data.DriverRosterDoc
import com.example.data.FirestoreKidzoRepository
import com.example.data.KidzoPreferences
import com.example.data.KidzoRole
import com.example.data.NotificationDoc
import com.example.data.ParentDoc
import com.example.data.SessionAccess
import com.example.data.StudentDoc
import com.example.util.QrUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TripPeriod(val wireValue: String, val label: String) {
    MORNING("morning", "Morning"),
    EVENING("evening", "Evening"),
}

enum class LoginEntryMode {
    ADMIN_ONLY,
    DRIVER_OR_PARENT,
}

enum class AppPortal(val label: String) {
    HUB("Kidzo"),
    ADMIN("Kidzo Admin"),
    DRIVER("Driver"),
    PARENT("Parent"),
}

enum class AdminTab(val label: String) {
    BUSES("Buses"),
    DRIVERS("Drivers"),
    PARENTS("Parents"),
    STUDENTS("Students & QR"),
    SCAN("Scan"),
    MAP("Map"),
}

enum class DriverTab(val number: Int, val label: String) {
    ROUTE_MAP(1, "Route Map"),
    SCANNER(2, "Student Photo Scanner"),
    SOS(3, "SOS"),
    STUDENTS(4, "Number Of Students"),
}

enum class ParentTab(val number: Int, val label: String) {
    BUSES(1, "Buses On The Route"),
    DRIVERS(2, "Driver Names"),
    SCANNER(3, "Scanner"),
    GPS(4, "GPS"),
    NOTIFICATIONS(5, "Notifications"),
}

data class InviteBanner(
    val personName: String,
    val roleLabel: String,
    val email: String,
    val loginId: String,
    val statusNote: String? = null,
)

sealed interface ScanResultState {
    data object Idle : ScanResultState
    data object Scanning : ScanResultState
    data class AdminMatch(val student: StudentDoc) : ScanResultState
    data class DriverMatch(val student: DriverRosterDoc) : ScanResultState
    data class ParentMatch(val student: StudentDoc) : ScanResultState
    data class NoMatch(val message: String, val decodedCode: String? = null) : ScanResultState
    data class Error(val message: String) : ScanResultState
}

data class KidzoUiState(
    val isResolvingRole: Boolean = true,
    val roleError: String? = null,
    val accessDeniedMessage: String? = null,
    val access: SessionAccess? = null,
    val needsSchoolRegistration: Boolean = false,
    val isRegisteringSchool: Boolean = false,
    val schoolRegistrationError: String? = null,
    val pendingRegistrationEmail: String = "",
    val pendingRegistrationDisplayName: String = "",
    val currentPortal: AppPortal = AppPortal.HUB,
    val showOnboarding: Boolean = false,
    val onboardingIndex: Int = 0,
    val adminTab: AdminTab = AdminTab.BUSES,
    val driverTab: DriverTab = DriverTab.ROUTE_MAP,
    val parentTab: ParentTab = ParentTab.BUSES,
    val buses: List<BusDoc> = emptyList(),
    val driverBuses: List<DriverBusDoc> = emptyList(),
    val drivers: List<DriverDoc> = emptyList(),
    val parents: List<ParentDoc> = emptyList(),
    val students: List<StudentDoc> = emptyList(),
    val driverRoster: List<DriverRosterDoc> = emptyList(),
    val notifications: List<NotificationDoc> = emptyList(),
    val invites: List<AccountInviteDoc> = emptyList(),
    val adminInviteBanner: InviteBanner? = null,
    val adminScanState: ScanResultState = ScanResultState.Idle,
    val driverScanState: ScanResultState = ScanResultState.Idle,
    val parentScanState: ScanResultState = ScanResultState.Idle,
    val driverSosMessage: String? = null,
    val tripPeriod: TripPeriod = TripPeriod.MORNING,
    val completedTripActions: Set<String> = emptySet(),
    val isTripActionInFlight: Boolean = false,
    val mapPlaying: Boolean = true,
    val statusToast: String? = null,
)

class KidzoViewModel(
    private val repository: FirestoreKidzoRepository,
    private val preferences: KidzoPreferences,
    private val currentUserId: String,
    private val entryMode: LoginEntryMode = LoginEntryMode.ADMIN_ONLY,
) : ViewModel() {

    private val _uiState = MutableStateFlow(KidzoUiState())
    val uiState: StateFlow<KidzoUiState> = _uiState.asStateFlow()

    private val streamJobs = mutableListOf<Job>()
    private var lastRegisteredFcmToken: String? = null
    private var fcmTokenUnavailable: Boolean = false
    private var fcmSyncInFlight: Boolean = false

    init {
        viewModelScope.launch {
            preferences.onboardingCompleted.collect { completed ->
                _uiState.update { state ->
                    if (!completed && state.access?.role == KidzoRole.ADMIN) {
                        state.copy(showOnboarding = true)
                    } else {
                        state
                    }
                }
            }
        }
        viewModelScope.launch {
            preferences.completedTripActions.collect { saved ->
                val todayPrefix = "${todayDateKey()}|"
                _uiState.update { state ->
                    state.copy(completedTripActions = saved.filter { it.startsWith(todayPrefix) }.toSet())
                }
            }
        }
        loadSessionAccess()
    }

    fun loadSessionAccess() {
        cancelStreams()
        _uiState.update {
            it.copy(
                isResolvingRole = true,
                roleError = null,
                accessDeniedMessage = null,
                schoolRegistrationError = null,
            )
        }
        viewModelScope.launch {
            val result = repository.resolveSessionAccess(currentUserId)
            result.fold(
                onSuccess = { access ->
                    val displayEmail = access.email.ifBlank { "this account" }
                    val adminNeedsRegistration = entryMode == LoginEntryMode.ADMIN_ONLY && (
                        access.role == KidzoRole.UNPROVISIONED ||
                            (access.role == KidzoRole.ADMIN && access.schoolId.isBlank())
                        )
                    if (adminNeedsRegistration) {
                        _uiState.update {
                            it.copy(
                                isResolvingRole = false,
                                access = null,
                                needsSchoolRegistration = true,
                                pendingRegistrationEmail = access.email,
                                pendingRegistrationDisplayName = if (access.displayName != access.email) access.displayName else "",
                                schoolRegistrationError = null,
                            )
                        }
                        return@fold
                    }

                    if (access.role == KidzoRole.UNPROVISIONED) {
                        _uiState.update {
                            it.copy(
                                isResolvingRole = false,
                                access = null,
                                needsSchoolRegistration = false,
                                accessDeniedMessage = "This account is not registered. Please contact your school admin.",
                            )
                        }
                        return@fold
                    }
                    when (entryMode) {
                        LoginEntryMode.ADMIN_ONLY -> if (access.role != KidzoRole.ADMIN) {
                            _uiState.update {
                                it.copy(
                                    isResolvingRole = false,
                                    access = null,
                                    needsSchoolRegistration = false,
                                    accessDeniedMessage = "Access denied for $displayEmail: Admin Login accepts only admin accounts. Use the Driver / Parent login link.",
                                )
                            }
                            return@fold
                        }
                        LoginEntryMode.DRIVER_OR_PARENT -> {
                            if (access.role != KidzoRole.DRIVER && access.role != KidzoRole.PARENT) {
                                _uiState.update {
                                    it.copy(
                                        isResolvingRole = false,
                                        access = null,
                                        needsSchoolRegistration = false,
                                        accessDeniedMessage = "Access denied for $displayEmail: use Admin Login for admin accounts.",
                                    )
                                }
                                return@fold
                            }
                            if (access.schoolId.isBlank()) {
                                _uiState.update {
                                    it.copy(
                                        isResolvingRole = false,
                                        access = null,
                                        needsSchoolRegistration = false,
                                        accessDeniedMessage = "Your account is not assigned to a school yet. Please contact your school admin.",
                                    )
                                }
                                return@fold
                            }
                        }
                    }

                    val initialPortal = when (access.role) {
                        KidzoRole.ADMIN -> AppPortal.HUB
                        KidzoRole.DRIVER -> AppPortal.DRIVER
                        KidzoRole.PARENT -> AppPortal.PARENT
                        KidzoRole.UNPROVISIONED -> AppPortal.HUB
                    }
                    _uiState.update {
                        it.copy(
                            isResolvingRole = false,
                            needsSchoolRegistration = false,
                            isRegisteringSchool = false,
                            schoolRegistrationError = null,
                            access = access,
                            currentPortal = initialPortal,
                        )
                    }
                    attachScopedStreams(access)
                    if (access.role == KidzoRole.PARENT) {
                        syncParentFcmToken()
                    }
                    if (access.role == KidzoRole.ADMIN && access.schoolId.isNotBlank()) {
                        repository.ensureDefaultBuses(access).onFailure { err ->
                            Log.w(TAG, "Failed to initialize default buses", err)
                            _uiState.update {
                                it.copy(statusToast = "Could not initialize buses: ${err.localizedMessage ?: "permission denied"}")
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isResolvingRole = false,
                            roleError = err.localizedMessage ?: "Could not verify account access.",
                        )
                    }
                },
            )
        }
    }

    fun submitSchoolRegistration(
        schoolName: String,
        appDisplayName: String,
        area: String,
        address: String,
        adminName: String,
        phone: String,
    ) {
        if (_uiState.value.isRegisteringSchool) return
        _uiState.update {
            it.copy(
                isRegisteringSchool = true,
                schoolRegistrationError = null,
            )
        }
        viewModelScope.launch {
            val result = repository.registerSchool(
                schoolName = schoolName,
                appDisplayName = appDisplayName,
                area = area,
                address = address,
                adminName = adminName,
                phone = phone,
            )
            result.fold(
                onSuccess = { reg ->
                    val toastMsg = if (reg.migratedCount > 0) {
                        "${reg.appDisplayName} registered. Moved ${reg.migratedCount} existing records safely."
                    } else {
                        "${reg.appDisplayName} registered."
                    }
                    _uiState.update {
                        it.copy(
                            isRegisteringSchool = false,
                            needsSchoolRegistration = false,
                            schoolRegistrationError = null,
                            statusToast = toastMsg,
                        )
                    }
                    loadSessionAccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRegisteringSchool = false,
                            schoolRegistrationError = err.message ?: "Could not register school. Please try again.",
                        )
                    }
                },
            )
        }
    }

    private fun attachScopedStreams(access: SessionAccess) {
        cancelStreams()

        when (access.role) {
            KidzoRole.ADMIN -> {
                streamJobs += viewModelScope.launch {
                    repository.observeBuses(access)
                        .catch { handleStreamError("buses", it) }
                        .collect { list -> _uiState.update { it.copy(buses = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeDrivers(access)
                        .catch { handleStreamError("drivers", it) }
                        .collect { list -> _uiState.update { it.copy(drivers = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeParents(access)
                        .catch { handleStreamError("parents", it) }
                        .collect { list -> _uiState.update { it.copy(parents = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeStudents(access)
                        .catch { handleStreamError("students", it) }
                        .collect { list -> _uiState.update { it.copy(students = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeNotifications(access)
                        .catch { handleStreamError("notifications", it) }
                        .collect { list -> _uiState.update { it.copy(notifications = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeAccountInvites(access)
                        .catch { handleStreamError("accountInvites", it) }
                        .collect { list -> _uiState.update { it.copy(invites = list) } }
                }
            }

            KidzoRole.DRIVER -> {
                // Drivers ONLY subscribe to driver-safe split projections (zero parent PII!)
                streamJobs += viewModelScope.launch {
                    repository.observeDriverBuses(access)
                        .catch { handleStreamError("driverBuses", it) }
                        .collect { list -> _uiState.update { it.copy(driverBuses = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeDriverRoster(access)
                        .catch { handleStreamError("driverRoster", it) }
                        .collect { list -> _uiState.update { it.copy(driverRoster = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeDrivers(access)
                        .catch { handleStreamError("drivers", it) }
                        .collect { list -> _uiState.update { it.copy(drivers = list) } }
                }
            }

            KidzoRole.PARENT -> {
                // Parents ONLY subscribe to their own child, child's bus, and own notifications
                streamJobs += viewModelScope.launch {
                    repository.observeBuses(access)
                        .catch { handleStreamError("buses", it) }
                        .collect { list -> _uiState.update { it.copy(buses = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeStudents(access)
                        .catch { handleStreamError("students", it) }
                        .collect { list -> _uiState.update { it.copy(students = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeNotifications(access)
                        .catch { handleStreamError("notifications", it) }
                        .collect { list -> _uiState.update { it.copy(notifications = list) } }
                }
                streamJobs += viewModelScope.launch {
                    repository.observeParents(access)
                        .catch { handleStreamError("parents", it) }
                        .collect { list -> _uiState.update { it.copy(parents = list) } }
                }
            }

            KidzoRole.UNPROVISIONED -> Unit
        }
    }

    private fun handleStreamError(collection: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error on $collection", root)
        _uiState.update {
            it.copy(statusToast = "Unable to load $collection: ${root.message ?: "permission denied"}")
        }
    }

    fun syncParentFcmToken() {
        val access = _uiState.value.access ?: return
        if (access.role != KidzoRole.PARENT) return
        if (fcmTokenUnavailable || fcmSyncInFlight || lastRegisteredFcmToken != null) return
        fcmSyncInFlight = true
        viewModelScope.launch {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                if (token.isNotBlank()) {
                    val result = repository.registerParentFcmToken(currentUserId, token)
                    if (result.isSuccess) {
                        lastRegisteredFcmToken = token
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if (msg.contains("TOO_MANY_REGISTRATIONS", ignoreCase = true)) {
                    fcmTokenUnavailable = true
                    Log.w(TAG, "FCM registration limit reached on this device/emulator; skipping further token retries this session.")
                } else {
                    Log.w(TAG, "Could not register parent FCM token", e)
                }
            } finally {
                fcmSyncInFlight = false
            }
        }
    }

    suspend fun unregisterParentFcmTokenIfNeeded() {
        val access = _uiState.value.access ?: return
        if (access.role != KidzoRole.PARENT) return
        val cachedToken = lastRegisteredFcmToken ?: return
        try {
            repository.unregisterParentFcmToken(currentUserId, cachedToken)
            lastRegisteredFcmToken = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not unregister parent FCM token on sign-out", e)
        }
    }

    fun cancelStreams() {
        streamJobs.forEach { it.cancel() }
        streamJobs.clear()
    }

    override fun onCleared() {
        super.onCleared()
        cancelStreams()
    }

    fun openPortal(portal: AppPortal) {
        val role = _uiState.value.access?.role ?: return
        val allowed = when (role) {
            KidzoRole.ADMIN -> portal == AppPortal.HUB || portal == AppPortal.ADMIN
            KidzoRole.DRIVER -> portal == AppPortal.DRIVER
            KidzoRole.PARENT -> portal == AppPortal.PARENT
            KidzoRole.UNPROVISIONED -> false
        }
        if (!allowed) {
            _uiState.update { it.copy(statusToast = "Access denied for your assigned role.") }
            return
        }
        _uiState.update { it.copy(currentPortal = portal, adminInviteBanner = null) }
    }

    fun openAdminSection(tab: AdminTab) {
        if (_uiState.value.access?.role != KidzoRole.ADMIN) {
            _uiState.update { it.copy(statusToast = "Access denied for your assigned role.") }
            return
        }
        _uiState.update {
            it.copy(
                currentPortal = AppPortal.ADMIN,
                adminTab = tab,
                adminInviteBanner = null,
            )
        }
    }

    fun replayOnboarding() {
        _uiState.update { it.copy(showOnboarding = true, onboardingIndex = 0) }
    }

    fun setOnboardingIndex(index: Int) {
        _uiState.update { it.copy(onboardingIndex = index.coerceIn(0, 4)) }
    }

    fun finishOnboarding() {
        _uiState.update { it.copy(showOnboarding = false) }
        viewModelScope.launch { preferences.setOnboardingCompleted(true) }
    }

    fun selectAdminTab(tab: AdminTab) {
        if (_uiState.value.access?.role != KidzoRole.ADMIN) {
            _uiState.update { it.copy(statusToast = "Access denied for your assigned role.") }
            return
        }
        _uiState.update { it.copy(adminTab = tab, adminInviteBanner = null) }
    }

    fun selectDriverTab(tab: DriverTab) {
        _uiState.update { it.copy(driverTab = tab) }
    }

    fun selectTripPeriod(period: TripPeriod) {
        _uiState.update {
            it.copy(
                tripPeriod = period,
                statusToast = "${period.label} trip selected.",
            )
        }
    }

    fun selectParentTab(tab: ParentTab) {
        _uiState.update { it.copy(parentTab = tab) }
    }

    fun toggleMapPlaying() {
        _uiState.update { it.copy(mapPlaying = !it.mapPlaying) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    fun dismissInviteBanner() {
        _uiState.update { it.copy(adminInviteBanner = null) }
    }

    fun createDriverInvite(name: String, phone: String, email: String, loginId: String, busName: String) {
        val access = _uiState.value.access ?: return
        val busId = busIdForName(busName)
        val normalizedEmail = email.trim().lowercase()
        viewModelScope.launch {
            val result = repository.provisionDriverAccount(access, name, phone, normalizedEmail, loginId, busId, busName)
            result.fold(
                onSuccess = { provisioned ->
                    _uiState.update {
                        it.copy(
                            adminInviteBanner = InviteBanner(
                                personName = name.trim(),
                                roleLabel = "driver",
                                email = normalizedEmail,
                                loginId = loginId.trim(),
                                statusNote = provisioned.statusNote,
                            ),
                            statusToast = if (provisioned.provisionedOnServer) {
                                "Driver account created for $normalizedEmail."
                            } else {
                                "Driver invite saved for $normalizedEmail."
                            },
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(statusToast = err.message ?: "Failed to create driver account.") }
                },
            )
        }
    }

    fun createParentInvite(name: String, phone: String, email: String, loginId: String, address: String) {
        val access = _uiState.value.access ?: return
        val normalizedEmail = email.trim().lowercase()
        viewModelScope.launch {
            val result = repository.provisionParentAccount(access, name, phone, normalizedEmail, loginId, address)
            result.fold(
                onSuccess = { provisioned ->
                    _uiState.update {
                        it.copy(
                            adminInviteBanner = InviteBanner(
                                personName = name.trim(),
                                roleLabel = "parent",
                                email = normalizedEmail,
                                loginId = loginId.trim(),
                                statusNote = provisioned.statusNote,
                            ),
                            statusToast = if (provisioned.provisionedOnServer) {
                                "Parent account created for $normalizedEmail."
                            } else {
                                "Parent invite saved for $normalizedEmail."
                            },
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(statusToast = err.message ?: "Failed to create parent account.") }
                },
            )
        }
    }

    fun deleteInvite(inviteId: String) {
        viewModelScope.launch { repository.deleteAccountInvite(inviteId) }
    }

    fun deleteDriver(driverId: String) {
        viewModelScope.launch { repository.deleteDriver(driverId) }
    }

    fun deleteParent(parentId: String) {
        viewModelScope.launch { repository.deleteParent(parentId) }
    }

    fun addStudent(
        name: String,
        studentClass: String,
        parentDoc: ParentDoc?,
        fallbackParentName: String,
        stopName: String,
        busName: String,
    ) {
        val access = _uiState.value.access ?: return
        val busId = busIdForName(busName)
        val bus = _uiState.value.buses.find { it.busId == busId }
        val driverUid = bus?.driverUid.orEmpty()
        viewModelScope.launch {
            val result = repository.addStudent(
                schoolId = access.schoolId,
                name = name,
                studentClass = studentClass,
                parentUid = parentDoc?.parentUid.orEmpty(),
                parentName = parentDoc?.name ?: fallbackParentName,
                stopName = stopName,
                busId = busId,
                busName = busName,
                driverUid = driverUid,
            )
            result.fold(
                onSuccess = { qrId ->
                    _uiState.update { it.copy(statusToast = "Student $name added (QR: $qrId).") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(statusToast = err.message ?: "Failed to add student.") }
                },
            )
        }
    }

    fun deleteStudent(studentId: String) {
        viewModelScope.launch { repository.deleteStudent(studentId) }
    }

    fun toggleRosterStudentBoarding(student: DriverRosterDoc, boarded: Boolean) {
        submitDriverTripAction(student = student, isPickup = boarded)
    }

    fun isTripActionCompleted(
        studentId: String,
        isPickup: Boolean,
        tripPeriod: TripPeriod = _uiState.value.tripPeriod,
    ): Boolean {
        val type = if (isPickup) "picked_up" else "dropped"
        return tripActionKey(todayDateKey(), studentId, tripPeriod, type) in _uiState.value.completedTripActions
    }

    fun submitDriverTripAction(student: DriverRosterDoc, isPickup: Boolean) {
        val state = _uiState.value
        val access = state.access ?: return
        if (access.role != KidzoRole.DRIVER) {
            _uiState.update { it.copy(statusToast = "Access denied for your assigned role.") }
            return
        }
        if (state.isTripActionInFlight) return

        val assignedBusIds = buildSet {
            state.driverBuses.forEach { if (it.busId.isNotBlank()) add(it.busId) }
            if (access.assignedBusId.isNotBlank()) add(access.assignedBusId)
        }
        if (student.driverUid != access.uid || (assignedBusIds.isNotEmpty() && student.busId !in assignedBusIds)) {
            _uiState.update {
                it.copy(statusToast = "This student is not assigned to your bus.")
            }
            return
        }

        val tripPeriod = state.tripPeriod
        val type = if (isPickup) "picked_up" else "dropped"
        val actionLabel = if (isPickup) "Pick Up" else "Drop"
        val dateKey = todayDateKey()
        val key = tripActionKey(dateKey, student.studentId, tripPeriod, type)

        if (key in state.completedTripActions) {
            _uiState.update {
                it.copy(
                    statusToast = "${student.name} is already marked $actionLabel for today's ${tripPeriod.label} trip.",
                )
            }
            return
        }

        _uiState.update { it.copy(isTripActionInFlight = true) }
        viewModelScope.launch {
            val result = repository.recordDriverTripAction(
                student = student,
                isPickup = isPickup,
                tripPeriodWire = tripPeriod.wireValue,
                dateKey = dateKey,
            )
            result.fold(
                onSuccess = { exactMessage ->
                    preferences.recordCompletedTripAction(key, dateKey)
                    _uiState.update { current ->
                        val updatedScan = if (
                            current.driverScanState is ScanResultState.DriverMatch &&
                            current.driverScanState.student.studentId == student.studentId
                        ) {
                            ScanResultState.DriverMatch(student.copy(boarded = isPickup))
                        } else {
                            current.driverScanState
                        }
                        current.copy(
                            isTripActionInFlight = false,
                            completedTripActions = current.completedTripActions + key,
                            driverScanState = updatedScan,
                            statusToast = exactMessage,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isTripActionInFlight = false,
                            statusToast = err.message ?: "Could not save $actionLabel action. Please try again.",
                        )
                    }
                },
            )
        }
    }

    fun setParentPhotoConsent(student: StudentDoc, granted: Boolean) {
        viewModelScope.launch {
            val result = repository.updateParentPhotoConsent(student, granted)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            statusToast = if (granted) {
                                "Photo storage consent granted for ${student.name}."
                            } else {
                                "Photo consent revoked and photo link cleared for ${student.name}."
                            },
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(statusToast = err.message ?: "Failed to update photo consent.") }
                },
            )
        }
    }

    fun triggerSosDemo() {
        val state = _uiState.value
        val schoolId = state.access?.schoolId.orEmpty()
        val bus = state.driverBuses.firstOrNull() ?: DriverBusDoc(
            busId = state.access?.assignedBusId.orEmpty().ifBlank {
                if (schoolId.isNotBlank()) repository.defaultBusId(schoolId, 1) else BUS_1_ID
            },
            schoolId = schoolId,
            name = "Assigned Bus",
            driverUid = state.access?.uid.orEmpty(),
        )
        viewModelScope.launch {
            repository.logDriverSosDemoAlert(bus)
            _uiState.update {
                it.copy(driverSosMessage = "SOS pressed (demo). In an emergency, call 112.")
            }
        }
    }

    fun saveStudentQr(context: Context, student: StudentDoc) {
        viewModelScope.launch {
            val result = QrUtils.saveQrToGallery(context, student.qrId, student.name)
            _uiState.update {
                it.copy(statusToast = result.getOrElse { err -> err.message ?: "Could not save QR image." })
            }
        }
    }

    fun scanAdminQr(context: Context, uri: Uri) {
        _uiState.update { it.copy(adminScanState = ScanResultState.Scanning) }
        viewModelScope.launch {
            QrUtils.decodeQrFromUri(context, uri).fold(
                onSuccess = { code -> resolveAdminScanCode(code) },
                onFailure = {
                    _uiState.update {
                        it.copy(adminScanState = ScanResultState.Error("That file could not be read as a picture."))
                    }
                },
            )
        }
    }

    fun testAdminQrCode(qrId: String) = resolveAdminScanCode(qrId)

    private fun resolveAdminScanCode(code: String?) {
        val student = code?.let { qr -> _uiState.value.students.find { it.qrId == qr } }
        _uiState.update {
            it.copy(
                adminScanState = if (student != null) {
                    ScanResultState.AdminMatch(student)
                } else {
                    ScanResultState.NoMatch("No matching student found. Try a clearer picture.", code)
                },
            )
        }
    }

    fun scanDriverQr(context: Context, uri: Uri) {
        _uiState.update { it.copy(driverScanState = ScanResultState.Scanning) }
        viewModelScope.launch {
            QrUtils.decodeQrFromUri(context, uri).fold(
                onSuccess = { code -> resolveDriverScanCode(code) },
                onFailure = {
                    _uiState.update {
                        it.copy(driverScanState = ScanResultState.Error("Could not read that picture."))
                    }
                },
            )
        }
    }

    fun testDriverQrCode(qrId: String) = resolveDriverScanCode(qrId)

    private fun resolveDriverScanCode(code: String?) {
        val cleaned = code?.trim().orEmpty()
        if (cleaned.isEmpty()) {
            _uiState.update {
                it.copy(
                    driverScanState = ScanResultState.NoMatch(
                        "No valid QR code found. Please choose a clear photo of an assigned student's QR code.",
                        code,
                    ),
                )
            }
            return
        }
        val state = _uiState.value
        val driverUid = state.access?.uid.orEmpty()
        val assignedBusIds = buildSet {
            state.driverBuses.forEach { if (it.busId.isNotBlank()) add(it.busId) }
            state.access?.assignedBusId?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        val student = state.driverRoster.find { candidate ->
            candidate.qrId == cleaned &&
                candidate.driverUid == driverUid &&
                (assignedBusIds.isEmpty() || candidate.busId in assignedBusIds)
        }
        if (student != null) {
            _uiState.update {
                it.copy(driverScanState = ScanResultState.DriverMatch(student))
            }
        } else {
            _uiState.update {
                it.copy(
                    driverScanState = ScanResultState.NoMatch(
                        "Invalid QR code: this student is not assigned to your bus.",
                        cleaned,
                    ),
                )
            }
        }
    }

    fun scanParentQr(context: Context, uri: Uri) {
        _uiState.update { it.copy(parentScanState = ScanResultState.Scanning) }
        viewModelScope.launch {
            QrUtils.decodeQrFromUri(context, uri).fold(
                onSuccess = { code -> resolveParentScanCode(code) },
                onFailure = {
                    _uiState.update {
                        it.copy(parentScanState = ScanResultState.Error("Could not read that picture."))
                    }
                },
            )
        }
    }

    fun testParentQrCode(qrId: String) = resolveParentScanCode(qrId)

    private fun resolveParentScanCode(code: String?) {
        val myChild = code?.let { qr -> _uiState.value.students.find { it.qrId == qr } }
        _uiState.update {
            it.copy(
                parentScanState = if (myChild != null) {
                    ScanResultState.ParentMatch(myChild)
                } else {
                    ScanResultState.NoMatch("This is not your child's code.", code)
                },
            )
        }
    }

    private fun busIdForName(busName: String): String {
        val trimmed = busName.trim()
        val existing = _uiState.value.buses.firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing.busId
        val schoolId = _uiState.value.access?.schoolId.orEmpty()
        val slot = if (trimmed.equals("Bus 2", ignoreCase = true)) 2 else 1
        return if (schoolId.isNotBlank()) {
            repository.defaultBusId(schoolId, slot)
        } else {
            if (slot == 2) BUS_2_ID else BUS_1_ID
        }
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun tripActionKey(dateKey: String, studentId: String, tripPeriod: TripPeriod, type: String): String =
        "$dateKey|$studentId|${tripPeriod.wireValue}|$type"

    private companion object {
        const val TAG = "KidzoViewModel"
    }
}
