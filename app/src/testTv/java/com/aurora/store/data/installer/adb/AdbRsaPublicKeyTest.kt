/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb

import java.security.KeyFactory
import java.security.KeyPairGenerator
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.fail
import org.junit.Test

class AdbRsaPublicKeyTest {
    @Test fun restoresTheSamePublicKeyWithoutInspectingThePrivateKeyProvider() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val restored = KeyFactory.getInstance("RSA").generatePublic(
            AdbRsaPublicKey.fromPrivateEncoding(pair.private.encoded)
        )
        assertArrayEquals(pair.public.encoded, restored.encoded)
    }

    @Test fun rejectsTruncatedKeys() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        for (length in listOf(0, 1, pair.private.encoded.size - 1)) {
            reject(pair.private.encoded.copyOf(length))
        }
    }

    @Test fun rejectsWrongTagsAndUnboundedLengths() {
        reject(byteArrayOf(0x31, 0x00))
        reject(byteArrayOf(0x30, 0x80.toByte()))
        reject(byteArrayOf(0x30, 0x84.toByte(), -1, -1, -1, -1))
    }

    private fun reject(bytes: ByteArray) {
        try {
            AdbRsaPublicKey.fromPrivateEncoding(bytes)
            fail("Invalid encoding was accepted")
        } catch (_: IllegalArgumentException) {
            // Malformed identity files must fail before producing a public key.
        }
    }
}
