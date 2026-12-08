/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb

import java.math.BigInteger
import java.security.spec.RSAPublicKeySpec

/** Read only the public modulus/exponent from the app's standard PKCS#8 RSA encoding. */
internal object AdbRsaPublicKey {
    fun fromPrivateEncoding(encoded: ByteArray): RSAPublicKeySpec {
        require(encoded.size in 1..16_384) { "Invalid RSA key size" }
        val pkcs8 = Der(Der(encoded).read(0x30))
        pkcs8.read(0x02) // PKCS#8 version
        pkcs8.read(0x30) // AlgorithmIdentifier; KeyFactory validates the RSA key itself.
        val rsa = Der(Der(pkcs8.read(0x04)).read(0x30))
        require(BigInteger(rsa.read(0x02)) == BigInteger.ZERO) { "Unsupported RSA key version" }
        val modulus = BigInteger(rsa.read(0x02))
        val exponent = BigInteger(rsa.read(0x02))
        require(modulus.signum() > 0 && exponent > BigInteger.ONE && exponent.testBit(0)) {
            "Invalid RSA public parameters"
        }
        return RSAPublicKeySpec(modulus, exponent)
    }

    private class Der(private val data: ByteArray) {
        private var offset = 0
        private fun byte(): Int {
            require(offset < data.size) { "Truncated RSA key" }
            return data[offset++].toInt() and 0xff
        }
        fun read(tag: Int): ByteArray {
            require(byte() == tag) { "Invalid RSA key encoding" }
            val header = byte()
            val length = if (header < 0x80) {
                header.toLong()
            } else {
                val count = header and 0x7f
                require(count in 1..4) { "Invalid DER length" }
                var value = 0L
                repeat(count) { value = (value shl 8) or byte().toLong() }
                value
            }
            require(length <= data.size - offset) { "Truncated RSA key value" }
            val end = offset + length.toInt()
            return data.copyOfRange(offset, end).also { offset = end }
        }
    }
}
