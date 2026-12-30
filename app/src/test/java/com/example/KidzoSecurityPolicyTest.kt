package com.example

import com.example.data.KidzoRole
import com.example.data.StudentDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KidzoSecurityPolicyTest {

    @Test
    fun `unknown or blank role always defaults to unprovisioned`() {
        assertEquals(KidzoRole.UNPROVISIONED, KidzoRole.fromWire(null))
        assertEquals(KidzoRole.UNPROVISIONED, KidzoRole.fromWire(""))
        assertEquals(KidzoRole.UNPROVISIONED, KidzoRole.fromWire("superadmin"))
        assertEquals(KidzoRole.ADMIN, KidzoRole.fromWire("admin"))
        assertEquals(KidzoRole.DRIVER, KidzoRole.fromWire("DRIVER"))
        assertEquals(KidzoRole.PARENT, KidzoRole.fromWire("parent"))
    }

    @Test
    fun `student photo storage defaults to no consent`() {
        val student = StudentDoc(
            studentId = "s1",
            qrId = "KZ-123",
            name = "Child A",
        )
        assertFalse(student.photoConsent)
        assertTrue(student.photoUrl.isEmpty())
    }
}
