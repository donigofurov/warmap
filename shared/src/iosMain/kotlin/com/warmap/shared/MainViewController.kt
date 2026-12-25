package com.warmap.shared

import androidx.compose.ui.window.ComposeUIViewController
import com.warmap.shared.sync.AuthDeepLinkBus
import com.warmap.shared.ui.WarMapApp

fun MainViewController() = ComposeUIViewController { WarMapApp() }

fun handleDeepLink(uri: String) {
    AuthDeepLinkBus.deliverUri(uri)
}
