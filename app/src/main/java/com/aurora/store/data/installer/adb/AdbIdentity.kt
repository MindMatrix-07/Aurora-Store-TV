/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.installer.adb
import android.content.Context
import java.io.File
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.spec.PKCS8EncodedKeySpec
internal object AdbIdentity {
    @Synchronized fun load(context: Context): KeyPair {
        val dir = File(context.noBackupFilesDir, "adb-identity").apply { mkdirs() }
        val secret = File(dir, "private.pk8")
        if (secret.isFile) {
            val factory = KeyFactory.getInstance("RSA")
            val privateKey = factory.generatePrivate(PKCS8EncodedKeySpec(secret.readBytes()))
            // Conscrypt's OpenSSLRSAPrivateKey does not implement RSAPrivateCrtKey.
            // Ask its provider for the CRT spec instead, preserving the existing ADB identity.
            val spec = factory.getKeySpec(
                privateKey,
                java.security.spec.RSAPrivateCrtKeySpec::class.java
            )
            val publicKey = factory.generatePublic(
                java.security.spec.RSAPublicKeySpec(
                    spec.modulus,
                    spec.publicExponent
                )
            )
            return KeyPair(publicKey, privateKey)
        }
        val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        android.util.AtomicFile(secret).let { file ->
            val stream = file.startWrite()
            try {
                stream.write(key.private.encoded)
                file.finishWrite(stream)
            } catch (
                error: Exception
            ) {
                file.failWrite(stream)
                throw error
            }
        }
        return key
    }
}
