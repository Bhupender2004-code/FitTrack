package com.example.domain.model

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object FitnessCalculator {

    private const val DEFAULT_WEIGHT_KG = 70.0
    private const val STEP_LENGTH_KM = 0.000762 // ~0.762 meters per stride
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /**
     * Standard MET formula: Calories = MET * weightKg * (durationMinutes / 60.0)
     */
    fun estimateCalories(
        exerciseType: ExerciseType,
        durationMinutes: Int,
        weightKg: Double = DEFAULT_WEIGHT_KG
    ): Int {
        if (durationMinutes <= 0) return 0
        val safeWeight = if (weightKg in 25.0..250.0) weightKg else DEFAULT_WEIGHT_KG
        return (exerciseType.metValue * safeWeight * (durationMinutes / 60.0)).roundToInt().coerceAtLeast(1)
    }

    fun estimateCaloriesFromSteps(steps: Int, weightKg: Double = DEFAULT_WEIGHT_KG): Int {
        if (steps <= 0) return 0
        val safeWeight = if (weightKg in 25.0..250.0) weightKg else DEFAULT_WEIGHT_KG
        // Approx 0.04 kcal per step scaled gently by weight
        return (steps * 0.04 * (safeWeight / DEFAULT_WEIGHT_KG)).roundToInt().coerceAtLeast(1)
    }

    fun estimateDistanceFromStepsKm(steps: Int): Double {
        if (steps <= 0) return 0.0
        return (steps * STEP_LENGTH_KM)
    }

    fun formatDistance(distanceKm: Double, unit: DistanceUnit): String {
        val value = if (unit == DistanceUnit.MI) distanceKm * 0.621371 else distanceKm
        return String.format(Locale.US, "%.2f %s", value, unit.label)
    }

    fun formatDuration(minutes: Int): String {
        if (minutes < 60) return "${minutes}m"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }

    fun dateKeyForTimestamp(timestamp: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(timestamp))
    }

    fun todayDateKey(): String = dateKeyForTimestamp(System.currentTimeMillis())

    fun dateKeysForPastDays(days: Int, endTimestamp: Long = System.currentTimeMillis()): List<String> {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            timeInMillis = endTimestamp
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val keys = MutableList(days) { "" }
        for (i in (days - 1) downTo 0) {
            keys[i] = formatter.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return keys
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
            SimpleDateFormat("EEE", Locale.US).format(parsed)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun shortMonthDayLabel(dateKey: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return dateKey
            SimpleDateFormat("MMM d", Locale.US).format(parsed)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatDisplayDateTime(timestamp: Long): String {
        return SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(timestamp))
    }

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
