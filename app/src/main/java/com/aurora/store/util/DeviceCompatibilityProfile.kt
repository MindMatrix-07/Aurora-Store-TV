/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.util

import com.aurora.gplayapi.device.DeviceProfile
import com.aurora.gplayapi.device.DeviceRegistry
import java.util.Properties
import kotlin.math.abs

object DeviceCompatibilityProfile {
    fun forCatalog(native: Properties, tvOnly: Boolean): DeviceProfile? =
        if (tvOnly) television(native) else mobile(native)

    /** TV device class with the actual runtime, including on a 64-bit-only phone. */
    fun television(native: Properties): DeviceProfile? {
        val abis = native.getProperty("Platforms").orEmpty().split(',')
            .map { it.trim() }.filter { it.isNotEmpty() }
        val sdk = native.getProperty("Build.VERSION.SDK_INT")?.toIntOrNull() ?: return null
        if (abis.isEmpty()) return null
        val template = DeviceRegistry.available().filter {
            "android.hardware.type.television" in it.properties["Features"].orEmpty().split(',')
        }.sortedWith(
            compareByDescending<DeviceProfile> {
                it.properties["Platforms"].orEmpty().split(',').any { abi -> abi.trim() in abis }
            }.thenBy {
                abs((it.properties["Build.VERSION.SDK_INT"]?.toIntOrNull() ?: sdk) - sdk)
            }
        ).firstOrNull() ?: return null
        return DeviceRegistry.parse(
            "compatible-tv-${template.id}",
            nativeRuntime(template.toProperties(), native)
        )
    }

    fun nativeRuntime(profile: Properties, native: Properties): Properties = Properties().apply {
        putAll(profile)
        for (key in listOf("Platforms", "Build.VERSION.SDK_INT", "Build.VERSION.RELEASE")) {
            val value = native.getProperty(key)
            require(!value.isNullOrBlank()) { "Device did not report $key" }
            setProperty(key, value)
        }
    }

    /** Mobile compatibility does not invent CPU support or increase the device's Android API. */
    fun mobile(native: Properties): DeviceProfile? {
        val abis = native.getProperty("Platforms").orEmpty().split(',').map {
            it.trim()
        }.filter { it.isNotEmpty() }
        val sdk = native.getProperty("Build.VERSION.SDK_INT")?.toIntOrNull() ?: return null
        if (abis.isEmpty()) return null
        val template = DeviceRegistry.available().filter {
            it.properties["TouchScreen"] == "3" &&
                it.properties["Platforms"].orEmpty().split(',').any { abi -> abi.trim() in abis }
        }.sortedWith(
            compareByDescending<DeviceProfile> {
                it.properties["Platforms"].orEmpty().substringBefore(',').trim() == abis.first()
            }.thenBy {
                abs((it.properties["Build.VERSION.SDK_INT"]?.toIntOrNull() ?: sdk) - sdk)
            }
        ).firstOrNull()
            ?: return null
        return DeviceRegistry.parse(
            "compatible-${template.id}",
            nativeRuntime(template.toProperties(), native)
        )
    }
}
