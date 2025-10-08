package com.kasamoke.spyn

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.Choreographer
import android.view.MotionEvent
import android.view.VelocityTracker
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Main spinner activity for the Spyn application
 * Handles spinner physics, animation, and user interactions
 */

class SpinnerActivity : AppCompatActivity() {

    // View references
    private lateinit var spinnerImageView: ImageView
    private lateinit var particleView: ParticleView
    private lateinit var settingsButton: MaterialButton
    private lateinit var auraView: ImageView

    // Sound management
    private lateinit var soundManager: SoundManager

    // Haptic feedback management
    private lateinit var hapticsHelper: HapticsHelper

    // Preferences management
    private lateinit var preferencesManager: PreferencesManager

    // Progress tracking management
    private lateinit var progressManager: ProgressManager

    // Physics variables for spinner behavior
    private var angularVelocity: Float = 0f
    private var currentRotation: Float = 0f
    private var isSpinning: Boolean = false

    // Physics constants - tunable for different feels
    private val FRICTION_FACTOR = 0.985f // Friction decay per second (0.98-0.99 for dreamy feel)
    private val STOP_THRESHOLD = 5f // Angular velocity threshold to stop spinning (deg/sec)
    private val VELOCITY_TO_ANGULAR_SCALE = 0.08f // Converts px/sec to degrees/sec
    private val MIN_FLING_VELOCITY = 100f // Minimum velocity threshold in px/sec

    // Animation and timing
    private var lastFrameTime: Long = 0L

    // Touch handling variables
    private var velocityTracker: VelocityTracker? = null
    private val choreographer = Choreographer.getInstance()
    private var frameCallback: Choreographer.FrameCallback? = null

