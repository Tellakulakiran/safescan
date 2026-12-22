package com.safescan.medicalid

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.safescan.medicalid.data.ApiClient
import com.safescan.medicalid.data.EmergencyContact
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.data.NearbyCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicalProfileTest {

    @Test
    fun offlineShareUrlAndPayloadRoundTripPreservesCriticalData() {
        val original = MedicalProfile(
            id = "550e8400-e29b-41d4-a716-446655440000",
            name = "Kiran Tellakula",
            bloodType = "B+",
            allergies = listOf("Penicillin", "Peanuts"),
            contacts = listOf(EmergencyContact("Ram", "+919876543210", "Father")),
            syncedToCloud = true
        )

        val shareUrl = original.buildShareUrl(compact = false)
        assertTrue(shareUrl.startsWith("https://safescan-79br.vercel.app/p/550e8400-e29b-41d4-a716-446655440000?"))

        val parsed = MedicalProfile.parseFromScannedPayload(shareUrl)
        assertNotNull(parsed)
        assertEquals(original.id, parsed!!.id)
        assertEquals("Kiran Tellakula", parsed.name)
        assertEquals("B+", parsed.bloodType)
        assertEquals(listOf("Penicillin", "Peanuts"), parsed.allergies)
        assertEquals(1, parsed.contacts.size)
        assertEquals("Ram", parsed.contacts[0].name)
        assertEquals("+919876543210", parsed.contacts[0].phone)
        assertEquals("Father", parsed.contacts[0].relation)
        assertTrue(parsed.syncedToCloud)
    }

    @Test
    fun zxingEncodesFullOfflinePayloadCleanly() {
        val profile = MedicalProfile(
            id = "offline-test-1234",
            name = "Satyavathi",
            bloodType = "O+",
            allergies = listOf("Sulfa"),
            contacts = listOf(EmergencyContact("Tarun", "9988776655", "Son"))
        )
        val qrText = profile.buildShareUrl(compact = false)
        val matrix = QRCodeWriter().encode(
            qrText,
            BarcodeFormat.QR_CODE,
            256,
            256,
            mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        )
        assertEquals(256, matrix.width)
        assertEquals(256, matrix.height)

        val decoded = MedicalProfile.parseFromScannedPayload(qrText)
        assertNotNull(decoded)
        assertFalse(decoded!!.syncedToCloud)
        assertEquals("O+", decoded.bloodType)
    }

    @Test
    fun invalidPayloadReturnsNullSafely() {
        assertNull(MedicalProfile.parseFromScannedPayload("hello world"))
        assertEquals("KT", MedicalProfile(name = "kiran tellakula", bloodType = "B+").initials())
        assertTrue(ApiClient.offlineEmergencyFallback(NearbyCategory.HOSPITAL).any { it.phone == "112" })
    }
}
