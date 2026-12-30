package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

val KIDZO_BUSES = listOf("Bus 1", "Bus 2")
const val DEFAULT_CHILD_QR_ID = "KZ-DEMO-1"
const val DEFAULT_DRIVER_BUS = "Bus 1"

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val loginId: String,
    val tempPassword: String,
    val busName: String,
)

@Entity(tableName = "parents")
data class ParentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val loginId: String,
    val tempPassword: String,
    val address: String,
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val qrId: String,
    val name: String,
    val studentClass: String,
    val parentName: String,
    val stopName: String,
    val busName: String,
    val isBoarded: Boolean = false,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val message: String,
    val busName: String,
    val type: String, // "boarded", "dropped", "sos", "info"
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSample: Boolean = false,
)
