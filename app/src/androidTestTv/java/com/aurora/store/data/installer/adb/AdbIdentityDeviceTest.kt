/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb

import androidx.test.platform.app.InstrumentationRegistry
import java.security.Signature
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Exercise the actual Android RSA provider, including reload of an existing PKCS#8 key. */
class AdbIdentityDeviceTest {
    @Test fun savedIdentityReloadsWithoutCastingTheProviderKeyAndKeepsItsPublicIdentity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val first = AdbIdentity.load(context)
        repeat(3) {
            val restored = AdbIdentity.load(context)
            assertArrayEquals(first.public.encoded, restored.public.encoded)
            val message = "Aurora ADB identity reload test".toByteArray()
            val signature = Signature.getInstance("SHA1withRSA").run {
                initSign(restored.private)
                update(message)
                sign()
            }
            assertTrue(
                Signature.getInstance("SHA1withRSA").run {
                    initVerify(first.public)
                    update(message)
                    verify(signature)
                }
            )
        }
    }
}
