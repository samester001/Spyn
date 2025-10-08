package com.kasamoke.spyn

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Helper class for haptic feedback in the spinner app
 * Handles API compatibility and provides gentle vibration patterns
 * Supports toggleable haptic feedback via settings
 */
class HapticsHelper {

    companion object {
        private const val TAG = "HapticsHelper"

        // Vibration durations in milliseconds
        private const val SHORT_VIBRATION_DURATION = 50L
        private const val PATTERN_VIBRATION_GAP = 100L

        // Pattern for start/stop pulse: short-pause-short
        private val START_STOP_PATTERN = longArrayOf(0, 40, 60, 30)
        private val START_STOP_AMPLITUDES = intArrayOf(0, 120, 0, 80) // For API 26+

        // Shared preferences key for haptic setting
        private const val HAPTIC_PREFS_KEY = "haptic_feedback_enabled"
        private const val HAPTIC_PREFS_FILE = "spyn_settings"
    }

    /**
     * Check if haptic feedback is enabled in settings
     */
    fun isHapticEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(HAPTIC_PREFS_FILE, Context.MODE_PRIVATE)
        return prefs.getBoolean(HAPTIC_PREFS_KEY, true) // Default enabled
    }

    /**
     * Set haptic feedback enabled/disabled state
     */
    fun setHapticEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(HAPTIC_PREFS_FILE, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(HAPTIC_PREFS_KEY, enabled).apply()
        Log.d(TAG, "Haptic feedback ${if (enabled) "enabled" else "disabled"}")
    }

    /**
     * Provide short, gentle haptic feedback
     * Suitable for continuous spinner motion or light interactions
     */
    fun vibrateShort(context: Context) {
        if (!isHapticEnabled(context)) return

        try {
            val vibrator = getVibrator(context)
            if (!hasVibrator(vibrator)) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // API 26+: Use VibrationEffect for more precise control
                val effect = VibrationEffect.createOneShot(
                    SHORT_VIBRATION_DURATION,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
                vibrator.vibrate(effect)
                Log.d(TAG, "Short vibration (API26+)")

            } else {
                // Legacy API: Simple vibration
                @Suppress("DEPRECATION")
                vibrator.vibrate(SHORT_VIBRATION_DURATION)
                Log.d(TAG, "Short vibration (Legacy)")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error in vibrateShort: ${e.message}")
        }
    }

    /**
     * Provide patterned haptic feedback for start/stop events
     * Creates a gentle double-pulse effect to indicate state changes
     */
    fun vibratePattern(context: Context) {
        if (!isHapticEnabled(context)) return

        try {
            val vibrator = getVibrator(context)
            if (!hasVibrator(vibrator)) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // API 26+: Use VibrationEffect with amplitude control
                val effect = VibrationEffect.createWaveform(
                    START_STOP_PATTERN,
                    START_STOP_AMPLITUDES,
                    -1 // No repeat
                )
                vibrator.vibrate(effect)
                Log.d(TAG, "Pattern vibration (API26+)")

            } else {
                // Legacy API: Simple pattern without amplitude control
                @Suppress("DEPRECATION")
                vibrator.vibrate(START_STOP_PATTERN, -1) // No repeat
                Log.d(TAG, "Pattern vibration (Legacy)")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error in vibratePattern: ${e.message}")
        }
    }

    /**
     * Provide very subtle haptic feedback for spinner motion
     * Even gentler than vibrateShort, suitable for continuous feedback
     */
    fun vibrateSubtle(context: Context) {
        if (!isHapticEnabled(context)) return

        try {
            val vibrator = getVibrator(context)
            if (!hasVibrator(vibrator)) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Very light vibration with low amplitude
                val effect = VibrationEffect.createOneShot(25L, 80) // 25ms, low intensity
                vibrator.vibrate(effect)

            } else {
                // Legacy: very short duration
                @Suppress("DEPRECATION")
                vibrator.vibrate(25L)
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error in vibrateSubtle: ${e.message}")
        }
    }

    /**
     * Get appropriate Vibrator instance based on API level
     */
    private fun getVibrator(context: Context): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // API 31+: Use VibratorManager
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            // Legacy: Direct vibrator service
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    /**
     * Check if device has vibration capability
     */
    private fun hasVibrator(vibrator: Vibrator): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
            vibrator.hasVibrator()
        } else {
            // Assume older devices have vibrator
            true
        }
    }

    /**
     * Cancel any ongoing vibration
     * Useful when spinner is stopped abruptly
     */
    fun cancelVibration(context: Context) {
        try {
            val vibrator = getVibrator(context)
            vibrator.cancel()
            Log.d(TAG, "Vibration cancelled")
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling vibration: ${e.message}")
        }
    }

    /**
     * Test haptic feedback (for settings screen)
     * Plays a sample vibration pattern
     */
    fun testHapticFeedback(context: Context) {
        if (!isHapticEnabled(context)) {
            Log.d(TAG, "Haptic feedback disabled - test skipped")
            return
        }

        try {
            val vibrator = getVibrator(context)
            if (!hasVibrator(vibrator)) {
                Log.w(TAG, "Device does not support vibration")
                return
            }

            // Play a test pattern: short-medium-short
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val testPattern = longArrayOf(0, 50, 100, 100, 100, 50)
                val testAmplitudes = intArrayOf(0, 100, 0, 150, 0, 100)
                val effect = VibrationEffect.createWaveform(testPattern, testAmplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                val testPattern = longArrayOf(0, 50, 100, 100, 100, 50)
                @Suppress("DEPRECATION")
                vibrator.vibrate(testPattern, -1)
            }

            Log.d(TAG, "Test haptic feedback played")

        } catch (e: Exception) {
            Log.e(TAG, "Error in test haptic feedback: ${e.message}")
        }
    }
}
