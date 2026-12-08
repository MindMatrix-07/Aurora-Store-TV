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
            val encoded = secret.readBytes()
            val privateKey = factory.generatePrivate(PKCS8EncodedKeySpec(encoded))
            // Android providers can expose an opaque RSA key without CRT interfaces/getters.
            // Derive only the public fields from its encoding, preserving the authorized identity.
            val spec = try {
                AdbRsaPublicKey.fromPrivateEncoding(encoded)
            } catch (error: IllegalArgumentException) {
                throw java.security.InvalidKeyException("Invalid saved ADB RSA identity", error)
            }
            val publicKey = factory.generatePublic(spec)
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
