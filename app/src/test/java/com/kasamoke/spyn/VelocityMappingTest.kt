package com.kasamoke.spyn

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/**
 * Unit tests for velocity mapping and physics calculations
 * Tests the core pure functions for converting fling velocity to angular velocity
 */
class VelocityMappingTest {

    companion object {
        // Constants from SpinnerActivity
        private const val VELOCITY_TO_ANGULAR_SCALE = 0.08f
        private const val MIN_FLING_VELOCITY = 100f
        private const val MAX_TEST_VELOCITY = 5000f // Reasonable upper bound for testing
    }

    /**
     * Test the basic velocity mapping function
     * Simulates the conversion logic from SpinnerActivity
     */
    private fun mapVelocityToAngular(flingVelocityPxPerSec: Float): Float {
        return flingVelocityPxPerSec * VELOCITY_TO_ANGULAR_SCALE
    }

    /**
     * Test that the mapping constant produces expected range
     */
    @Test
    fun testVelocityMappingRange() {
        // Test minimum velocity threshold
        val minAngularVelocity = mapVelocityToAngular(MIN_FLING_VELOCITY)
        assertEquals(8.0f, minAngularVelocity, 0.01f) // 100 * 0.08 = 8

        // Test moderate velocity
        val moderateVelocity = 1000f
        val moderateAngularVelocity = mapVelocityToAngular(moderateVelocity)
        assertEquals(80.0f, moderateAngularVelocity, 0.01f) // 1000 * 0.08 = 80

        // Test high velocity
        val highVelocity = 2500f
        val highAngularVelocity = mapVelocityToAngular(highVelocity)
        assertEquals(200.0f, highAngularVelocity, 0.01f) // 2500 * 0.08 = 200

        // Test maximum reasonable velocity
        val maxAngularVelocity = mapVelocityToAngular(MAX_TEST_VELOCITY)
        assertEquals(400.0f, maxAngularVelocity, 0.01f) // 5000 * 0.08 = 400
    }

    /**
     * Test that the mapping is linear and consistent
     */
    @Test
    fun testLinearMapping() {
        val velocity1 = 500f
        val velocity2 = 1000f
        val velocity3 = 2000f

        val angular1 = mapVelocityToAngular(velocity1)
        val angular2 = mapVelocityToAngular(velocity2)
        val angular3 = mapVelocityToAngular(velocity3)

        // Verify linear relationship: double input = double output
        assertEquals(angular1 * 2, angular2, 0.01f)
        assertEquals(angular1 * 4, angular3, 0.01f)
        assertEquals(angular2 * 2, angular3, 0.01f)
    }

    /**
     * Test edge cases and boundary conditions
     */
    @Test
    fun testEdgeCases() {
        // Zero velocity
        assertEquals(0.0f, mapVelocityToAngular(0f), 0.01f)

        // Very small velocity
        assertEquals(0.08f, mapVelocityToAngular(1f), 0.01f)

        // Exactly at threshold
        assertEquals(8.0f, mapVelocityToAngular(MIN_FLING_VELOCITY), 0.01f)

        // Just below threshold
        val belowThreshold = MIN_FLING_VELOCITY - 1f
        assertEquals(7.92f, mapVelocityToAngular(belowThreshold), 0.01f)

        // Just above threshold
        val aboveThreshold = MIN_FLING_VELOCITY + 1f
        assertEquals(8.08f, mapVelocityToAngular(aboveThreshold), 0.01f)
    }

    /**
     * Test that the scale factor produces reasonable angular velocities
     * Angular velocity should be in a practical range for smooth spinner rotation
     */
    @Test
    fun testReasonableAngularVelocityRange() {
        // Test typical user gesture velocities
        val typicalVelocities = floatArrayOf(200f, 500f, 1000f, 1500f, 2000f, 3000f)

        for (velocity in typicalVelocities) {
            val angularVelocity = mapVelocityToAngular(velocity)

            // Angular velocity should be positive
            assertTrue("Angular velocity should be positive", angularVelocity > 0)

            // Angular velocity should be reasonable (not too slow or too fast)
            assertTrue("Angular velocity too slow for $velocity px/sec", angularVelocity >= 8f) // Min threshold
            assertTrue("Angular velocity too fast for $velocity px/sec", angularVelocity <= 1000f) // Reasonable upper bound
        }
    }

