package com.example.grapevines

import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity

abstract class LoggingActivity : ComponentActivity() {
    private val instance = "${javaClass.simpleName}@${System.identityHashCode(this).toString(16)}"

    protected fun logEvent(event: String) {
        Log.i("GrapeLifecycle", "$instance $event")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val orientation = when (resources.configuration.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> "landscape"
            Configuration.ORIENTATION_PORTRAIT -> "portrait"
            else -> "undefined"
        }
        logEvent("onCreate restored=${savedInstanceState != null} orientation=$orientation")
    }

    override fun onStart() {
        super.onStart()
        logEvent("onStart")
    }

    override fun onResume() {
        super.onResume()
        logEvent("onResume")
    }

    override fun onPause() {
        logEvent("onPause")
        super.onPause()
    }

    override fun onStop() {
        logEvent("onStop")
        super.onStop()
    }

    override fun onRestart() {
        super.onRestart()
        logEvent("onRestart")
    }

    override fun onDestroy() {
        logEvent("onDestroy finishing=$isFinishing changingConfig=$isChangingConfigurations")
        super.onDestroy()
    }
}
