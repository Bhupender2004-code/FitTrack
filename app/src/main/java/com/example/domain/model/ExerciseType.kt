package com.example.domain.model

enum class ExerciseType(
    val displayName: String,
    val metValue: Double,
    val stepsPerMinuteEstimate: Int,
    val isDistanceBased: Boolean
) {
    RUNNING(displayName = "Running", metValue = 9.8, stepsPerMinuteEstimate = 155, isDistanceBased = true),
    WALKING(displayName = "Walking", metValue = 3.8, stepsPerMinuteEstimate = 105, isDistanceBased = true),
    CYCLING(displayName = "Cycling", metValue = 7.5, stepsPerMinuteEstimate = 0, isDistanceBased = true),
    GYM(displayName = "Gym", metValue = 5.5, stepsPerMinuteEstimate = 25, isDistanceBased = false),
    YOGA(displayName = "Yoga", metValue = 2.8, stepsPerMinuteEstimate = 0, isDistanceBased = false),
    SWIMMING(displayName = "Swimming", metValue = 8.0, stepsPerMinuteEstimate = 0, isDistanceBased = true),
    HIIT(displayName = "HIIT", metValue = 8.5, stepsPerMinuteEstimate = 60, isDistanceBased = false);

    companion object {
        fun fromName(name: String): ExerciseType {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) }
                ?: WALKING
        }
    }
}

enum class ThemePreference(val displayName: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): ThemePreference =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class DistanceUnit(val label: String) {
    KM("km"),
    MI("mi");

    companion object {
        fun fromName(name: String?): DistanceUnit =
            entries.firstOrNull { it.name == name } ?: KM
    }
}
