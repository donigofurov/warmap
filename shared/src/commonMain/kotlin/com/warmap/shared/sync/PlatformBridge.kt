package com.warmap.shared.sync

import kotlinx.coroutines.flow.MutableStateFlow

expect object PlatformStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

expect fun openExternalUrl(url: String)

data class MobileAuthCallback(val token: String, val email: String)

object AuthDeepLinkBus {
    val incomingAuth = MutableStateFlow<MobileAuthCallback?>(null)

    fun deliverUri(uri: String) {
        if (!uri.startsWith("warmap://auth")) return
        val query = uri.substringAfter('?', "")
        if (query.isEmpty()) return
        val params = query.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else pair.substring(0, idx) to decodePercent(pair.substring(idx + 1))
        }.toMap()
        val token = params["token"].orEmpty()
        val email = params["email"].orEmpty()
        if (token.isNotBlank()) {
            incomingAuth.value = MobileAuthCallback(token, email)
        }
    }

    private fun decodePercent(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '+') {
                sb.append(' ')
                i++
            } else if (ch == '%' && i + 2 < s.length) {
                val hex = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    sb.append(hex.toChar())
                    i += 3
                } else {
                    sb.append(ch)
                    i++
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}
