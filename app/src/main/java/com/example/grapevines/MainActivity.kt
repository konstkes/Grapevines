package com.example.grapevines

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.grapevines.ui.catalog.WineCatalog
import com.example.grapevines.ui.theme.GrapevinesTheme

class MainActivity : LoggingActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CatalogSyncWorker.schedule(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GrapevinesTheme {
                WineCatalog(
                    onRestart = { recreate() },
                    onRouteChanged = { logEvent("route=$it") }
                )
            }
        }
    }
}
