package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        DriverEntity::class,
        ParentEntity::class,
        StudentEntity::class,
        NotificationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KidzoDatabase : RoomDatabase() {
    abstract fun kidzoDao(): KidzoDao

    companion object {
        @Volatile
        private var instance: KidzoDatabase? = null
        private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun getInstance(context: Context): KidzoDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { db ->
                    instance = db
                    dbScope.launch { ensureSeeded(db.kidzoDao()) }
                }
            }
        }

        private fun buildDatabase(context: Context): KidzoDatabase {
            return Room.databaseBuilder(
                context,
                KidzoDatabase::class.java,
                "kidzo_local.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        dbScope.launch {
                            instance?.kidzoDao()?.let { ensureSeeded(it) }
                        }
                    }
                })
                .build()
        }

        internal suspend fun ensureSeeded(dao: KidzoDao) {
            if (dao.countDrivers() > 0 || dao.countStudents() > 0) return

            dao.insertDriver(
                DriverEntity(
                    name = "Test Driver",
                    phone = "555-0101",
                    loginId = "driver1",
                    tempPassword = "demo1234",
                    busName = "Bus 1",
                )
            )
            dao.insertParent(
                ParentEntity(
                    name = "Test Parent",
                    phone = "555-0201",
                    loginId = "parent1",
                    tempPassword = "demo5678",
                    address = "14 Maple Lane",
                )
            )
            dao.insertStudent(
                StudentEntity(
                    qrId = "KZ-DEMO-1",
                    name = "Test Student 1",
                    studentClass = "3A",
                    parentName = "Test Parent",
                    stopName = "Maple Corner",
                    busName = "Bus 1",
                    isBoarded = true,
                )
            )
            dao.insertStudent(
                StudentEntity(
                    qrId = "KZ-DEMO-2",
                    name = "Test Student 2",
                    studentClass = "4B",
                    parentName = "Test Parent",
                    stopName = "Oak Park Gate",
                    busName = "Bus 1",
                    isBoarded = false,
                )
            )
            dao.insertStudent(
                StudentEntity(
                    qrId = "KZ-DEMO-3",
                    name = "Test Student 3",
                    studentClass = "2A",
                    parentName = "Test Parent",
                    stopName = "Pine Circle",
                    busName = "Bus 1",
                    isBoarded = false,
                )
            )
            val now = System.currentTimeMillis()
            dao.insertNotification(
                NotificationEntity(
                    title = "Boarding update",
                    message = "Your child boarded the bus (sample)",
                    busName = "Bus 1",
                    type = "boarded",
                    timestampMillis = now - 600_000L,
                    isSample = true,
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    title = "Drop-off update",
                    message = "Your child was dropped off (sample)",
                    busName = "Bus 1",
                    type = "dropped",
                    timestampMillis = now - 3_600_000L,
                    isSample = true,
                )
            )
        }
    }
}