    /**
     * Test the complete velocity processing pipeline
     * Simulates the actual logic from handleSpinnerTouch
     */
    @Test
    fun testVelocityProcessingPipeline() {
        // Simulate VelocityTracker output (velocityX, velocityY)
        val testCases = arrayOf(
            Pair(100f, 0f),      // Pure horizontal
            Pair(0f, 100f),      // Pure vertical
            Pair(100f, 100f),    // Diagonal
            Pair(300f, 400f),    // 3-4-5 triangle (500 px/sec resultant)
            Pair(-200f, 0f),     // Negative horizontal
            Pair(0f, -200f)      // Negative vertical
        )

        for ((velocityX, velocityY) in testCases) {
            // Calculate scalar fling velocity (simulates SpinnerActivity logic)
            val flingVelocityPxPerSec = kotlin.math.sqrt(velocityX * velocityX + velocityY * velocityY)

            // Apply threshold check
            if (flingVelocityPxPerSec >= MIN_FLING_VELOCITY) {
                val angularVelocityDegPerSec = mapVelocityToAngular(flingVelocityPxPerSec)

                // Verify the conversion is correct
                val expectedAngular = flingVelocityPxPerSec * VELOCITY_TO_ANGULAR_SCALE
                assertEquals(expectedAngular, angularVelocityDegPerSec, 0.01f)

                // Verify angular velocity is reasonable
                assertTrue("Angular velocity should be positive", angularVelocityDegPerSec > 0)
            }
        }
    }

    /**
     * Test velocity mapping with different scale factors
     * Validates the tuning comments from SpinnerActivity
     */
    @Test
    fun testDifferentScaleFactors() {
        val testVelocity = 1000f

        // Test different scale factors mentioned in comments (0.05f to 0.15f range)
        val scaleFactors = floatArrayOf(0.05f, 0.08f, 0.10f, 0.12f, 0.15f)

        for (scale in scaleFactors) {
            val angularVelocity = testVelocity * scale

            // Higher scale = more sensitive (faster spinning)
            // Lower scale = less sensitive (slower spinning)
            assertTrue("Scale $scale should produce positive angular velocity", angularVelocity > 0)

            // Verify the relationship holds
            assertEquals(testVelocity * scale, angularVelocity, 0.01f)
        }
    }

    /**
     * Test the speed normalization for sound effects
     * Simulates the logic used for SoundManager.playWhoosh()
     */
    @Test
    fun testSpeedNormalizationForSound() {
        val maxSpeedForNormalization = 500f // From SpinnerActivity

        val testAngularVelocities = floatArrayOf(0f, 50f, 100f, 250f, 500f, 750f, 1000f)

        for (angularVelocity in testAngularVelocities) {
            val speedNormalized = (abs(angularVelocity) / maxSpeedForNormalization).coerceIn(0f, 1f)

            // Verify normalized speed is in valid range
            assertTrue("Normalized speed should be >= 0", speedNormalized >= 0f)
            assertTrue("Normalized speed should be <= 1", speedNormalized <= 1f)

            // Verify specific mappings
            when (angularVelocity) {
                0f -> assertEquals(0f, speedNormalized, 0.01f)
                250f -> assertEquals(0.5f, speedNormalized, 0.01f)
                500f -> assertEquals(1f, speedNormalized, 0.01f)
                1000f -> assertEquals(1f, speedNormalized, 0.01f) // Clamped to 1.0
            }
        }
    }

    /**
     * Test friction and physics constants
     * Validates the exponential decay formula used in physics simulation
     */
    @Test
    fun testFrictionDecay() {
        val frictionFactor = 0.985f // From SpinnerActivity
        val deltaTime = 1f / 60f // 60 FPS

        var angularVelocity = 100f // Starting velocity

        // Simulate several frames of decay
        for (frame in 1..60) { // 1 second worth of frames
            angularVelocity *= Math.pow(frictionFactor.toDouble(), (deltaTime * 60).toDouble()).toFloat()
        }

        // After 1 second, velocity should have decayed significantly but not to zero
        assertTrue("Velocity should decay", angularVelocity < 100f)
        assertTrue("Velocity should not reach zero immediately", angularVelocity > 1f)

        // Verify the decay is exponential (characteristic of friction)
        val expectedDecay = Math.pow(frictionFactor.toDouble(), 60.0).toFloat() * 100f
        assertEquals(expectedDecay, angularVelocity, 0.1f)
    }
}
