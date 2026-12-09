/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppSource
import com.aurora.store.data.providers.CompatibleDeliveryResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibleDeliveryPolicyTest {
    @Test fun generalModeCanResolveEitherVariantButTvOnlyNeverTriesAMobileProfile() {
        assertEquals(listOf(false, true), CompatibleDeliveryResolver.candidateModes(false))
        assertEquals(listOf(true), CompatibleDeliveryResolver.candidateModes(true))
    }

    private val incompatible = App(
        packageName = "example.app",
        source = AppSource.GET_ITEMS,
        versionCode = 0,
        restrictionCode = 6,
        isFree = true
    )

    @Test fun missingVersionForAFreeDeviceIncompatibleAppCanRetry() {
        assertTrue(CompatibleDeliveryResolver.canRetry(incompatible, true))
    }

    @Test fun accountBindingDisablesTheRetry() {
        assertFalse(CompatibleDeliveryResolver.canRetry(incompatible, false))
    }

    @Test fun paidAppsAndOtherRestrictionsAreNotRetried() {
        assertFalse(CompatibleDeliveryResolver.canRetry(incompatible.copy(isFree = false), true))
        for (code in listOf(0, 1, 4, 16)) {
            assertFalse(
                CompatibleDeliveryResolver.canRetry(incompatible.copy(restrictionCode = code), true)
            )
        }
    }

    @Test fun anAvailableVersionOrAnotherRestrictionCodeSpaceIsNotRetried() {
        assertFalse(CompatibleDeliveryResolver.canRetry(incompatible.copy(versionCode = 123), true))
        assertFalse(
            CompatibleDeliveryResolver.canRetry(incompatible.copy(source = AppSource.DETAILS), true)
        )
    }
}
