/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.store.util.DeviceCompatibilityProfile
import java.util.Properties
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceCompatibilityProfileTest {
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
