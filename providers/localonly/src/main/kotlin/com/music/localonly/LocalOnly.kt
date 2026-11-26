// LocalOnly.kt

package com.music.localonly

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpSend
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.IOException

/**
 * Local-only mode: when it is on, the app talks to the network only for lyrics and metadata.
 * Streaming, cast, cloud backup, sync, scrobbling, Discord, AI and the self-updater are refused.
 *
 * Every HTTP client in the app and in the providers is built with [OkHttpClient.Builder.localOnly] or
 * [HttpClientConfig.localOnly], so the check happens at the one place each request leaves the app.
 * Off-the-shelf WebViews and raw sockets are not covered here; see the callers that use [isBlocked].
 */
object LocalOnly {
    /** on by default. The app sets this from the user's setting at start and whenever it changes. */
    @Volatile
    var enabled: Boolean = true

    // hosts a lyrics or metadata lookup may reach. A host also allows its subdomains.
    private val allowedHosts = listOf(
        // lyrics providers
        "lrclib.net",
        "musixmatch.com",
        "genius.com",
        "lyrics-api.boidu.dev",
        "api-lyrics.simpmusic.org",
        "musicfy-yt-music-server.onrender.com",
        "lyricsplus.binimum.org",
        "lyricsplus.prjktla.my.id",
        "lyrics.paxsenix.org",
        "lyrics.kugou.com",
        "mobileservice.kugou.com",
        "lrc.red",
        // Deezer: the lyrics path needs its anonymous login, and cover search uses the API
        "api.deezer.com",
        "auth.deezer.com",
        // Musixmatch's lookup: a DNS-over-HTTPS resolver and the search page it uses to find a track
        "1.1.1.1",
        "html.duckduckgo.com",
        // metadata
        "wikipedia.org",
        "wikidata.org",
        // artist images, genres and cover search
        "itunes.apple.com",
        // song recognition: the clip is sent here to be matched, the user asked for it to stay working
        "amp.shazam.com",
    )

    // Last.fm: only the read-only calls, never scrobbling, loving or signing in
    private const val LastFmHost = "ws.audioscrobbler.com"
    private val lastFmReadMethods = listOf("artist.", "album.", "track.getInfo", "track.getSimilar", "tag.")

    /** true when a request to [url] with [method] is refused right now */
    fun isBlocked(url: String, method: String = "GET"): Boolean {
        if (!enabled) return false
        val parsed = url.toHttpUrlOrNull() ?: return true
        return !isAllowed(parsed, method)
    }

    /** throws [LocalOnlyBlocked] when the request must not leave the phone */
    fun check(url: String, method: String = "GET") {
        if (isBlocked(url, method)) throw LocalOnlyBlocked(url)
    }

    internal fun isAllowed(url: HttpUrl, method: String): Boolean {
        if (!url.isHttps && url.scheme != "http") return false
        val host = url.host.lowercase().trimEnd('.')
        if (host == LastFmHost) {
            val name = url.queryParameter("method") ?: return false
            // Last.fm method names are case-insensitive
            val lower = name.lowercase()
            return method.equals("GET", ignoreCase = true) && lastFmReadMethods.any { lower.startsWith(it.lowercase()) }
        }
        return allowedHosts.any { host == it || host.endsWith(".$it") }
    }

    /** the network-level check, added to each OkHttp client as a network interceptor (so redirects are checked too) */
    val interceptor: Interceptor = Interceptor { chain ->
        val request = chain.request()
        check(request.url.toString(), request.method)
        chain.proceed(request)
    }
}

/** the request was refused by local-only mode. It is an IOException, so existing error handling copes with it. */
class LocalOnlyBlocked(url: String) : IOException("Blocked by local-only mode: ${hostOf(url)}") {
    companion object {
        private fun hostOf(url: String): String = url.toHttpUrlOrNull()?.host ?: "unknown host"
    }
}

fun OkHttpClient.Builder.localOnly(): OkHttpClient.Builder = addNetworkInterceptor(LocalOnly.interceptor)

fun HttpClientConfig<*>.localOnly() {
    install(HttpSend) {
        intercept { request ->
            LocalOnly.check(request.url.toString(), request.method.value)
            execute(request)
        }
    }
}
