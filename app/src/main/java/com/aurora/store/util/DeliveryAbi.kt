/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.util

/** Checks explicitly named native splits; universal APK contents require binary inspection. */
object DeliveryAbi {
    private val known = setOf(
        "armeabi", "armeabi_v7a", "arm64_v8a", "x86", "x86_64", "mips", "mips64", "riscv64"
    )

    fun splitAbi(name: String): String? {
        val stem = name.substringAfterLast('/').removeSuffix(".apk")
            .substringAfterLast("config.", "").replace('-', '_')
        return stem.takeIf { it in known }
    }

    fun compatible(names: Iterable<String>, supported: List<String>): Boolean {
        val allowed = supported.map { it.replace('-', '_') }.toSet()
        return names.mapNotNull(::splitAbi).all { it in allowed }
    }

    fun requireCompatible(names: Iterable<String>, supported: List<String>) {
        require(compatible(names, supported)) {
            "APK split architecture does not match this device. Device: ${supported.joinToString()}; " +
                "delivery: ${names.mapNotNull(::splitAbi).distinct().joinToString()}"
        }
    }
}
