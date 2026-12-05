/**
 *     Goodtime Productivity
 *     Copyright (C) Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.foxio.focus.updater

import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoxioUpdateCheckerTest {
    @Test
    fun `semver comparison orders 1_10_0 above 1_9_0 and final release above prerelease`() {
        assertTrue(FoxioUpdateVerifier.isNewerVersion(current = "1.9.0", candidate = "1.10.0"))
        assertTrue(FoxioUpdateVerifier.isNewerVersion(current = "v3.3.0", candidate = "v3.4.0"))
        assertTrue(FoxioUpdateVerifier.isNewerVersion(current = "3.4.0-beta1", candidate = "3.4.0"))
        assertFalse(FoxioUpdateVerifier.isNewerVersion(current = "3.4.0", candidate = "3.4.0-beta2"))
        assertFalse(FoxioUpdateVerifier.isNewerVersion(current = "3.4.0", candidate = "3.3.9"))
    }

    @Test
    fun `selects arm64 asset over universal when device supports arm64`() {
        val assets =
            listOf(
                ReleaseAsset("foxio-armeabi-v7a-release.apk", "https://example.com/v7.apk", 5_000_000L),
                ReleaseAsset("foxio-arm64-v8a-release.apk", "https://example.com/arm64.apk", 6_000_000L),
                ReleaseAsset("foxio-universal-release.apk", "https://example.com/uni.apk", 9_000_000L),
            )
        val pickedArm64 = FoxioUpdateVerifier.selectBestAsset(assets, supportedAbis = listOf("arm64-v8a", "armeabi-v7a"))
        assertEquals("foxio-arm64-v8a-release.apk", pickedArm64?.name)

        val pickedUniversalFallback = FoxioUpdateVerifier.selectBestAsset(assets, supportedAbis = listOf("x86_64"))
        assertEquals("foxio-universal-release.apk", pickedUniversalFallback?.name)
    }

    @Test
    fun `sha256 mismatch rejects artifact and deletes cached apk`() {
        val tmpApk = File.createTempFile("foxio-upd-", ".apk")
        tmpApk.writeText("fake-apk-bytes")
        val actualSha =
            MessageDigest
                .getInstance("SHA-256")
                .digest(tmpApk.readBytes())
                .joinToString("") { "%02x".format(it) }

        assertTrue(FoxioUpdateVerifier.verifyFileSha256(tmpApk, actualSha))
        assertTrue(tmpApk.exists())

        val okBad = FoxioUpdateVerifier.verifyAndCleanupOnMismatch(tmpApk, expectedSha256 = "0".repeat(64))
        assertFalse(okBad)
        assertFalse(tmpApk.exists())
    }

    @Test
    fun `verifyPackageIdentity rejects wrong package name`() {
        assertNull(
            FoxioUpdateVerifier.validateArchiveIdentity(
                expectedPackage = "com.foxio.focus",
                archivePackage = "com.evil.spoof",
                installedSignerDigests = setOf("abc"),
                archiveSignerDigests = setOf("abc"),
            ),
        )
        assertEquals(
            "com.foxio.focus",
            FoxioUpdateVerifier.validateArchiveIdentity(
                expectedPackage = "com.foxio.focus",
                archivePackage = "com.foxio.focus",
                installedSignerDigests = setOf("abc"),
                archiveSignerDigests = setOf("abc"),
            ),
        )
        assertNull(
            FoxioUpdateVerifier.validateArchiveIdentity(
                expectedPackage = "com.foxio.focus",
                archivePackage = "com.foxio.focus",
                installedSignerDigests = emptySet(),
                archiveSignerDigests = setOf("abc"),
            ),
        )
        assertNull(
            FoxioUpdateVerifier.validateArchiveIdentity(
                expectedPackage = "com.foxio.focus",
                archivePackage = "com.foxio.focus",
                installedSignerDigests = setOf("abc"),
                archiveSignerDigests = emptySet(),
            ),
        )
    }

    @Test
    fun `isAllowedDownloadUrl requires https and trusted github hosts`() {
        assertTrue(FoxioUpdateVerifier.isAllowedDownloadUrl("https://github.com/Axi0n-dev/foxio/releases/download/v1.0/foxio.apk"))
        assertTrue(FoxioUpdateVerifier.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/foxio.apk"))
        assertFalse(FoxioUpdateVerifier.isAllowedDownloadUrl("http://github.com/Axi0n-dev/foxio/releases/download/v1.0/foxio.apk"))
        assertFalse(FoxioUpdateVerifier.isAllowedDownloadUrl("https://evil.example.com/foxio.apk"))
    }

    @Test
    fun `extractSha256ForAsset reads github asset digest field and release notes`() {
        val sampleHex = "a".repeat(64)
        assertEquals(
            sampleHex,
            FoxioUpdateVerifier.extractSha256ForAsset(
                releaseBody = "",
                assetName = "foxio.apk",
                assetDigestField = "sha256:$sampleHex",
            ),
        )
        val notesHex = "b".repeat(64)
        assertEquals(
            notesHex,
            FoxioUpdateVerifier.extractSha256ForAsset(
                releaseBody = "SHA-256: $notesHex",
                assetName = "foxio.apk",
                assetDigestField = null,
            ),
        )
    }
}
