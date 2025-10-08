package com.kasamoke.spyn

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log

/**
 * Sound manager for spinner app
 * Handles short sound effects via SoundPool and ambient loops via MediaPlayer
 * Supports pitch variation, muting, and proper lifecycle management
 */
class SoundManager {

    companion object {
        private const val TAG = "SoundManager"
        private const val MAX_STREAMS = 5 // Maximum concurrent sound streams

        // Playback rate mapping for speed-based pitch variation
        private const val MIN_PLAYBACK_RATE = 0.7f // Slowest pitch
        private const val MAX_PLAYBACK_RATE = 1.6f // Fastest pitch
    }

    // SoundPool for short effects
    private var soundPool: SoundPool? = null
    private var soundPoolLoaded = false

    // MediaPlayer for ambient loop
    private var ambientPlayer: MediaPlayer? = null
    private var isAmbientPlaying = false

    // Sound IDs for loaded sounds
    private var whooshSoundId = -1
    private var chimeSoundId = -1

    // Mute state
    private var isMuted = false

    // Context reference for resource access
    private var context: Context? = null

    /**
     * Initialize the sound manager with context
     * Call this from Activity.onCreate() or similar
     */
    fun init(context: Context) {
        this.context = context
        initializeSoundPool()
        loadSoundEffects()
        Log.d(TAG, "SoundManager initialized")
    }

    /**
     * Initialize SoundPool for short sound effects
     */
    private fun initializeSoundPool() {
        // Create audio attributes for game audio
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Create SoundPool with modern API
        soundPool = SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(audioAttributes)
            .build()

        // Set load completion listener
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                soundPoolLoaded = true
                Log.d(TAG, "SoundPool loaded sample ID: $sampleId")
            } else {
                Log.e(TAG, "Failed to load SoundPool sample ID: $sampleId, status: $status")
            }
        }
    }

    /**
     * Load sound effects from res/raw
     * NOTE: Place sound files in app/src/main/res/raw/ directory:
     * - whoosh1.wav (short whoosh sound for spinning)
     * - chime1.wav (short chime sound for stops/impacts)
     * - ambient_loop.mp3 (long ambient background loop)
     */
    private fun loadSoundEffects() {
        context?.let { ctx ->
            soundPool?.let { pool ->
                try {
                    // Try to load whoosh sound - check if resource exists
                    val whooshResId = ctx.resources.getIdentifier("whoosh1", "raw", ctx.packageName)
                    if (whooshResId != 0) {
                        whooshSoundId = pool.load(ctx, whooshResId, 1)
                    } else {
                        Log.w(TAG, "whoosh1.wav not found in res/raw directory")
                        whooshSoundId = -1
                    }

                    // Try to load chime sound - check if resource exists
                    val chimeResId = ctx.resources.getIdentifier("chime1", "raw", ctx.packageName)
                    if (chimeResId != 0) {
                        chimeSoundId = pool.load(ctx, chimeResId, 1)
                    } else {
                        Log.w(TAG, "chime1.wav not found in res/raw directory")
                        chimeSoundId = -1
                    }

                    Log.d(TAG, "Sound effects loading started")
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading sound effects: ${e.message}")
                    Log.w(TAG, "Make sure sound files exist in res/raw directory")
                    whooshSoundId = -1
                    chimeSoundId = -1
                }
            }
        }
    }

    /**
     * Play whoosh sound with speed-based pitch variation
     * @param speedNormalized Speed value from 0.0 (stopped) to 1.0 (max speed)
     *        Maps to playback rate from 0.7 to 1.6 for natural pitch variation
     */
    fun playWhoosh(speedNormalized: Float) {
        if (isMuted || !soundPoolLoaded || whooshSoundId == -1) return

        soundPool?.let { pool ->
            // Map normalized speed (0..1) to playback rate (0.7..1.6)
            val playbackRate = MIN_PLAYBACK_RATE +
                (speedNormalized.coerceIn(0f, 1f) * (MAX_PLAYBACK_RATE - MIN_PLAYBACK_RATE))

            // Play with speed-based pitch variation
            // Parameters: soundID, leftVolume, rightVolume, priority, loop, rate
            pool.play(
                whooshSoundId,
                1.0f, // Left volume
                1.0f, // Right volume
                1,    // Priority
                0,    // Loop (0 = no loop)
                playbackRate // Playback rate for pitch effect
            )

            Log.d(TAG, "Playing whoosh at rate: $playbackRate (speed: $speedNormalized)")
        }
    }

    /**
     * Play chime sound (for spinner stops, impacts, etc.)
     */
    fun playChime() {
        if (isMuted || !soundPoolLoaded || chimeSoundId == -1) return

        soundPool?.let { pool ->
            pool.play(chimeSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            Log.d(TAG, "Playing chime sound")
        }
    }

    /**
     * Start playing ambient loop (rain, tibetan bowl, etc.)
     * Uses MediaPlayer for long-duration audio with seamless looping
     */
    fun startAmbient() {
        if (isMuted || isAmbientPlaying) return

        context?.let { ctx ->
            try {
                // Release any existing player
                stopAmbient()

                // Check if ambient loop resource exists
                val ambientResId = ctx.resources.getIdentifier("ambient_loop", "raw", ctx.packageName)
                if (ambientResId == 0) {
                    Log.w(TAG, "ambient_loop.mp3 not found in res/raw directory")
                    return
                }

                // Create new MediaPlayer for ambient loop
                ambientPlayer = MediaPlayer.create(ctx, ambientResId)?.apply {
                    isLooping = true // Seamless loop
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )

                    // Set volume lower for ambient background
                    setVolume(0.6f, 0.6f)

                    // Start playback
                    start()
                    isAmbientPlaying = true

                    Log.d(TAG, "Ambient loop started")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error starting ambient loop: ${e.message}")
                Log.w(TAG, "Make sure ambient_loop.mp3 exists in res/raw directory")
                ambientPlayer = null
                isAmbientPlaying = false
            }
        }
    }

    /**
     * Stop ambient loop playback
     */
    fun stopAmbient() {
        ambientPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
                Log.d(TAG, "Ambient loop stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping ambient player: ${e.message}")
            }
        }
        ambientPlayer = null
        isAmbientPlaying = false
    }

    /**
     * Set mute state for all sounds
     * @param muted true to mute all sounds, false to unmute
     */
    fun setMuted(muted: Boolean) {
        isMuted = muted

        // Stop ambient if muting
        if (muted && isAmbientPlaying) {
            stopAmbient()
        }

        Log.d(TAG, "Sound muted: $muted")
    }

    /**
     * Check if sounds are currently muted
     */
    fun isMuted(): Boolean = isMuted

    /**
     * Pause ambient audio (call from Activity.onPause())
     */
    fun pauseAmbient() {
        ambientPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                Log.d(TAG, "Ambient paused")
            }
        }
    }

    /**
     * Resume ambient audio (call from Activity.onResume())
     */
    fun resumeAmbient() {
        if (!isMuted && isAmbientPlaying) {
            ambientPlayer?.let { player ->
                try {
                    player.start()
                    Log.d(TAG, "Ambient resumed")
                } catch (e: Exception) {
                    Log.e(TAG, "Error resuming ambient: ${e.message}")
                    // Try to restart if resume fails
                    startAmbient()
                }
            }
        }
    }

    /**
     * Clean up resources (call from Activity.onDestroy())
     */
    fun release() {
        // Release SoundPool
        soundPool?.release()
        soundPool = null
        soundPoolLoaded = false

        // Release MediaPlayer
        stopAmbient()

        // Clear context reference
        context = null

        Log.d(TAG, "SoundManager released")
    }
}
