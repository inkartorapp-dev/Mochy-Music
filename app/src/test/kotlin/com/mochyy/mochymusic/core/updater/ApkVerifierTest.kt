// ApkVerifierTest.kt

package com.mochyy.mochymusic.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApkVerifierTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun nameFor(raw: String?) = ApkVerifier.safeApkFileIn(folder.root, raw)

    @Test
    fun pathsInTheNameAreStrippedToTheFilename() {
        assertEquals("evil.apk", nameFor("../../evil.apk").name)
        assertEquals("x.apk", nameFor("..\\..\\x.apk").name)
        assertEquals(folder.root.canonicalPath, nameFor("../../evil.apk").parentFile.canonicalPath)
    }

    @Test
    fun hiddenAndEmptyNamesGetAVisibleApk() {
        assertEquals("hidden.apk", nameFor(".hidden").name)
        assertEquals("mochy-update.apk", nameFor(null).name)
        assertEquals("mochy-update.apk", nameFor("").name)
    }

    @Test
    fun oddCharactersAreReplacedAndLongNamesCut() {
        assertEquals("a_b_c.apk", nameFor("a b*c.apk").name)
        val long = nameFor("x".repeat(500) + ".apk").name
        assertTrue(long.length <= 120 + ".apk".length)
        assertTrue(long.endsWith(".apk"))
    }

    @Test
    fun onlyHttpsGitHubReleaseUrlsAreAllowed() {
        assertFalse(ApkVerifier.isAllowedUpdateUrl("http://github.com/owner/repo/releases/download/v1/app.apk"))
        assertFalse(ApkVerifier.isAllowedUpdateUrl("https://example.com/owner/repo/releases/download/v1/app.apk"))
        assertFalse(ApkVerifier.isAllowedUpdateUrl("https://user:pass@github.com/owner/repo/releases/download/v1/app.apk"))
        assertFalse(ApkVerifier.isAllowedUpdateUrl("not a url"))
    }
}
