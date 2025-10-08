package com.kasamoke.spyn

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Unit tests for ProgressManager streak tracking and asset unlocking logic
 * Tests core functionality including consecutive day streaks and unlock thresholds
 */
@RunWith(AndroidJUnit4::class)
class ProgressManagerTest {

    private lateinit var context: Context
    private lateinit var progressManager: ProgressManager
    private val testDataStoreName = "test_progress_preferences"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        progressManager = ProgressManager(context)
    }

    @After
    fun tearDown() = runTest {
        // Clean up test data
        progressManager.resetProgress()
    }

    @Test
    fun testInitialState() = runTest {
        // Verify initial state is clean
        assertEquals(0, progressManager.getTotalSpins())
        assertEquals(0, progressManager.getStreakCount())
        assertEquals(0, progressManager.getBestStreak())
        assertEquals(0, progressManager.getTodaySpinCount())
    }

    @Test
    fun testFirstSpinRecording() = runTest {
        // Record first spin
        progressManager.recordSpin()

        // Verify initial spin is recorded correctly
        assertEquals(1, progressManager.getTotalSpins())
        assertEquals(1, progressManager.getStreakCount())
        assertEquals(1, progressManager.getBestStreak())
        assertEquals(1, progressManager.getTodaySpinCount())
    }

    @Test
    fun testSameDayMultipleSpins() = runTest {
        // Record multiple spins on same day
        progressManager.recordSpin()
        progressManager.recordSpin()
        progressManager.recordSpin()

        // Verify counts are correct
        assertEquals(3, progressManager.getTotalSpins())
        assertEquals(1, progressManager.getStreakCount()) // Streak stays at 1 (same day)
        assertEquals(1, progressManager.getBestStreak())
        assertEquals(3, progressManager.getTodaySpinCount())
    }

    @Test
    fun testConsecutiveDayStreak() = runTest {
        // This test simulates consecutive days by manipulating the stored date
        // Day 1: Record first spin
        progressManager.recordSpin()

        assertEquals(1, progressManager.getStreakCount())
        assertEquals(1, progressManager.getBestStreak())

        // Simulate day 2: Manually set yesterday's date and record spin
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = context.dataStore
        val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

        // Set yesterday as last spin date
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("last_spin_date")] = yesterday
            preferences[intPreferencesKey("current_streak")] = 1
            preferences[intPreferencesKey("today_spin_count")] = 1
        }

        // Record spin for "today" (should extend streak)
        progressManager.recordSpin()

        // Verify streak extended
        assertEquals(2, progressManager.getStreakCount())
        assertEquals(2, progressManager.getBestStreak())
        assertEquals(1, progressManager.getTodaySpinCount()) // Reset to 1 for new day
    }

    @Test
    fun testStreakBroken() = runTest {
        // Set up a scenario where streak is broken (gap > 1 day)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = context.dataStore
        val threeDaysAgo = LocalDate.now().minusDays(3).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

        // Set initial state with streak from 3 days ago
        dataStore.edit { preferences ->
            preferences[intPreferencesKey("total_spins")] = 5
            preferences[stringPreferencesKey("last_spin_date")] = threeDaysAgo
            preferences[intPreferencesKey("current_streak")] = 2
            preferences[intPreferencesKey("best_streak")] = 2
            preferences[intPreferencesKey("today_spin_count")] = 3
        }

        // Record spin today (should break streak)
        progressManager.recordSpin()

        // Verify streak was reset but best streak preserved
        assertEquals(6, progressManager.getTotalSpins()) // 5 + 1
        assertEquals(1, progressManager.getStreakCount()) // Reset to 1
        assertEquals(2, progressManager.getBestStreak()) // Best streak preserved
        assertEquals(1, progressManager.getTodaySpinCount()) // New day count
    }

    @Test
    fun testUnlockThresholds() = runTest {
        // Test ZenLotus (always unlocked)
        assertTrue(progressManager.isUnlocked("ZenLotus"))
        assertEquals(0, progressManager.getUnlockThreshold("ZenLotus"))

        // Test MetalMandala (100 spins)
        assertFalse(progressManager.isUnlocked("MetalMandala"))
        assertEquals(100, progressManager.getUnlockThreshold("MetalMandala"))

        // Test GalaxyDisk (500 spins)
        assertFalse(progressManager.isUnlocked("GalaxyDisk"))
        assertEquals(500, progressManager.getUnlockThreshold("GalaxyDisk"))

        // Test unknown design
        assertFalse(progressManager.isUnlocked("UnknownDesign"))
        assertEquals(Int.MAX_VALUE, progressManager.getUnlockThreshold("UnknownDesign"))
    }

    @Test
    fun testMetalMandalaUnlock() = runTest {
        // Set total spins to unlock threshold
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = context.dataStore

        dataStore.edit { preferences ->
            preferences[intPreferencesKey("total_spins")] = 100
        }

        // Verify MetalMandala is now unlocked
        assertTrue(progressManager.isUnlocked("MetalMandala"))
        assertEquals(1.0f, progressManager.getUnlockProgress("MetalMandala"), 0.01f)
    }

    @Test
    fun testGalaxyDiskUnlock() = runTest {
        // Set total spins to unlock threshold
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = context.dataStore

        dataStore.edit { preferences ->
            preferences[intPreferencesKey("total_spins")] = 500
        }

        // Verify GalaxyDisk is now unlocked
        assertTrue(progressManager.isUnlocked("GalaxyDisk"))
        assertEquals(1.0f, progressManager.getUnlockProgress("GalaxyDisk"), 0.01f)
    }

    @Test
    fun testUnlockProgress() = runTest {
        // Test progress calculation at different spin counts
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = context.dataStore

        // 50 spins = 50% progress toward MetalMandala
        dataStore.edit { preferences ->
            preferences[intPreferencesKey("total_spins")] = 50
        }
        assertEquals(0.5f, progressManager.getUnlockProgress("MetalMandala"), 0.01f)
        assertEquals(0.1f, progressManager.getUnlockProgress("GalaxyDisk"), 0.01f)

        // 250 spins = 100% MetalMandala, 50% GalaxyDisk
        dataStore.edit { preferences ->
            preferences[intPreferencesKey("total_spins")] = 250
        }
        assertEquals(1.0f, progressManager.getUnlockProgress("MetalMandala"), 0.01f)
        assertEquals(0.5f, progressManager.getUnlockProgress("GalaxyDisk"), 0.01f)
    }

    @Test
    fun testProgressStats() = runTest {
        // Set up test data
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = context.dataStore
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

        dataStore.edit { preferences ->
            preferences[intPreferencesKey("total_spins")] = 150
            preferences[intPreferencesKey("current_streak")] = 5
            preferences[intPreferencesKey("best_streak")] = 7
            preferences[stringPreferencesKey("last_spin_date")] = today
            preferences[intPreferencesKey("today_spin_count")] = 3
        }

        // Get progress stats
        val stats = progressManager.getProgressStats()

        // Verify all stats are correct
        assertEquals(150, stats.totalSpins)
        assertEquals(5, stats.currentStreak)
        assertEquals(7, stats.bestStreak)
        assertEquals(3, stats.todaySpins)
        assertTrue(stats.metalMandalaUnlocked) // 150 >= 100
        assertFalse(stats.galaxyDiskUnlocked) // 150 < 500
        assertEquals(1.0f, stats.metalMandalaProgress, 0.01f)
        assertEquals(0.3f, stats.galaxyDiskProgress, 0.01f)
    }

    @Test
    fun testResetProgress() = runTest {
        // Set up some progress
        progressManager.recordSpin()
        progressManager.recordSpin()

        assertEquals(2, progressManager.getTotalSpins())

        // Reset progress
        progressManager.resetProgress()

        // Verify everything is reset
        assertEquals(0, progressManager.getTotalSpins())
        assertEquals(0, progressManager.getStreakCount())
        assertEquals(0, progressManager.getBestStreak())
        assertEquals(0, progressManager.getTodaySpinCount())
    }

    // Helper extension property for accessing DataStore in tests
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "progress_preferences")

    // Helper function for preference keys
    private fun stringPreferencesKey(name: String) = androidx.datastore.preferences.core.stringPreferencesKey(name)
    private fun intPreferencesKey(name: String) = androidx.datastore.preferences.core.intPreferencesKey(name)
}
