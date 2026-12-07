/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.providers

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aurora.extensions.withPlayRegion
import com.aurora.gplayapi.device.DeviceProfile
import com.aurora.gplayapi.device.DeviceRegistry
import com.aurora.store.util.Preferences
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.Locale
import java.util.Properties
import javax.inject.Inject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AuthProviderTest {

    @get:Rule
    var hiltAndroidRule = HiltAndroidRule(this)

    @Inject
    lateinit var authProvider: AuthProvider

    @Inject
    lateinit var spoofProvider: SpoofProvider

    private lateinit var devices: List<Properties>
    private lateinit var originalLanguages: String

    @Before
    fun setup() {
        hiltAndroidRule.inject()
        originalLanguages = Preferences.getString(
            spoofProvider.context,
            Preferences.PREFERENCE_LANGUAGES
        )
        spoofProvider.setLanguages(listOf(Locale.US))
        spoofProvider.removeSpoofDeviceProperties()
        devices = spoofProvider.availableSpoofDeviceProperties
        assertThat(devices.size).isAtLeast(2)
    }

    @After
    fun tearDown() {
        Preferences.putString(
            spoofProvider.context,
            Preferences.PREFERENCE_LANGUAGES,
            originalLanguages
        )
        spoofProvider.removeSpoofDeviceProperties()
    }

    private fun deviceFor(properties: Properties): DeviceProfile =
        DeviceRegistry.parse(properties.getProperty("Build.PRODUCT", "test"), properties)

    @Test
    fun sessionBuiltForTheActiveSpoofIsAccepted() {
        spoofProvider.setSpoofDeviceProperties(devices.first())

        assertThat(
            authProvider.matchesActiveSpoof(deviceFor(devices.first()), Locale.US)
        ).isTrue()
    }

    @Test
    fun sessionBuiltForAnotherDeviceIsRejected() {
        spoofProvider.setSpoofDeviceProperties(devices.first())

        assertThat(
            authProvider.matchesActiveSpoof(deviceFor(devices.last()), Locale.US)
        ).isFalse()
    }

    @Test
    fun sessionBuiltBeforeTheSpoofWasEnabledIsRejected() {
        val native = deviceFor(spoofProvider.deviceProperties)
        assertThat(authProvider.matchesActiveSpoof(native, Locale.US)).isTrue()

        spoofProvider.setSpoofDeviceProperties(devices.first())

        assertThat(authProvider.matchesActiveSpoof(native, Locale.US)).isFalse()
    }

    @Test
    fun sessionBuiltForAnotherLocaleIsRejected() {
        spoofProvider.setSpoofDeviceProperties(devices.first())
        spoofProvider.setLanguages(listOf(Locale.JAPAN, Locale.US))

        assertThat(
            authProvider.matchesActiveSpoof(deviceFor(devices.first()), Locale.US)
        ).isFalse()
        assertThat(
            authProvider.matchesActiveSpoof(deviceFor(devices.first()), Locale.JAPAN)
        ).isTrue()
    }

    @Test
    fun sessionLocaleMustMatchThePlayNormalizedPrimaryLanguage() {
        spoofProvider.setSpoofDeviceProperties(devices.first())
        val locale = Locale.forLanguageTag("es-419")
        spoofProvider.setLanguages(listOf(locale, Locale.US))
        val device = deviceFor(devices.first())

        assertThat(authProvider.matchesActiveSpoof(device, locale)).isFalse()
        assertThat(authProvider.matchesActiveSpoof(device, locale.withPlayRegion())).isTrue()
    }

    @Test
    fun sessionWithoutDeviceInfoIsRejected() {
        assertThat(authProvider.matchesActiveSpoof(null, Locale.US)).isFalse()
    }
}
