// LocalOnlyWebView.kt

package com.music.localonly

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

/**
 * true when a WebView request must not leave the phone in local-only mode.
 * data:, blob: and about: requests stay on the device, so they are not refused.
 */
fun WebResourceRequest.blockedByLocalOnly(): Boolean {
    val scheme = url?.scheme?.lowercase() ?: return false
    if (scheme != "http" && scheme != "https") return false
    return LocalOnly.isBlocked(url.toString(), method ?: "GET")
}

/** the empty answer a WebView gets for a refused request */
fun blockedWebResponse(): WebResourceResponse = WebResourceResponse(
    "text/plain",
    "utf-8",
    403,
    "Blocked in local-only mode",
    emptyMap(),
    ByteArrayInputStream(ByteArray(0)),
)
