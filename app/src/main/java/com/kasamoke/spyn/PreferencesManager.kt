package com.kasamoke.spyn

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * DataStore-based preferences manager for Spyn app settings
 * Provides type-safe access to user preferences with Flow-based observation
 */
class PreferencesManager(private val context: Context) {

    companion object {
        // DataStore instance
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "spyn_preferences")

        // Preference keys
        val SOUND_ENABLED = booleanPreferencesKey("switch_sound")
        val HAPTICS_ENABLED = booleanPreferencesKey("switch_haptics")
        val PARTICLES_ENABLED = booleanPreferencesKey("switch_particles")
        val SPINNER_DESIGN = stringPreferencesKey("spinner_design")
    }

    private val dataStore = context.dataStore

    /**
     * Flow for sound settings
     */
    val soundEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[SOUND_ENABLED] ?: true // Default enabled
    }

    /**
     * Flow for haptics settings
     */
    val hapticsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[HAPTICS_ENABLED] ?: true // Default enabled
    }

    /**
     * Flow for particles settings
     */
    val particlesEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PARTICLES_ENABLED] ?: true // Default enabled
    }

    /**
     * Flow for spinner design
     */
    val spinnerDesign: Flow<String> = dataStore.data.map { preferences ->
        preferences[SPINNER_DESIGN] ?: "ZenLotus" // Default design
    }

    /**
     * Update sound enabled setting
     */
    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SOUND_ENABLED] = enabled
        }
    }

    /**
     * Update haptics enabled setting
     */
    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAPTICS_ENABLED] = enabled
        }
    }

    /**
     * Update particles enabled setting
     */
    suspend fun setParticlesEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PARTICLES_ENABLED] = enabled
        }
    }

    /**
     * Update spinner design setting
     */
    suspend fun setSpinnerDesign(design: String) {
        dataStore.edit { preferences ->
            preferences[SPINNER_DESIGN] = design
        }
    }

    /**
     * Data class for all settings
     */
    data class UserSettings(
        val soundEnabled: Boolean = true,
        val hapticsEnabled: Boolean = true,
        val particlesEnabled: Boolean = true,
        val spinnerDesign: String = "ZenLotus"
    )

    /**
     * Flow that combines all settings into a single object
     */
    val userSettings: Flow<UserSettings> = dataStore.data.map { preferences ->
        UserSettings(
            soundEnabled = preferences[SOUND_ENABLED] ?: true,
            hapticsEnabled = preferences[HAPTICS_ENABLED] ?: true,
            particlesEnabled = preferences[PARTICLES_ENABLED] ?: true,
            spinnerDesign = preferences[SPINNER_DESIGN] ?: "ZenLotus"
        )
    }
}
