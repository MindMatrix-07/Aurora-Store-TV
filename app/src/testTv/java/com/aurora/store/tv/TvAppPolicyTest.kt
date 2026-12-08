/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv
import com.aurora.gplayapi.model.DeviceSurface
import com.aurora.store.util.TvAppPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class TvAppPolicyTest {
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
