// LocalOnlyTest.kt

package com.music.localonly

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalOnlyTest {
    @Before
    fun on() {
        LocalOnly.enabled = true
    }

    @After
    fun reset() {
        LocalOnly.enabled = true
    }

    @Test
    fun lyricsAndMetadataAreAllowed() {
        assertFalse(LocalOnly.isBlocked("https://lrclib.net/api/get?track_name=x"))
        assertFalse(LocalOnly.isBlocked("https://apic.musixmatch.com/ws/1.1/track.search"))
        assertFalse(LocalOnly.isBlocked("https://en.wikipedia.org/w/api.php?action=query"))
        assertFalse(LocalOnly.isBlocked("https://lyrics.paxsenix.org/apple-music/search"))
        assertFalse(LocalOnly.isBlocked("https://auth.deezer.com/login/anonymous"))
        assertFalse(LocalOnly.isBlocked("https://itunes.apple.com/search?term=x"))
        assertFalse(LocalOnly.isBlocked("https://amp.shazam.com/discovery/v5/en/US/android/-/tag/x"))
    }

    @Test
    fun streamingCastCloudSyncAndUpdatesAreBlocked() {
        assertTrue(LocalOnly.isBlocked("https://music.youtube.com/youtubei/v1/player"))
        assertTrue(LocalOnly.isBlocked("https://open.spotify.com/playlist/abc"))
        assertTrue(LocalOnly.isBlocked("https://api.dropboxapi.com/2/files/upload"))
        assertTrue(LocalOnly.isBlocked("https://discord.com/api/v10/users/@me"))
        assertTrue(LocalOnly.isBlocked("https://api.github.com/repos/x/y/releases"))
        assertTrue(LocalOnly.isBlocked("https://openrouter.ai/api/v1/chat/completions"))
        assertTrue(LocalOnly.isBlocked("https://i.ytimg.com/vi/x/hq720.jpg"))
        assertTrue(LocalOnly.isBlocked("https://rss.applemarketingtools.com/api/v2/us/music/most-played/20/albums.json"))
        assertTrue(LocalOnly.isBlocked("https://raw.githubusercontent.com/x/y/main/catalog.json"))
    }

    @Test
    fun hostLookalikesAreBlocked() {
        // a suffix match must be a real subdomain, not any host that ends in the same letters
        assertTrue(LocalOnly.isBlocked("https://evillrclib.net/x"))
        assertTrue(LocalOnly.isBlocked("https://lrclib.net.attacker.example/x"))
    }

    @Test
    fun lastFmReadsAllowedButScrobblingIsNot() {
        assertFalse(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=artist.getinfo&artist=x"))
        assertFalse(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=track.getinfo&track=x"))
        assertFalse(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=Artist.getInfo&artist=x"))
        assertTrue(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=track.scrobble"))
        assertTrue(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=auth.getMobileSession"))
        assertTrue(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=track.love"))
        // a read-only method sent as a POST is still refused
        assertTrue(LocalOnly.isBlocked("https://ws.audioscrobbler.com/2.0/?method=artist.getinfo", "POST"))
    }

    @Test
    fun malformedAndNonWebAddressesAreBlocked() {
        assertTrue(LocalOnly.isBlocked("not a url"))
        assertTrue(LocalOnly.isBlocked("ftp://lrclib.net/x"))
    }

    @Test
    fun turningItOffAllowsEverything() {
        LocalOnly.enabled = false
        assertFalse(LocalOnly.isBlocked("https://music.youtube.com/youtubei/v1/player"))
        assertFalse(LocalOnly.isBlocked("not a url"))
    }

    @Test(expected = LocalOnlyBlocked::class)
    fun checkThrowsForBlockedRequests() {
        LocalOnly.check("https://music.youtube.com/x")
    }
}
