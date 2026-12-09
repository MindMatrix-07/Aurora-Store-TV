/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.store.util.DeviceCompatibilityProfile
import java.util.Properties
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCompatibilityProfileTest {
    @Test fun tvCatalogOnA64BitOnlyPhoneKeepsItsRuntimeAndRequestsATvDeviceClass() {
        val phone = native("arm64-v8a").apply {
            setProperty("Build.VERSION.SDK_INT", "35")
            setProperty("Build.VERSION.RELEASE", "15")
        }
        val result = DeviceCompatibilityProfile.forCatalog(phone, tvOnly = true)!!
        assertEquals("arm64-v8a", result.properties["Platforms"])
        assertEquals("35", result.properties["Build.VERSION.SDK_INT"])
        assertEquals("15", result.properties["Build.VERSION.RELEASE"])
        assertTrue(
            "android.hardware.type.television" in result.properties["Features"].orEmpty().split(',')
        )
    }

    @Test fun switchingCatalogDoesNotReuseTheOtherDeviceClass() {
        val runtime = native("armeabi-v7a,armeabi")
        val tv = DeviceCompatibilityProfile.forCatalog(runtime, true)!!
        val phone = DeviceCompatibilityProfile.forCatalog(runtime, false)!!
        assertTrue(tv.fingerprint != phone.fingerprint)
        assertEquals("3", phone.properties["TouchScreen"])
        assertEquals("armeabi-v7a,armeabi", tv.properties["Platforms"])
    }

    @Test fun tvCompatibilityDoesNotInventAMissingRuntime() {
        assertNull(DeviceCompatibilityProfile.television(native("")))
        assertNull(
            DeviceCompatibilityProfile.television(
                native("arm64-v8a").apply {
                    remove("Build.VERSION.SDK_INT")
                }
            )
        )
    }

    private fun native(abis: String) = Properties().apply {
        setProperty("Platforms", abis)
        setProperty("Build.VERSION.SDK_INT", "30")
        setProperty("Build.VERSION.RELEASE", "11")
    }

    @Test fun aSpoofCannotInventArm64SupportOnA32BitOperatingSystem() {
        val original = native("arm64-v8a").apply { setProperty("Build.VERSION.SDK_INT", "35") }
        val result = DeviceCompatibilityProfile.nativeRuntime(
            original,
            native("armeabi-v7a,armeabi")
        )
        assertEquals("armeabi-v7a,armeabi", result.getProperty("Platforms"))
        assertEquals("30", result.getProperty("Build.VERSION.SDK_INT"))
        assertEquals("arm64-v8a", original.getProperty("Platforms"))
    }

    @Test fun a64BitOnlyOperatingSystemDoesNotGainArm32Support() {
        val result = DeviceCompatibilityProfile.nativeRuntime(
            native("armeabi-v7a"),
            native("arm64-v8a")
        )
        assertEquals("arm64-v8a", result.getProperty("Platforms"))
    }

    @Test fun mobileCompatibilityKeepsTheRealAbiOrderAndAndroidVersion() {
        val result = DeviceCompatibilityProfile.mobile(native("armeabi-v7a,armeabi"))!!
        assertEquals("armeabi-v7a,armeabi", result.properties["Platforms"])
        assertEquals("30", result.properties["Build.VERSION.SDK_INT"])
        assertEquals("3", result.properties["TouchScreen"])
    }

    @Test fun missingTemplatesDoNotGuessAnotherCpuArchitecture() {
        assertNull(DeviceCompatibilityProfile.mobile(native("not-a-real-abi")))
    }
}
