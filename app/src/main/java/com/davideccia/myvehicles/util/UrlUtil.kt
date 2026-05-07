package com.davideccia.myvehicles.util

import android.util.Patterns

fun isValidUrl(url: String): Boolean {
    if (url.isBlank()) return false
    if (!url.startsWith("http://") && !url.startsWith("https://")) return false
    return Patterns.WEB_URL.matcher(url).matches()
}
