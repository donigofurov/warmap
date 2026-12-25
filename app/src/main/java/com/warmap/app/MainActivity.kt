package com.warmap.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.warmap.shared.sync.AndroidPlatformContext
import com.warmap.shared.sync.AuthDeepLinkBus
import com.warmap.shared.ui.WarMapApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidPlatformContext.appContext = applicationContext
        intent?.data?.toString()?.let { AuthDeepLinkBus.deliverUri(it) }
        enableEdgeToEdge()
        setContent {
            WarMapApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.toString()?.let { AuthDeepLinkBus.deliverUri(it) }
    }
}