    // State flags / cached settings
    private var particlesEnabled: Boolean = true
    private var currentDesign: String = "ZenLotus"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_spinner)

        initializeViews()
        initializeSoundManager()
        initializeHapticsHelper()
        initializePreferencesManager()
        initializeProgressManager()
        initializeParticleSystem()
        setupPhysics()
        observeSettings()
    }

    /**
     * Initialize all view references
     */
    private fun initializeViews() {
        spinnerImageView = findViewById(R.id.spinnerImageView)
        particleView = findViewById(R.id.particleView)
        settingsButton = findViewById(R.id.settingsButton)
        auraView = findViewById(R.id.auraView)

        // Add touch handlers for spinner interaction
        spinnerImageView.setOnTouchListener { _, event -> handleSpinnerTouch(event) }

        // Add settings button click handler
        settingsButton.setOnClickListener { openSettings() }
    }

    /**
     * Initialize the particle view system
     */
    private fun initializeParticleSystem() {
        // Clear any existing particles
        particleView.clearParticles()

        // Set particle color based on theme (can be customized)
        particleView.setParticleColor(0xFF4CAF50.toInt()) // Green glow

        // TODO: Configure particle system parameters
        // - Particle colors based on theme
        // - Emission rate based on angular velocity
        // - Trail length and fade properties
    }

    /**
     * Setup physics simulation parameters
     */
    private fun setupPhysics() {
        // Initialize physics state
        angularVelocity = 0f
        currentRotation = 0f
        isSpinning = false
        lastFrameTime = 0L
    }

    /**
     * Update particle effects based on spinner state
     * Called each frame during animation to create trailing particle effects
     */
    private fun updateParticleEffects() {
        if (!particlesEnabled) return
        val spinnerCenterX = spinnerImageView.x + spinnerImageView.width / 2f
        val spinnerCenterY = spinnerImageView.y + spinnerImageView.height / 2f
        val spinnerRadius = spinnerImageView.width / 2f * 0.8f
        particleView.updateSpinnerProperties(spinnerCenterX, spinnerCenterY, spinnerRadius)
        particleView.update(currentRotation, abs(angularVelocity))
    }

    /**
     * Handle touch events on the spinner ImageView
     * Uses VelocityTracker to compute fling velocity and convert to angular velocity
     */
    private fun handleSpinnerTouch(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // Stop any current spinning
                stopSpinAnimation()

                // Initialize velocity tracking
                if (velocityTracker == null) {
                    velocityTracker = VelocityTracker.obtain()
                } else {
                    velocityTracker?.clear()
                }
                velocityTracker?.addMovement(event)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                // Continue tracking velocity
                velocityTracker?.addMovement(event)
                return true
            }

            MotionEvent.ACTION_UP -> {
                velocityTracker?.let { tracker ->
                    // Add final movement and compute velocity
                    tracker.addMovement(event)
                    tracker.computeCurrentVelocity(1000) // Compute in pixels per second

                    // Get velocity components
                    val velocityX = tracker.xVelocity
                    val velocityY = tracker.yVelocity

                    // Compute scalar fling velocity using Pythagorean theorem
                    val flingVelocityPxPerSec = sqrt(velocityX * velocityX + velocityY * velocityY)

                    // Convert to angular velocity if above minimum threshold
                    if (flingVelocityPxPerSec >= MIN_FLING_VELOCITY) {
                        /**
                         * Velocity mapping explanation:
                         * - VELOCITY_TO_ANGULAR_SCALE (0.08f) converts linear px/sec to rotational deg/sec
                         * - This constant can be tuned based on desired responsiveness:
                         *   - Higher values = more sensitive, faster spinning
                         *   - Lower values = less sensitive, slower spinning
                         * - Typical range: 0.05f to 0.15f
                         */
                        val angularVelocityDegPerSec = flingVelocityPxPerSec * VELOCITY_TO_ANGULAR_SCALE

                        // Start spinning with computed angular velocity
                        startSpinWithChoreographer(angularVelocityDegPerSec)
                    }

                    // Clean up velocity tracker
                    tracker.recycle()
                    velocityTracker = null
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                // Clean up on cancel
                velocityTracker?.recycle()
                velocityTracker = null
                return true
            }
        }
        return false
    }

    /**
     * Initialize sound manager
     */
    private fun initializeSoundManager() {
        soundManager = SoundManager()
        soundManager.init(this)
    }

    /**
     * Initialize haptic feedback helper
     */
    private fun initializeHapticsHelper() {
        hapticsHelper = HapticsHelper()
    }

    /**
     * Initialize preferences manager
     */
    private fun initializePreferencesManager() {
        preferencesManager = PreferencesManager(this)
    }

    /**
     * Initialize progress manager
     */
    private fun initializeProgressManager() {
        progressManager = ProgressManager(this)
    }

    /**
     * Observe settings changes and respond accordingly
     */
    private fun observeSettings() {
        // Observe all settings changes
        lifecycleScope.launch {
            preferencesManager.userSettings.collectLatest { settings ->
                // Update sound manager mute state
                soundManager.setMuted(!settings.soundEnabled)

                // Update haptics helper state
                hapticsHelper.setHapticEnabled(this@SpinnerActivity, settings.hapticsEnabled)

                // Update particle system
                particlesEnabled = settings.particlesEnabled
                if (!particlesEnabled) particleView.clearParticles() else updateParticleColors()

                // Update spinner design
                if (currentDesign != settings.spinnerDesign) {
                    currentDesign = settings.spinnerDesign
                    applySpinnerDesign(currentDesign)
                }
            }
        }
    }

    private fun isDarkMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /**
     * Update particle colors based on current theme and settings
     */
    private fun updateParticleColors() {
        val baseColor = when (currentDesign) {
            "MetalMandala" -> ContextCompat.getColor(this, R.color.onSurfaceVariant)
            "GalaxyDisk" -> ContextCompat.getColor(this, R.color.colorTertiary)
            else -> ContextCompat.getColor(this, R.color.spinner_primary)
        }
        particleView.setParticleColor(baseColor)
    }

    private fun applySpinnerDesign(design: String) {
        val drawableRes = when (design) {
            "MetalMandala" -> R.drawable.spinner_metal_mandala
            "GalaxyDisk" -> R.drawable.spinner_galaxy_disk
            else -> R.drawable.spinner_zen_lotus
        }
        spinnerImageView.setImageResource(drawableRes)
        updateParticleColors()
    }

    /**
     * Start spinning animation using Choreographer for frame-based updates
     * Safe to call multiple times - will stop any existing animation first
     * @param initialAngularVelocity Initial angular velocity in degrees per second
     */
    private fun startSpinWithChoreographer(initialAngularVelocity: Float) {
        // Stop any existing animation first (safe multiple calls)
        stopSpinAnimation()

        // Record this spin for progress tracking
        lifecycleScope.launch {
            progressManager.recordSpin()
        }

        // Initialize spin state
        angularVelocity = initialAngularVelocity
        isSpinning = true
        lastFrameTime = 0L // Will be set on first frame

        // Start sound effects for spinning
        val speedNormalized = (abs(angularVelocity) / 500f).coerceIn(0f, 1f) // Map to 0-1 range
        soundManager.playWhoosh(speedNormalized)

        // Start haptic feedback for spin start
        hapticsHelper.vibratePattern(this)

        // Create and start frame callback for animation loop
        frameCallback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (isSpinning) {
                    updateRotationFrame(frameTimeNanos)

                    // Continue animation if above threshold
                    if (abs(angularVelocity) > STOP_THRESHOLD) {
                        choreographer.postFrameCallback(this)
                    } else {
                        // Smoothly stop when below threshold
                        stopSpinAnimation()
                        onSpinStopped()
                    }
                }
            }
        }

        // Start the animation loop
        choreographer.postFrameCallback(frameCallback!!)
    }

    /**
     * Update rotation for a single frame with physics simulation
     * @param frameTimeNanos Current frame time in nanoseconds
     */
    private fun updateRotationFrame(frameTimeNanos: Long) {
        // Calculate delta time in seconds
        val deltaTimeSeconds = if (lastFrameTime == 0L) {
            1f / 60f // First frame, assume 60 FPS
        } else {
            (frameTimeNanos - lastFrameTime) / 1_000_000_000f
        }
        lastFrameTime = frameTimeNanos

        // Clamp delta time to prevent large jumps (e.g., app was paused)
        val clampedDeltaTime = deltaTimeSeconds.coerceIn(0f, 1f / 30f) // Max 30 FPS minimum

        // Update rotation based on angular velocity
        currentRotation += angularVelocity * clampedDeltaTime

        // Keep rotation within 0-360 degrees for cleaner values
        currentRotation %= 360f

        // Apply friction decay - exponential decay for smooth deceleration
        /**
         * Friction tuning guide:
         * - FRICTION_FACTOR closer to 1.0f = longer spinning, more "dreamy" feel
         * - FRICTION_FACTOR closer to 0.9f = quicker stopping, more responsive
         * - Power scaling by deltaTime*60 normalizes for 60 FPS reference
         */
        angularVelocity *= Math.pow(FRICTION_FACTOR.toDouble(), (clampedDeltaTime * 60).toDouble()).toFloat()

        // Apply rotation to the spinner view
        spinnerImageView.rotation = currentRotation

        // Update particle effects based on current state
        updateParticleEffects()

        // Play whoosh sound based on current speed (every few frames to avoid spam)
        if (frameTimeNanos % 10_000_000 == 0L) { // Every ~6 frames at 60fps
            val speedNormalized = (abs(angularVelocity) / 500f).coerceIn(0f, 1f)
            if (speedNormalized > 0.1f) { // Only play if spinning fast enough
                soundManager.playWhoosh(speedNormalized)
            }
        }

        // Provide subtle haptic feedback during fast spinning (very infrequent)
        if (frameTimeNanos % 100_000_000 == 0L && abs(angularVelocity) > 300f) { // Every ~60 frames for very fast spins
            hapticsHelper.vibrateSubtle(this)
        }

        // Adaptive aura intensity (map angular velocity 0..400 -> 0.15..0.65)
        val targetAlpha = (abs(angularVelocity) / 400f).coerceIn(0.15f, 0.65f)
        auraView.alpha = targetAlpha
    }

    /**
     * Safely stop the spinning animation and clean up resources
     * Safe to call multiple times
     */
    private fun stopSpinAnimation() {
        isSpinning = false
        angularVelocity = 0f

        // Remove frame callback safely
        frameCallback?.let { callback ->
            choreographer.removeFrameCallback(callback)
            frameCallback = null
        }

        // Cancel any ongoing haptic feedback
        hapticsHelper.cancelVibration(this)

        // Clear particle trails
        particleView.clearParticles()
    }

    /**
     * Called when spinner naturally stops (below threshold)
     * Override for custom stop behavior (sounds, haptics, etc.)
     */
    private fun onSpinStopped() {
        // Play stop sound effect
        soundManager.playChime()

        // Brief haptic feedback on stop
        hapticsHelper.vibrateShort(this)

        // Optional: Snap to nearest cardinal direction or add settle animation
        // snapToNearestPosition()
    }

    /**
     * Open settings activity
     */
    private fun openSettings() {
        val intent = Intent(this, SettingsActivity::class.java)
        startActivity(intent)
    }

    override fun onPause() {
        super.onPause()
        // Stop spinning and clean up resources when activity is paused
        stopSpinAnimation()

        // Pause ambient audio
        soundManager.pauseAmbient()

        // Clean up velocity tracker if still active
        velocityTracker?.recycle()
        velocityTracker = null
    }

    override fun onResume() {
        super.onResume()
        // Reset physics when activity resumes
        setupPhysics()

        // Resume ambient audio
        soundManager.resumeAmbient()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up sound resources
        soundManager.release()
    }
}
