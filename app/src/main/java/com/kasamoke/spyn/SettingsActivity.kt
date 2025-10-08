package com.kasamoke.spyn

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceFragmentCompat
import kotlinx.coroutines.launch

/**
 * Settings activity that hosts the preferences fragment
 */
class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // Set up action bar
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.settings_title)
        }

        // Load preferences fragment
        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.settings_container, SettingsFragment())
                .commit()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

/**
 * PreferenceFragment that handles all app settings
 * Integrates with DataStore for modern preference management
 */
class SettingsFragment : PreferenceFragmentCompat() {

    private lateinit var preferencesManager: PreferencesManager
    private lateinit var hapticsHelper: HapticsHelper

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)

        // Initialize managers
        preferencesManager = PreferencesManager(requireContext())
        hapticsHelper = HapticsHelper()

        setupPreferenceListeners()
    }

    /**
     * Set up listeners for preference changes
     */
    private fun setupPreferenceListeners() {
        // Test haptics preference
        findPreference<androidx.preference.Preference>("test_haptics")?.setOnPreferenceClickListener {
            hapticsHelper.testHapticFeedback(requireContext())
            true
        }

        // Sound preference listener
        findPreference<androidx.preference.SwitchPreferenceCompat>("switch_sound")?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as Boolean
            // Update DataStore asynchronously
            lifecycleScope.launch {
                preferencesManager.setSoundEnabled(enabled)
            }
            true
        }

        // Haptics preference listener
        findPreference<androidx.preference.SwitchPreferenceCompat>("switch_haptics")?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as Boolean
            lifecycleScope.launch {
                preferencesManager.setHapticsEnabled(enabled)
            }
            // Test haptic feedback if enabling
            if (enabled) {
                hapticsHelper.vibrateShort(requireContext())
            }
            true
        }

        // Particles preference listener
        findPreference<androidx.preference.SwitchPreferenceCompat>("switch_particles")?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as Boolean
            lifecycleScope.launch {
                preferencesManager.setParticlesEnabled(enabled)
            }
            true
        }

        // Spinner design preference listener
        findPreference<androidx.preference.ListPreference>("spinner_design")?.setOnPreferenceChangeListener { _, newValue ->
            val design = newValue as String
            lifecycleScope.launch {
                preferencesManager.setSpinnerDesign(design)
            }
            true
        }
    }
}
