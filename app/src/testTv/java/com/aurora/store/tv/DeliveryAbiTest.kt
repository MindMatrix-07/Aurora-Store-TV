/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.gplayapi.net.CachePolicy
import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.net.HttpMethod
import com.aurora.gplayapi.net.HttpResponse
import com.aurora.gplayapi.net.PlayRequest
import com.aurora.store.data.providers.FreshDeliveryHttpEngine
import com.aurora.store.util.DeliveryAbi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryAbiTest {
    @Test fun rejectArm64SplitsOnArmv7() {
        assertFalse(DeliveryAbi.compatible(listOf("base.apk", "config.arm64_v8a.apk"), listOf("armeabi-v7a", "armeabi")))
    }

    @Test(expected = IllegalArgumentException::class) fun rejectMixedNativeSplits() {
        DeliveryAbi.requireCompatible(listOf("config.armeabi_v7a.apk", "feature.config.arm64_v8a.apk"), listOf("armeabi-v7a"))
    }

    @Test fun honorActualSupportedAbis() {
        assertTrue(DeliveryAbi.compatible(listOf("config.armeabi_v7a.apk"), listOf("arm64-v8a", "armeabi-v7a")))
        assertFalse(DeliveryAbi.compatible(listOf("config.armeabi_v7a.apk"), listOf("arm64-v8a")))
        assertFalse(DeliveryAbi.compatible(listOf("config.x86_64.apk"), listOf("x86")))
        assertTrue(DeliveryAbi.compatible(listOf("feature.config.x86_64.apk"), listOf("x86_64")))
    }

    @Test fun leaveUniversalLanguageAndDensitySplitsAlone() {
        assertTrue(DeliveryAbi.compatible(listOf("base.apk", "config.en.apk", "config.xxhdpi.apk"), listOf("armeabi-v7a")))
        assertNull(DeliveryAbi.splitAbi("config.en.apk"))
    }

    @Test fun bypassOnlyDeliveryCacheAndPreserveRequestIdentity() = runBlocking {
        val captured = mutableListOf<PlayRequest>()
        val response = HttpResponse(200, byteArrayOf(1))
        val engine = FreshDeliveryHttpEngine(HttpEngine { request -> captured += request; response })
        val request = PlayRequest(HttpMethod.GET, "https://android.clients.google.com/fdfe/delivery?pf=1",
            query = mapOf("doc" to "com.sidheinteractive.sif.DR", "vc" to "3924"),
            headers = mapOf("Authorization" to "test-only", "pragma" to "old"))
        assertSame(response, engine.execute(request))
        assertEquals(CachePolicy.NoCache, captured[0].cachePolicy)
        assertEquals(request.url, captured[0].url)
        assertEquals(request.query, captured[0].query)
        assertEquals("test-only", captured[0].headers["Authorization"])
        assertEquals(listOf("no-cache"), captured[0].headers.filterKeys { it.equals("Pragma", true) }.values.toList())
        val details = request.copy(url = "https://android.clients.google.com/fdfe/details")
        engine.execute(details)
        assertSame(details, captured[1])
    }
}
