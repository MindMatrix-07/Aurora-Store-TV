/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.device.DeviceRegistry
import com.aurora.gplayapi.engine.OkHttpEngine
import com.aurora.gplayapi.session.DefaultPlaySessions
import com.aurora.store.data.providers.CompatibleDeliveryResolver
import com.aurora.store.util.DeviceCompatibilityProfile
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in, account-free metadata comparison; never downloads APKs or uses saved user accounts. */
class DownloadCompatibilityLiveTest {
    @Test fun productionResolverDeliversBothSpotifyPackagesInGeneralMode() = runBlocking {
        assumeTrue(System.getenv("AURORA_COMPATIBILITY_LIVE") == "1")
        val http = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS).build()
        try {
            val engine = OkHttpEngine(http)
            for (runtime in listOf(DeviceRegistry.default, DeviceRegistry.byId("bravia_vu2")!!)) {
                fun client(tv: Boolean): PlayClient? = DeviceCompatibilityProfile.forCatalog(
                    runtime.toProperties(),
                    tv
                )?.let { PlayClient(engine, DefaultPlaySessions(engine, it, Locale.US)) }
                val current = PlayClient(engine, DefaultPlaySessions(engine, runtime, Locale.US))
                for (pkg in listOf("com.spotify.music", "com.spotify.tv.android")) {
                    val result = CompatibleDeliveryResolver.resolveUsing(
                        pkg,
                        current,
                        true,
                        false,
                        ::client
                    )
                    assertTrue(
                        "Resolved $pkg on ${runtime.id}: ${result.report}",
                        result.app.versionCode > 0
                    )
                    assertTrue("Package must not change", result.app.packageName == pkg)
                    val files = result.client.delivery.resolve(
                        pkg,
                        result.app.versionCode,
                        result.app.offerType
                    )
                    assertTrue("Resolved files for $pkg", files.isNotEmpty())
                    println("GENERAL ${runtime.id}: ${result.report}; deliveryFiles=${files.size}")
                }
            }
        } finally {
            http.dispatcher.executorService.shutdown()
            http.connectionPool.evictAll()
        }
    }

    @Test fun compareSpotifyTvDeliveryOnPhoneAndTvProfiles() = runBlocking {
        assumeTrue(System.getenv("AURORA_COMPATIBILITY_LIVE") == "1")
        val http = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS).build()
        try {
            val engine = OkHttpEngine(http)
            val phone = DeviceRegistry.default
            val tv = DeviceRegistry.byId("bravia_vu2")!!
            val matched = DeviceCompatibilityProfile.forCatalog(
                phone.toProperties(),
                tvOnly = true
            )!!
            for (profile in listOf(phone, tv, matched)) {
                val client = PlayClient(engine, DefaultPlaySessions(engine, profile, Locale.US))
                for (pkg in listOf("com.spotify.music", "com.spotify.tv.android")) {
                    val app = client.apps.details(pkg)
                    println(
                        "SPOTIFY ${profile.id} $pkg: version=${app.versionCode} restriction=${app.restrictionCode} free=${app.isFree}"
                    )
                    if (profile.id == phone.id && pkg == "com.spotify.tv.android") {
                        assertTrue(
                            "Phone refusal qualifies for TV retry",
                            CompatibleDeliveryResolver.canRetry(app, true)
                        )
                    }
                    if (profile.id == matched.id && pkg == "com.spotify.tv.android") {
                        assertTrue("Matched TV metadata", app.versionCode > 0)
                    }
                    if (app.versionCode > 0) {
                        try {
                            val files = client.delivery.resolve(pkg, app.versionCode, app.offerType)
                            assertTrue("Non-empty Spotify delivery", files.isNotEmpty())
                            println("SPOTIFY DELIVERY ${profile.id} $pkg: files=${files.size}")
                        } catch (error: Exception) {
                            if (profile.id == matched.id &&
                                pkg == "com.spotify.tv.android"
                            ) {
                                throw error
                            }
                            println(
                                "SPOTIFY DELIVERY ${profile.id} $pkg: ${error.javaClass.simpleName}"
                            )
                        }
                    }
                }
            }
        } finally {
            http.dispatcher.executorService.shutdown()
            http.connectionPool.evictAll()
        }
    }

    @Test fun compareVersionMetadataAcrossBundledAbiProfiles() = runBlocking {
        assumeTrue(System.getenv("AURORA_COMPATIBILITY_LIVE") == "1")
        val http = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS).build()
        try {
            val engine = OkHttpEngine(http)
            val arm32 = DeviceRegistry.available().firstOrNull {
                val abis = it.properties["Platforms"].orEmpty()
                abis.contains("armeabi-v7a") &&
                    !abis.contains("arm64-v8a") &&
                    it.properties["TouchScreen"] == "3"
            }
            val tv = DeviceRegistry.byId("bravia_vu2")!!
            val compatible = DeviceCompatibilityProfile.mobile(
                tv.toProperties()
            )
            val profiles = listOfNotNull(DeviceRegistry.default, tv, arm32, compatible).distinctBy {
                it.id
            }
            for (profile in profiles) {
                println(
                    "PROFILE ${profile.id}: ABIs=${profile.properties["Platforms"]} SDK=${profile.properties["Build.VERSION.SDK_INT"]}"
                )
                val client = PlayClient(engine, DefaultPlaySessions(engine, profile, Locale.US))
                for (packageName in listOf(
                    "org.telegram.messenger",
                    "com.spotify.music",
                    "org.videolan.vlc"
                )) {
                    try {
                        val app = client.apps.details(packageName)
                        println(
                            "METADATA $packageName: version=${app.versionCode} restriction=${app.restrictionCode} free=${app.isFree} source=${app.source}"
                        )
                        if (profile.id == tv.id && app.versionCode == 0L) {
                            assertTrue(
                                "Retry eligible $packageName",
                                CompatibleDeliveryResolver.canRetry(app, true)
                            )
                        }
                        if (profile.id == compatible?.id) {
                            assertTrue("Compatible metadata for $packageName", app.versionCode > 0)
                            val delivery = client.delivery.resolve(
                                packageName = packageName,
                                versionCode = app.versionCode,
                                offerType = app.offerType
                            )
                            assertTrue(
                                "Compatible delivery for $packageName",
                                delivery.isNotEmpty()
                            )
                            println("DELIVERY $packageName: files=${delivery.size}")
                        }
                    } catch (error: Exception) {
                        if (profile.id == compatible?.id) throw error
                        println("METADATA $packageName: ${error.javaClass.simpleName}")
                    }
                }
            }
        } finally {
            http.dispatcher.executorService.shutdown()
            http.connectionPool.evictAll()
        }
    }
}
