/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.DeviceSurface
import com.aurora.gplayapi.web.PlayFormFactor
import com.aurora.store.util.TvAppPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class TvAppPolicyTest {
    @Test fun tvCatalogIsRequestedOnlyWhenTvModeIsEnabled() {
        assertEquals(PlayFormFactor.TV, TvAppPolicy.formFactor(true, true))
        assertEquals(PlayFormFactor.PHONE, TvAppPolicy.formFactor(true, false))
        assertEquals(PlayFormFactor.PHONE, TvAppPolicy.formFactor(false, true))
    }

    @Test fun tvCatalogEvidenceDoesNotRequireOptionalDeviceSurfaces() {
        val tvApp = App(packageName = "test.tv.catalog.app")
        val phoneApp = App(packageName = "test.phone.catalog.app")
        assertFalse(TvAppPolicy.isKnownTvApp(tvApp))
        TvAppPolicy.rememberTvApps(listOf(tvApp))
        assertTrue(TvAppPolicy.isKnownTvApp(tvApp))
        assertTrue(tvApp.packageName in TvAppPolicy.knownTvPackages.value)
        assertFalse(phoneApp.packageName in TvAppPolicy.knownTvPackages.value)
        assertFalse(TvAppPolicy.isKnownTvApp(phoneApp))
    }

    @Test fun unknownAndPhoneOnlyAreHidden() {
        assertFalse(TvAppPolicy.hasTvSurface(emptyList()))
        assertFalse(TvAppPolicy.hasTvSurface(listOf(DeviceSurface(name = "Phone"))))
    }

    @Test fun explicitTvSurfaceIsAccepted() {
        assertTrue(TvAppPolicy.hasTvSurface(listOf(DeviceSurface(name = "TV"))))
        assertTrue(
            TvAppPolicy.hasTvSurface(
                listOf(
                    DeviceSurface(
                        browseUrl = "https://play.google.com/store/apps?form_factor=tv&hl=de"
                    )
                )
            )
        )
        assertFalse(TvAppPolicy.hasTvSurface(listOf(DeviceSurface(name = "TV remote for phones"))))
    }
}
