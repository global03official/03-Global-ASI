package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class UserAccountPolicyTest {

    private fun dateMillis(year: Int, month: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun exact18thBirthdayToday_isEligible18Plus() {
        val today = dateMillis(2026, 12, 10)
        val result = AgeVerificationPolicy.evaluateDobParts("10", "12", "2008", todayMillis = today)
        assertTrue(result.isValidDate)
        assertTrue(result.isAdult18Plus)
        assertEquals(18, result.ageYears)
        assertEquals("2008-12-10", result.isoDate)
        assertEquals("10/12/2008", result.displayDate)
        assertNull(result.errorMessage)
    }

    @Test
    fun oneDayBefore18thBirthday_isBlocked() {
        val today = dateMillis(2026, 12, 10)
        val result = AgeVerificationPolicy.evaluateDobParts("11", "12", "2008", todayMillis = today)
        assertTrue(result.isValidDate)
        assertFalse(result.isAdult18Plus)
        assertEquals(17, result.ageYears)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun minorAge15_isStrictlyBlocked() {
        val today = dateMillis(2026, 12, 10)
        val result = AgeVerificationPolicy.evaluateDobParts("15", "06", "2011", todayMillis = today)
        assertTrue(result.isValidDate)
        assertFalse(result.isAdult18Plus)
        assertEquals(15, result.ageYears)
    }

    @Test
    fun leapDayValidation_rejectsNonLeapYearAndAcceptsLeapYear() {
        val today = dateMillis(2026, 12, 10)
        val invalid = AgeVerificationPolicy.evaluateDobParts("29", "02", "2001", todayMillis = today)
        assertFalse(invalid.isValidDate)
        assertFalse(invalid.isAdult18Plus)

        val valid = AgeVerificationPolicy.evaluateDobParts("29", "02", "2000", todayMillis = today)
        assertTrue(valid.isValidDate)
        assertTrue(valid.isAdult18Plus)
        assertEquals(26, valid.ageYears)
    }

    @Test
    fun futureBirthDate_isRejected() {
        val today = dateMillis(2026, 12, 10)
        val result = AgeVerificationPolicy.evaluateDobParts("15", "01", "2027", todayMillis = today)
        assertFalse(result.isValidDate)
        assertFalse(result.isAdult18Plus)
    }

    @Test
    fun fullNameSanitizationAndValidation_enforcesBounds() {
        assertNotNull(AgeVerificationPolicy.validateFullName(""))
        assertNotNull(AgeVerificationPolicy.validateFullName("A"))
        assertNull(AgeVerificationPolicy.validateFullName("  Pankaj   Barman  "))
        assertEquals("Pankaj Barman", AgeVerificationPolicy.sanitizeFullName("  Pankaj   Barman  "))
    }

    @Test
    fun isoRoundTrip_parsesAndFormatsCorrectly() {
        val today = dateMillis(2026, 12, 10)
        val isoRes = AgeVerificationPolicy.evaluateIsoDob("1999-05-14", todayMillis = today)
        assertTrue(isoRes.isValidDate)
        assertTrue(isoRes.isAdult18Plus)
        assertEquals("14/05/1999", AgeVerificationPolicy.toDisplayDob("1999-05-14"))
    }
}
