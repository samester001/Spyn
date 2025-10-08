package com.kasamoke.spyn

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Progress manager for tracking spins and unlocking assets
 * Uses DataStore for race-safe persistence with proper synchronization
 */
class ProgressManager(private val context: Context) {

    companion object {
        // DataStore instance for progress tracking
        private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(name = "progress_preferences")

        // Preference keys
        private val TOTAL_SPINS = intPreferencesKey("total_spins")
        private val CURRENT_STREAK = intPreferencesKey("current_streak")
        private val LAST_SPIN_DATE = stringPreferencesKey("last_spin_date")
        private val TODAY_SPIN_COUNT = intPreferencesKey("today_spin_count")
        private val BEST_STREAK = intPreferencesKey("best_streak")

        // Unlock thresholds for different spinner designs
        private const val METAL_MANDALA_THRESHOLD = 100
        private const val GALAXY_DISK_THRESHOLD = 500

        // Date formatter for consistency
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    }

    private val dataStore = context.progressDataStore

    // Mutex for race-safe operations when updating multiple preferences
    private val updateMutex = Mutex()

    /**
     * Record a spin - increments counters and updates streak
     * Race-safe implementation using mutex for atomic updates
     */
    suspend fun recordSpin() {
        updateMutex.withLock {
            val today = LocalDate.now().format(DATE_FORMATTER)

            dataStore.edit { preferences ->
                // Get current values
                val totalSpins = preferences[TOTAL_SPINS] ?: 0
                val lastSpinDate = preferences[LAST_SPIN_DATE] ?: ""
                val currentStreak = preferences[CURRENT_STREAK] ?: 0
                val todaySpinCount = preferences[TODAY_SPIN_COUNT] ?: 0
                val bestStreak = preferences[BEST_STREAK] ?: 0

                // Increment total spins
                preferences[TOTAL_SPINS] = totalSpins + 1

                // Update streak and daily count logic
                if (lastSpinDate == today) {
                    // Same day - increment today's count, keep streak
                    preferences[TODAY_SPIN_COUNT] = todaySpinCount + 1
                } else {
                    // New day
                    val yesterday = LocalDate.now().minusDays(1).format(DATE_FORMATTER)

                    if (lastSpinDate == yesterday) {
                        // Consecutive day - extend streak
                        val newStreak = currentStreak + 1
                        preferences[CURRENT_STREAK] = newStreak
                        preferences[BEST_STREAK] = maxOf(bestStreak, newStreak)
                    } else if (lastSpinDate.isNotEmpty()) {
                        // Streak broken - reset to 1
                        preferences[CURRENT_STREAK] = 1
                    } else {
                        // First spin ever
                        preferences[CURRENT_STREAK] = 1
                    }

                    // Reset daily count and update date
                    preferences[TODAY_SPIN_COUNT] = 1
                    preferences[LAST_SPIN_DATE] = today
                }
            }
        }
    }

    /**
     * Get total number of spins across all time
     */
    suspend fun getTotalSpins(): Int {
        return dataStore.data.map { preferences ->
            preferences[TOTAL_SPINS] ?: 0
        }.first()
    }

    /**
     * Get current daily streak count
     */
    suspend fun getStreakCount(): Int {
        return dataStore.data.map { preferences ->
            preferences[CURRENT_STREAK] ?: 0
        }.first()
    }

    /**
     * Get best streak ever achieved
     */
    suspend fun getBestStreak(): Int {
        return dataStore.data.map { preferences ->
            preferences[BEST_STREAK] ?: 0
        }.first()
    }

    /**
     * Get today's spin count
     */
    suspend fun getTodaySpinCount(): Int {
        return dataStore.data.map { preferences ->
            val today = LocalDate.now().format(DATE_FORMATTER)
            val lastSpinDate = preferences[LAST_SPIN_DATE] ?: ""

            if (lastSpinDate == today) {
                preferences[TODAY_SPIN_COUNT] ?: 0
            } else {
                0 // No spins today yet
            }
        }.first()
    }

