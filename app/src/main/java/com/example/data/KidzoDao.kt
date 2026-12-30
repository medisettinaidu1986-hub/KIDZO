package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KidzoDao {
    @Query("SELECT * FROM drivers ORDER BY id DESC")
    fun observeDrivers(): Flow<List<DriverEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDriver(driver: DriverEntity)

    @Query("DELETE FROM drivers WHERE id = :id")
    suspend fun deleteDriver(id: Int)

    @Query("SELECT * FROM parents ORDER BY id DESC")
    fun observeParents(): Flow<List<ParentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParent(parent: ParentEntity)

    @Query("DELETE FROM parents WHERE id = :id")
    suspend fun deleteParent(id: Int)

    @Query("SELECT * FROM students ORDER BY id ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE qrId = :qrId LIMIT 1")
    suspend fun findStudentByQrId(qrId: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity)

    @Query("UPDATE students SET isBoarded = :isBoarded WHERE id = :id")
    suspend fun setStudentBoarded(id: Int, isBoarded: Boolean)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudent(id: Int)

    @Query("SELECT * FROM notifications ORDER BY timestampMillis DESC, id DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotification(id: Int)

    @Query("SELECT COUNT(*) FROM drivers")
    suspend fun countDrivers(): Int

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countStudents(): Int
}
