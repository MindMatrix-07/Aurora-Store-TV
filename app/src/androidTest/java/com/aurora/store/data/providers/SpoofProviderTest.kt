/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.providers

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aurora.extensions.withPlayRegion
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
class SpoofProviderTest {

    @get:Rule
    var hiltAndroidRule = HiltAndroidRule(this)

    @Inject
    lateinit var spoofProvider: SpoofProvider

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

    @Test
    fun testSpoofingDeviceLocale() {
        assertThat(spoofProvider.languages).containsExactly(Locale.US)
        assertThat(spoofProvider.locale).isEqualTo(Locale.US)

        spoofProvider.setLanguages(listOf(Locale.JAPAN, Locale.US))
        assertThat(spoofProvider.languages).containsExactly(Locale.JAPAN, Locale.US).inOrder()
        assertThat(spoofProvider.locale).isEqualTo(Locale.JAPAN)
    }

    @Test
    fun testSpoofingDeviceLocaleDropsRegionUnknownToPlay() {
        val locale = Locale.forLanguageTag("es-419")
        spoofProvider.setLanguages(listOf(locale, Locale.JAPAN))
        assertThat(locale.withPlayRegion()).isEqualTo(Locale.forLanguageTag("es"))
        assertThat(spoofProvider.locale).isEqualTo(Locale.forLanguageTag("es"))
        assertThat(spoofProvider.languages)
            .containsExactly(locale.withPlayRegion(), Locale.JAPAN).inOrder()
    }

    @Test
    fun testSpoofingDeviceProperties() {
        assertThat(spoofProvider.isDeviceSpoofEnabled).isFalse()

        val properties = Properties().apply {
            setProperty("UserReadableName", "Test")
        }
        spoofProvider.setSpoofDeviceProperties(properties)
        assertThat(spoofProvider.isDeviceSpoofEnabled).isTrue()
        assertThat(spoofProvider.deviceProperties == properties).isTrue()
    }
}
