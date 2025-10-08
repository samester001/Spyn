package com.kasamoke.spyn

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Launcher activity that immediately redirects to SpinnerActivity
 * This acts as the entry point defined in AndroidManifest.xml
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Immediately launch SpinnerActivity and finish this one
        startActivity(Intent(this, SpinnerActivity::class.java))
        finish()
    }
}