    /**
     * Check if a specific design is unlocked based on total spins
     * @param designId The design identifier ("ZenLotus", "MetalMandala", "GalaxyDisk")
     * @return true if unlocked, false otherwise
     */
    suspend fun isUnlocked(designId: String): Boolean {
        val totalSpins = getTotalSpins()

        return when (designId) {
            "ZenLotus" -> true // Always unlocked (default design)
            "MetalMandala" -> totalSpins >= METAL_MANDALA_THRESHOLD
            "GalaxyDisk" -> totalSpins >= GALAXY_DISK_THRESHOLD
            else -> false // Unknown design
        }
    }

    /**
     * Get unlock threshold for a specific design
     * @param designId The design identifier
     * @return Number of spins required to unlock, or 0 if already unlocked
     */
    fun getUnlockThreshold(designId: String): Int {
        return when (designId) {
            "ZenLotus" -> 0 // Always unlocked
            "MetalMandala" -> METAL_MANDALA_THRESHOLD
            "GalaxyDisk" -> GALAXY_DISK_THRESHOLD
            else -> Int.MAX_VALUE // Unknown design - never unlockable
        }
    }

    /**
     * Get progress towards unlocking a specific design
     * @param designId The design identifier
     * @return Progress as a percentage (0.0 to 1.0), or 1.0 if already unlocked
     */
    suspend fun getUnlockProgress(designId: String): Float {
        if (isUnlocked(designId)) return 1.0f

        val totalSpins = getTotalSpins()
        val threshold = getUnlockThreshold(designId)

        return if (threshold > 0) {
            (totalSpins.toFloat() / threshold).coerceIn(0f, 1f)
        } else {
            1.0f
        }
    }

    /**
     * Flow for observing total spins in real-time
     */
    val totalSpinsFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[TOTAL_SPINS] ?: 0
    }

    /**
     * Flow for observing current streak in real-time
     */
    val streakCountFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[CURRENT_STREAK] ?: 0
    }

    /**
     * Data class for all progress statistics
     */
    data class ProgressStats(
        val totalSpins: Int = 0,
        val currentStreak: Int = 0,
        val bestStreak: Int = 0,
        val todaySpins: Int = 0,
        val metalMandalaUnlocked: Boolean = false,
        val galaxyDiskUnlocked: Boolean = false,
        val metalMandalaProgress: Float = 0f,
        val galaxyDiskProgress: Float = 0f
    )

    /**
     * Get all progress statistics in a single call
     * Efficient for displaying progress screens
     */
    suspend fun getProgressStats(): ProgressStats {
        return dataStore.data.map { preferences ->
            val totalSpins = preferences[TOTAL_SPINS] ?: 0
            val currentStreak = preferences[CURRENT_STREAK] ?: 0
            val bestStreak = preferences[BEST_STREAK] ?: 0

            val today = LocalDate.now().format(DATE_FORMATTER)
            val lastSpinDate = preferences[LAST_SPIN_DATE] ?: ""
            val todaySpins = if (lastSpinDate == today) {
                preferences[TODAY_SPIN_COUNT] ?: 0
            } else {
                0
            }

            ProgressStats(
                totalSpins = totalSpins,
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                todaySpins = todaySpins,
                metalMandalaUnlocked = totalSpins >= METAL_MANDALA_THRESHOLD,
                galaxyDiskUnlocked = totalSpins >= GALAXY_DISK_THRESHOLD,
                metalMandalaProgress = (totalSpins.toFloat() / METAL_MANDALA_THRESHOLD).coerceIn(0f, 1f),
                galaxyDiskProgress = (totalSpins.toFloat() / GALAXY_DISK_THRESHOLD).coerceIn(0f, 1f)
            )
        }.first()
    }

    /**
     * Reset all progress (for testing or user request)
     * Race-safe operation
     */
    suspend fun resetProgress() {
        updateMutex.withLock {
            dataStore.edit { preferences ->
                preferences.clear()
            }
        }
    }
}
