package com.warmap.shared.sync

import android.content.Context
import android.content.Intent
import android.net.Uri

object AndroidPlatformContext {
    var appContext: Context? = null
}

actual object PlatformStorage {
    private const val PREFS_NAME = "warmap_kmp_prefs"

    private fun prefs() = AndroidPlatformContext.appContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    actual fun getString(key: String): String? = prefs()?.getString(key, null)

    actual fun putString(key: String, value: String) {
        prefs()?.edit()?.putString(key, value)?.apply()
    }

    actual fun remove(key: String) {
        prefs()?.edit()?.remove(key)?.apply()
    }
}

actual fun openExternalUrl(url: String) {
    val ctx = AndroidPlatformContext.appContext ?: return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(intent)
}
