package com.kasamoke.spyn

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Custom view for rendering lightweight particle trails during spinner animation
 * Optimized for hardware acceleration with efficient particle management
 */
class ParticleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Particle system constants
    private val MAX_PARTICLES = 60 // Maximum particles for performance
    private val PARTICLE_LIFETIME = 1.5f // Lifetime in seconds
    private val PARTICLE_SPEED = 50f // Base outward movement speed (px/sec)
    private val SPAWN_RATE_MULTIPLIER = 0.02f // Particles per degree of rotation
    private val MIN_SPEED_FOR_PARTICLES = 20f // Minimum angular speed to spawn particles

    // Particle pool for efficient memory management
    private val particles = mutableListOf<Particle>()
    private val particlePool = mutableListOf<Particle>()

    // Paint objects for rendering
    private val particlePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        // Additive blending for soft glow effect
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        color = 0xFF4CAF50.toInt() // Green glow - can be themed
    }

    // Spinner properties for particle spawning
    private var spinnerCenterX = 0f
    private var spinnerCenterY = 0f
    private var spinnerRadius = 100f // Will be updated when spinner is measured

    // Frame timing for smooth animation
    private var lastUpdateTime = 0L

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // Center particles around the view center (where spinner should be)
        spinnerCenterX = w / 2f
        spinnerCenterY = h / 2f
        spinnerRadius = 100f // Default radius, can be adjusted based on spinner size
    }

    /**
     * Update particle system based on spinner state
     * Call this method from SpinnerActivity each frame during animation
     *
     * @param angleDegrees Current rotation angle of the spinner
     * @param speed Angular velocity in degrees per second (absolute value)
     */
    fun update(angleDegrees: Float, speed: Float) {
        val currentTime = System.currentTimeMillis()
        val deltaTime = if (lastUpdateTime == 0L) {
            1f / 60f // First frame
        } else {
            (currentTime - lastUpdateTime) / 1000f
        }
        lastUpdateTime = currentTime

        // Spawn new particles based on spinner speed
        if (speed > MIN_SPEED_FOR_PARTICLES) {
            spawnParticles(angleDegrees, speed, deltaTime)
        }

        // Update existing particles
        updateParticles(deltaTime)

        // Trigger redraw
        invalidate()
    }

    /**
     * Spawn particles at the spinner rim based on rotation speed
     */
    private fun spawnParticles(angleDegrees: Float, speed: Float, deltaTime: Float) {
        // Calculate number of particles to spawn based on speed
        val particlesToSpawn = (speed * SPAWN_RATE_MULTIPLIER * deltaTime).toInt()

        repeat(particlesToSpawn.coerceAtMost(5)) { // Limit spawning per frame
            if (particles.size < MAX_PARTICLES) {
                val particle = getParticleFromPool()

                // Position at spinner rim with slight randomization
                val angleRad = Math.toRadians(angleDegrees.toDouble() + Random.nextFloat() * 30 - 15)
                val rimX = spinnerCenterX + cos(angleRad).toFloat() * spinnerRadius
                val rimY = spinnerCenterY + sin(angleRad).toFloat() * spinnerRadius

                particle.reset(
                    x = rimX,
                    y = rimY,
                    vx = cos(angleRad).toFloat() * PARTICLE_SPEED * (0.5f + Random.nextFloat() * 0.5f),
                    vy = sin(angleRad).toFloat() * PARTICLE_SPEED * (0.5f + Random.nextFloat() * 0.5f),
                    lifetime = PARTICLE_LIFETIME * (0.8f + Random.nextFloat() * 0.4f),
                    size = 3f + Random.nextFloat() * 4f
                )

                particles.add(particle)
            }
        }
    }

    /**
     * Update all active particles
     */
    private fun updateParticles(deltaTime: Float) {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val particle = iterator.next()

            // Update position
            particle.x += particle.vx * deltaTime
            particle.y += particle.vy * deltaTime

            // Apply slight deceleration
            particle.vx *= 0.98f
            particle.vy *= 0.98f

            // Update lifetime and alpha
            particle.life -= deltaTime
            particle.alpha = (particle.life / particle.maxLife).coerceIn(0f, 1f)

            // Remove dead particles
            if (particle.life <= 0f) {
                iterator.remove()
                returnParticleToPool(particle)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Set hardware acceleration layer type for better blending performance
        if (layerType != LAYER_TYPE_HARDWARE) {
            setLayerType(LAYER_TYPE_HARDWARE, null)
        }

        // Draw all particles
        for (particle in particles) {
            // Set alpha based on particle life
            particlePaint.alpha = (particle.alpha * 255).toInt()

            // Draw particle as a small circle
            canvas.drawCircle(particle.x, particle.y, particle.size, particlePaint)
        }
    }

    /**
     * Get a particle from the pool or create a new one
     */
    private fun getParticleFromPool(): Particle {
        return if (particlePool.isNotEmpty()) {
            particlePool.removeAt(particlePool.size - 1)
        } else {
            Particle()
        }
    }

    /**
     * Return a particle to the pool for reuse
     */
    private fun returnParticleToPool(particle: Particle) {
        if (particlePool.size < MAX_PARTICLES) {
            particlePool.add(particle)
        }
    }

    /**
     * Clear all particles (called when spinner stops)
     */
    fun clearParticles() {
        // Return all particles to pool
        for (particle in particles) {
            returnParticleToPool(particle)
        }
        particles.clear()
        invalidate()
    }

    /**
     * Update spinner properties for accurate particle positioning
     * Call this when the spinner ImageView is measured or repositioned
     */
    fun updateSpinnerProperties(centerX: Float, centerY: Float, radius: Float) {
        spinnerCenterX = centerX
        spinnerCenterY = centerY
        spinnerRadius = radius
    }

    /**
     * Set particle color theme
     */
    fun setParticleColor(color: Int) {
        particlePaint.color = color
    }

    /**
     * Data class representing a single particle
     * Optimized for memory efficiency and reuse
     */
    private class Particle {
        var x = 0f
        var y = 0f
        var vx = 0f // Velocity X
        var vy = 0f // Velocity Y
        var life = 0f // Current life
        var maxLife = 0f // Maximum lifetime
        var alpha = 1f // Current alpha
        var size = 3f // Particle size

        fun reset(x: Float, y: Float, vx: Float, vy: Float, lifetime: Float, size: Float) {
            this.x = x
            this.y = y
            this.vx = vx
            this.vy = vy
            this.life = lifetime
            this.maxLife = lifetime
            this.alpha = 1f
            this.size = size
        }
    }
}
