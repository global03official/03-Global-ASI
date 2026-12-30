package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.GregorianCalendar

@Keep
@IgnoreExtraProperties
data class UserAccountProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userProfileId: String = "",
    val email: String = "",
    val fullName: String = "",
    val dateOfBirth: String = "",
    val birthYear: Int = 0,
    val ageVerified18Plus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed class AccountProfileState {
    data object SignedOut : AccountProfileState()
    data object Loading : AccountProfileState()
    data class NeedsRegistration(
        val uid: String,
        val email: String,
        val suggestedName: String
    ) : AccountProfileState()
    data class Registered(val profile: UserAccountProfile) : AccountProfileState()
    data class Error(val message: String) : AccountProfileState()
}

data class DobEvaluationResult(
    val isValidDate: Boolean,
    val isoDate: String = "",
    val displayDate: String = "",
    val birthYear: Int = 0,
    val ageYears: Int = 0,
    val isAdult18Plus: Boolean = false,
    val errorMessage: String? = null
)

sealed class DeleteAccountOutcome {
    data object Deleted : DeleteAccountOutcome()
    data class RequiresRecentLogin(val message: String) : DeleteAccountOutcome()
    data class Failed(val message: String) : DeleteAccountOutcome()
}

object AgeVerificationPolicy {
    const val MINIMUM_ACCOUNT_AGE_YEARS = 18
    const val MAX_REASONABLE_AGE_YEARS = 120

    fun sanitizeFullName(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(80)

    fun validateFullName(raw: String): String? {
        val clean = sanitizeFullName(raw)
        return when {
            clean.length < 2 -> "Please enter your full name (at least 2 characters)."
            clean.length > 80 -> "Full name cannot exceed 80 characters."
            else -> null
        }
    }

    fun evaluateDobParts(
        dayStr: String,
        monthStr: String,
        yearStr: String,
        todayMillis: Long = System.currentTimeMillis()
    ): DobEvaluationResult {
        val dTrim = dayStr.trim()
        val mTrim = monthStr.trim()
        val yTrim = yearStr.trim()

        if (dTrim.isEmpty() || mTrim.isEmpty() || yTrim.isEmpty()) {
            return DobEvaluationResult(
                isValidDate = false,
                errorMessage = "Please enter your complete Date of Birth (Day, Month, Year)."
            )
        }

        val day = dTrim.toIntOrNull()
        val month = mTrim.toIntOrNull()
        val year = yTrim.toIntOrNull()
        if (day == null || month == null || year == null || yTrim.length != 4) {
            return DobEvaluationResult(
                isValidDate = false,
                errorMessage = "Enter numeric Day (DD), Month (MM), and 4-digit Year (YYYY)."
            )
        }

        if (month !in 1..12 || day !in 1..31 || year < 1900) {
            return DobEvaluationResult(
                isValidDate = false,
                errorMessage = "Invalid Date of Birth. Check Day (1-31), Month (1-12), and Year (1900+)."
            )
        }

        val todayCal = Calendar.getInstance().apply { timeInMillis = todayMillis }
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH) + 1
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        val dobCal = GregorianCalendar().apply {
            isLenient = false
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calendarValid = runCatching { dobCal.timeInMillis }.isSuccess
        if (!calendarValid) {
            return DobEvaluationResult(
                isValidDate = false,
                errorMessage = "That calendar date does not exist (check days in month / leap year)."
            )
        }

        val isFutureDate = year > todayYear ||
            (year == todayYear && month > todayMonth) ||
            (year == todayYear && month == todayMonth && day > todayDay)
        if (isFutureDate) {
            return DobEvaluationResult(
                isValidDate = false,
                errorMessage = "Date of Birth cannot be in the future."
            )
        }

        var age = todayYear - year
        if (todayMonth < month || (todayMonth == month && todayDay < day)) {
            age -= 1
        }
        if (age < 0 || age > MAX_REASONABLE_AGE_YEARS) {
            return DobEvaluationResult(
                isValidDate = false,
                errorMessage = "Please enter a valid Date of Birth."
            )
        }

        val iso = "%04d-%02d-%02d".format(year, month, day)
        val display = "%02d/%02d/%04d".format(day, month, year)
        val adult = age >= MINIMUM_ACCOUNT_AGE_YEARS

        return DobEvaluationResult(
            isValidDate = true,
            isoDate = iso,
            displayDate = display,
            birthYear = year,
            ageYears = age,
            isAdult18Plus = adult,
            errorMessage = if (adult) null else "You are $age years old. 03 Global ASI accounts strictly require 18+ years."
        )
    }

    fun evaluateIsoDob(
        isoDob: String,
        todayMillis: Long = System.currentTimeMillis()
    ): DobEvaluationResult {
        val parts = isoDob.trim().split("-")
        if (parts.size != 3) {
            return DobEvaluationResult(isValidDate = false, errorMessage = "Invalid stored Date of Birth format.")
        }
        return evaluateDobParts(
            dayStr = parts[2],
            monthStr = parts[1],
            yearStr = parts[0],
            todayMillis = todayMillis
        )
    }

    fun splitIsoDob(isoDob: String): Triple<String, String, String> {
        val parts = isoDob.trim().split("-")
        return if (parts.size == 3) {
            Triple(parts[2], parts[1], parts[0])
        } else {
            Triple("", "", "")
        }
    }

    fun toDisplayDob(isoDob: String): String {
        val (d, m, y) = splitIsoDob(isoDob)
        return if (d.isNotBlank() && m.isNotBlank() && y.isNotBlank()) "$d/$m/$y" else isoDob
    }
}
