package com.example.data

import kotlinx.coroutines.flow.Flow
import java.security.SecureRandom

class KidzoRepository(
    private val dao: KidzoDao,
    private val preferences: KidzoPreferences,
) {
    private val secureRandom = SecureRandom()

    val drivers: Flow<List<DriverEntity>> = dao.observeDrivers()
    val parents: Flow<List<ParentEntity>> = dao.observeParents()
    val students: Flow<List<StudentEntity>> = dao.observeStudents()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val onboardingCompleted: Flow<Boolean> = preferences.onboardingCompleted

    suspend fun setOnboardingCompleted(completed: Boolean) {
        preferences.setOnboardingCompleted(completed)
    }

    suspend fun addDriver(
        name: String,
        phone: String,
        loginId: String,
        busName: String,
    ): DriverEntity {
        val driver = DriverEntity(
            name = name.trim(),
            phone = phone.trim(),
            loginId = loginId.trim(),
            tempPassword = generateTempPassword(),
            busName = busName.trim(),
        )
        dao.insertDriver(driver)
        return driver
    }

    suspend fun deleteDriver(id: Int) = dao.deleteDriver(id)

    suspend fun addParent(
        name: String,
        phone: String,
        loginId: String,
        address: String,
    ): ParentEntity {
        val parent = ParentEntity(
            name = name.trim(),
            phone = phone.trim(),
            loginId = loginId.trim(),
            tempPassword = generateTempPassword(),
            address = address.trim(),
        )
        dao.insertParent(parent)
        return parent
    }

    suspend fun deleteParent(id: Int) = dao.deleteParent(id)

    suspend fun addStudent(
        name: String,
        studentClass: String,
        parentName: String,
        stopName: String,
        busName: String,
    ): StudentEntity {
        val student = StudentEntity(
            qrId = generateStudentQrId(),
            name = name.trim(),
            studentClass = studentClass.trim(),
            parentName = parentName.trim(),
            stopName = stopName.trim(),
            busName = busName.trim(),
            isBoarded = false,
        )
        dao.insertStudent(student)
        return student
    }

    suspend fun deleteStudent(id: Int) = dao.deleteStudent(id)

    suspend fun findStudentByQrId(qrId: String): StudentEntity? = dao.findStudentByQrId(qrId.trim())

    suspend fun toggleStudentBoarding(student: StudentEntity, boarded: Boolean) {
        dao.setStudentBoarded(student.id, boarded)
        val message = if (boarded) {
            "${student.name} boarded ${student.busName} at ${student.stopName}."
        } else {
            "${student.name} was dropped off from ${student.busName}."
        }
        dao.insertNotification(
            NotificationEntity(
                title = if (boarded) "Student boarded" else "Student dropped off",
                message = message,
                busName = student.busName,
                type = if (boarded) "boarded" else "dropped",
                isSample = false,
            )
        )
    }

    suspend fun logSosDemoAlert(busName: String) {
        dao.insertNotification(
            NotificationEntity(
                title = "SOS pressed (demo)",
                message = "Driver pressed SOS on $busName (demo — no alert is really sent. In an emergency, call 112).",
                busName = busName,
                type = "sos",
                isSample = false,
            )
        )
    }

    suspend fun deleteNotification(id: Int) = dao.deleteNotification(id)

    fun generateStudentQrId(): String {
        val bytes = ByteArray(12)
        secureRandom.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "KZ-$hex"
    }

    fun generateTempPassword(): String {
        val alphabet = "abcdefghjkmnpqrstuvwxyz23456789"
        return (1..8).map { alphabet[secureRandom.nextInt(alphabet.length)] }.joinToString("")
    }
}
