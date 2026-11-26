// CastCertificatePins.kt

package com.mochyy.mochymusic.cast

import android.content.Context
import java.security.MessageDigest
import java.security.cert.X509Certificate

/**
 * The certificate fingerprint each Chromecast showed the first time it was connected to, keyed by its
 * discovery id. Used by [CastCertificateTrust] so a later, different certificate is refused.
 */
class CastCertificatePins(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    fun pinned(deviceId: String): String? = prefs.getString(deviceId, null)

    fun pin(deviceId: String, sha256: String) {
        prefs.edit().putString(deviceId, sha256.lowercase()).apply()
    }

    fun forget(deviceId: String) {
        prefs.edit().remove(deviceId).apply()
    }

    companion object {
        private const val PrefsName = "cast_certificate_pins"

        /** the SHA-256 of the whole certificate, as lowercase hex */
        fun fingerprint(certificate: X509Certificate): String =
            MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
