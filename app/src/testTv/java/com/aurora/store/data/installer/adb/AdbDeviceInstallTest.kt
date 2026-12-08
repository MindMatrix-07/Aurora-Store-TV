/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb

import com.aurora.store.data.installer.AdbInstallResult
import java.io.File
import java.security.KeyFactory
import java.security.KeyPair
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in device integration through a temporary host ADB forward; no credentials enter Git. */
class AdbDeviceInstallTest {
    @Test fun sequentialShellCommandsAndBinaryInstallCompleteOnTheConnectedDevice() {
        assumeTrue(System.getenv("AURORA_ADB_INTEGRATION") == "1")
        val port = System.getenv("AURORA_ADB_FORWARD_PORT").toInt()
        val keyFile = File(System.getenv("AURORA_ADB_KEY_FILE"))
        val encoded = Base64.getDecoder().decode(
            keyFile.readLines().filterNot { it.startsWith("---") }.joinToString("")
        )
        val factory = KeyFactory.getInstance("RSA")
        val key = KeyPair(
            factory.generatePublic(AdbRsaPublicKey.fromPrivateEncoding(encoded)),
            factory.generatePrivate(PKCS8EncodedKeySpec(encoded))
        )
        val apk = File(System.getenv("AURORA_ADB_PROBE_APK"))
        val probePackage = "com.aurora.store.tv.transportprobe"
        AdbWire().use { wire ->
            wire.connect("127.0.0.1", port, key)
            AdbInstallResult.requireShell(wire.exec("id"))
            assertTrue(
                "Probe package must be absent before testing",
                wire.exec("pm path $probePackage").isBlank()
            )
            val session = AdbInstallResult.parseSession(
                wire.exec("pm install-create -r --user 0 -i com.android.vending -S ${apk.length()}")
            ) ?: error("Could not create the probe installation session")
            var committed = false
            try {
                AdbInstallResult.requireSuccess(
                    wire.exec("pm install-write -S ${apk.length()} $session probe.apk -", apk)
                )
                AdbInstallResult.requireSuccess(wire.exec("pm install-commit $session"))
                committed = true
                assertTrue(wire.exec("pm path $probePackage").startsWith("package:"))
                println(
                    "ADB device integration: sequential commands and binary install-create/write/commit passed"
                )
            } finally {
                if (committed) {
                    AdbInstallResult.requireSuccess(wire.exec("pm uninstall $probePackage"))
                } else {
                    runCatching { wire.exec("pm install-abandon $session") }
                }
            }
        }
    }
}
