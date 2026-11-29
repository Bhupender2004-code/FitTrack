package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.DistanceUnit
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fitTrackDataStore: DataStore<Preferences> by preferencesDataStore(name = "fittrack_prefs")

data class UserPreferences(
    val loggedInUserId: Long? = null,
    val useDynamicColor: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val stepSensorEnabled: Boolean = false,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val lastSensorCounterValue: Float = -1f,
    val lastSensorDateKey: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val STEP_SENSOR_ENABLED = booleanPreferencesKey("step_sensor_enabled")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val LAST_SENSOR_COUNTER = floatPreferencesKey("last_sensor_counter")
        val LAST_SENSOR_DATE_KEY = stringPreferencesKey("last_sensor_date_key")
    }

    val preferencesFlow: Flow<UserPreferences> = context.fitTrackDataStore.data.map { prefs ->
        val rawId = prefs[Keys.LOGGED_IN_USER_ID]
        UserPreferences(
            loggedInUserId = if (rawId != null && rawId > 0L) rawId else null,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            themePreference = ThemePreference.fromName(prefs[Keys.THEME_PREFERENCE]),
            stepSensorEnabled = prefs[Keys.STEP_SENSOR_ENABLED] ?: false,
            distanceUnit = DistanceUnit.fromName(prefs[Keys.DISTANCE_UNIT]),
            lastSensorCounterValue = prefs[Keys.LAST_SENSOR_COUNTER] ?: -1f,
            lastSensorDateKey = prefs[Keys.LAST_SENSOR_DATE_KEY] ?: ""
        )
    }

    suspend fun setLoggedInUserId(userId: Long?) {
        context.fitTrackDataStore.edit { prefs ->
            if (userId == null || userId <= 0L) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.fitTrackDataStore.edit { prefs ->
            prefs[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.fitTrackDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = preference.name
        }
    }

    suspend fun setStepSensorEnabled(enabled: Boolean) {
        context.fitTrackDataStore.edit { prefs ->
            prefs[Keys.STEP_SENSOR_ENABLED] = enabled
            if (!enabled) {
                prefs.remove(Keys.LAST_SENSOR_COUNTER)
            }
        }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.fitTrackDataStore.edit { prefs ->
            prefs[Keys.DISTANCE_UNIT] = unit.name
        }
    }

    suspend fun updateSensorBaseline(counterValue: Float, dateKey: String) {
        context.fitTrackDataStore.edit { prefs ->
            prefs[Keys.LAST_SENSOR_COUNTER] = counterValue
            prefs[Keys.LAST_SENSOR_DATE_KEY] = dateKey
        }
    }

    suspend fun resetSensorBaseline() {
        context.fitTrackDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SENSOR_COUNTER)
            prefs.remove(Keys.LAST_SENSOR_DATE_KEY)
        }
    }
}
