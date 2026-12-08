/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.gplayapi.model.App
import com.aurora.store.util.MissingDownloadVersionException
import com.aurora.store.util.resolveDownloadApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test

class DownloadVersionTest {
    @Test fun missingVersionIsResolvedBeforeCreatingADownload() = runBlocking {
        val result = resolveDownloadApp(App(packageName = "test.app")) {
            App(packageName = it, versionCode = 42)
        }
        assertEquals(42L, result.versionCode)
    }

    @Test fun anExplicitVersionIsPreservedWithoutResolvingTheLatest() = runBlocking {
        var fetched = false
        val result = resolveDownloadApp(App(packageName = "test.app", versionCode = 41)) {
            fetched = true
            App(packageName = it, versionCode = 42)
        }
        assertEquals(41L, result.versionCode)
        assertFalse(fetched)
    }

    @Test fun unavailableAndWrongPackageMetadataCannotReachDelivery() = runBlocking {
        for (metadata in listOf(
            App(packageName = "test.app"),
            App(packageName = "other.app", versionCode = 42)
        )) {
            try {
                resolveDownloadApp(App(packageName = "test.app")) { metadata }
                fail("Invalid metadata must not become a download")
            } catch (_: MissingDownloadVersionException) {
                // Expected: version zero and mismatched packages must both be rejected.
            }
        }
    }
}
