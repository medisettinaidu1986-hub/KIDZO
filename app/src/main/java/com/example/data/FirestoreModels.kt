package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "medisettinaidu1986@gmail.com"
const val LEGACY_PRIMARY_SCHOOL_ID = "school_legacy_1"
const val BUS_1_ID = "bus_1"
const val BUS_2_ID = "bus_2"

enum class KidzoRole(val wireValue: String) {
    ADMIN("admin"),
    DRIVER("driver"),
    PARENT("parent"),
    UNPROVISIONED("unprovisioned");

    companion object {
        fun fromWire(raw: String?): KidzoRole =
            entries.firstOrNull { it.wireValue == raw?.lowercase() } ?: UNPROVISIONED
    }
}

@Keep
@IgnoreExtraProperties
data class SchoolDoc(
    @DocumentId val docId: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val appDisplayName: String = "",
    val area: String = "",
    val address: String = "",
    val adminUid: String = "",
    val adminName: String = "",
    val adminPhone: String = "",
    val adminEmail: String = "",
    val legacyMigrated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val docId: String = "",
    val schoolId: String = "",
    val schoolDisplayName: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "",
    val assignedBusId: String = "",
    val inviteId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BusDoc(
    @DocumentId val busId: String = "",
    val schoolId: String = "",
    val name: String = "",
    val routeLabel: String = "",
    val driverUid: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val parentUids: List<String> = emptyList(),
    val progressPercent: Long = 0L,
    val playing: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DriverDoc(
    @DocumentId val driverId: String = "",
    val schoolId: String = "",
    val driverUid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val loginId: String = "",
    val busId: String = "",
    val busName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ParentDoc(
    @DocumentId val parentId: String = "",
    val schoolId: String = "",
    val parentUid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val loginId: String = "",
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentDoc(
    @DocumentId val studentId: String = "",
    val schoolId: String = "",
    val qrId: String = "",
    val name: String = "",
    val studentClass: String = "",
    val parentUid: String = "",
    val parentName: String = "",
    val stopName: String = "",
    val busId: String = "",
    val busName: String = "",
    val driverUid: String = "",
    val boarded: Boolean = false,
    val photoConsent: Boolean = false,
    val photoConsentUpdatedAt: Timestamp? = null,
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationDoc(
    @DocumentId val notificationId: String = "",
    val schoolId: String = "",
    val title: String = "",
    val message: String = "",
    val busId: String = "",
    val busName: String = "",
    val type: String = "info",
    val studentId: String = "",
    val studentName: String = "",
    val location: String = "",
    val tripPeriod: String = "",
    val dateKey: String = "",
    val droppedAt: Timestamp? = null,
    val parentUid: String = "",
    val driverUid: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AccountInviteDoc(
    @DocumentId val inviteId: String = "",
    val schoolId: String = "",
    val schoolDisplayName: String = "",
    val email: String = "",
    val role: String = "",
    val name: String = "",
    val phone: String = "",
    val loginId: String = "",
    val busId: String = "",
    val busName: String = "",
    val address: String = "",
    val status: String = "pending",
    val claimedByUid: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

// =========================================================================
// Driver-safe split projections (ZERO parentUid, ZERO parentName, ZERO parentUids)
// =========================================================================

@Keep
@IgnoreExtraProperties
data class DriverBusDoc(
    @DocumentId val busId: String = "",
    val schoolId: String = "",
    val name: String = "",
    val routeLabel: String = "",
    val driverUid: String = "",
    val driverName: String = "",
    val progressPercent: Long = 0L,
    val playing: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DriverRosterDoc(
    @DocumentId val studentId: String = "",
    val schoolId: String = "",
    val qrId: String = "",
    val name: String = "",
    val stopName: String = "",
    val busId: String = "",
    val busName: String = "",
    val driverUid: String = "",
    val boarded: Boolean = false,
    val photoConsent: Boolean = false,
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DriverEventDoc(
    @DocumentId val eventId: String = "",
    val schoolId: String = "",
    val title: String = "",
    val message: String = "",
    val busId: String = "",
    val busName: String = "",
    val type: String = "info",
    val studentId: String = "",
    val location: String = "",
    val tripPeriod: String = "",
    val dateKey: String = "",
    val driverUid: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
