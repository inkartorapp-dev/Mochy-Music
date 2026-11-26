// LinkAuthTest.kt

package com.mochyy.mochymusic.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkAuthTest {
    private val credentials = LinkCredentials("phone-1", "a-shared-key-of-some-length")
    private val verifier = LinkAuth.Verifier()

    private fun keyOf(id: String): String? = if (id == "phone-1") credentials.key else null

    private fun request(
        method: String,
        path: String,
        header: String? = null,
        body: ByteArray = ByteArray(0),
        query: Map<String, String> = emptyMap(),
    ): LinkRequest {
        val headers = if (header == null) emptyMap() else mapOf(LinkAuth.Header.lowercase() to header)
        return LinkRequest(method, path, query, headers, body, "192.168.1.5")
    }

    @Test
    fun signedCallIsAcceptedOnce() {
        val header = LinkAuth.header(credentials, "POST", "/control/play", emptyMap(), byteArrayOf(1, 2))
        val call = request("POST", "/control/play", header, byteArrayOf(1, 2))

        assertEquals("phone-1", verifier.verify(call, ::keyOf))
        // the same call again is a copy, so it is refused
        assertNull(verifier.verify(call, ::keyOf))
    }

    @Test
    fun callFromAnUnknownDeviceIsRefused() {
        val header = LinkAuth.header(credentials, "GET", "/status", emptyMap(), null)
        assertNull(verifier.verify(request("GET", "/status", header)) { null })
    }

    @Test
    fun callSignedWithAnotherKeyIsRefused() {
        val header = LinkAuth.header(LinkCredentials("phone-1", "a-different-key"), "GET", "/status", emptyMap(), null)
        assertNull(verifier.verify(request("GET", "/status", header), ::keyOf))
    }

    @Test
    fun changedBodyOrPathIsRefused() {
        val header = LinkAuth.header(credentials, "POST", "/control/play", emptyMap(), byteArrayOf(1, 2))

        assertNull(LinkAuth.Verifier().verify(request("POST", "/control/play", header, byteArrayOf(9, 9)), ::keyOf))
        assertNull(LinkAuth.Verifier().verify(request("POST", "/control/skip", header, byteArrayOf(1, 2)), ::keyOf))
    }

    @Test
    fun missingHeaderIsRefused() {
        assertNull(verifier.verify(request("GET", "/status"), ::keyOf))
    }

    @Test
    fun signedPlaybackLinkWorksOnlyForFileRoutes() {
        val expiresAt = System.currentTimeMillis() + 60_000L
        val query = LinkAuth.parseQuery(LinkAuth.signedQuery(credentials, "/file/abc", expiresAt))

        assertEquals("phone-1", verifier.verify(LinkRequest("GET", "/file/abc", query, emptyMap(), ByteArray(0), "10.0.0.2"), ::keyOf))
        // the same link is no good for any other route
        assertNull(LinkAuth.Verifier().verify(LinkRequest("GET", "/control/play", query, emptyMap(), ByteArray(0), "10.0.0.2"), ::keyOf))
        // nor for a write
        assertNull(LinkAuth.Verifier().verify(LinkRequest("POST", "/file/abc", query, emptyMap(), ByteArray(0), "10.0.0.2"), ::keyOf))
    }

    @Test
    fun expiredPlaybackLinkIsRefused() {
        val expiredAt = System.currentTimeMillis() - 1_000L
        val query = LinkAuth.parseQuery(LinkAuth.signedQuery(credentials, "/file/abc", expiredAt))

        assertNull(verifier.verify(LinkRequest("GET", "/file/abc", query, emptyMap(), ByteArray(0), "10.0.0.2"), ::keyOf))
    }
}
