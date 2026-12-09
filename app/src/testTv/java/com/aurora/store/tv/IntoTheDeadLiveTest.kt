/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.PlayException
import com.aurora.gplayapi.device.DeviceRegistry
import com.aurora.gplayapi.engine.OkHttpEngine
import com.aurora.gplayapi.session.DefaultPlaySessions
import com.aurora.store.util.DeviceCompatibilityProfile
import com.aurora.store.data.providers.CompatibleDeliveryResolver
import com.aurora.store.data.providers.FreshDeliveryHttpEngine
import com.aurora.store.util.DeliveryAbi
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in service check for the reported version; no saved accounts, APK fetch or installation. */
class IntoTheDeadLiveTest {
    @Test fun resolveReportedVersion3924OnArmv7Android11() = runBlocking {
        assumeTrue(System.getenv("AURORA_INTO_DEAD_LIVE") == "1")
        val http = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS).build()
        try {
            val engine = FreshDeliveryHttpEngine(OkHttpEngine(http))
            val runtime = DeviceRegistry.byId("bravia_vu2")!!
            val mobile = DeviceCompatibilityProfile.mobile(runtime.toProperties())!!
            val tv = DeviceCompatibilityProfile.television(runtime.toProperties())!!
            val packageName = "com.sidheinteractive.sif.DR"
            var matchedPhoneDelivered = false
            val profiles = listOf(runtime, mobile, tv, DeviceRegistry.default)
            val clients = profiles.associate { profile ->
                profile.id to PlayClient(engine, DefaultPlaySessions(engine, profile, Locale.US))
            }
            for (profile in profiles) {
                val client = clients.getValue(profile.id)
                val app = client.apps.details(packageName)
                assertEquals(packageName, app.packageName)
                assertTrue("Correct title: ${app.displayName}", app.displayName.contains("Into the Dead", true))
                println("INTO_DEAD profile=${profile.id}; ABIs=${profile.properties["Platforms"]}; API=${profile.properties["Build.VERSION.SDK_INT"]}; title=${app.displayName}; currentVersion=${app.versionCode}; restriction=${app.restrictionCode}; free=${app.isFree}")
                try {
                    val files = client.delivery.resolve(packageName, 3924L, app.offerType)
                    assertTrue("Non-empty delivery", files.isNotEmpty())
                    println("INTO_DEAD version=3924 delivered profile=${profile.id}; files=${files.size}; APKs=${files.filter { it.name.endsWith(".apk") }.map { it.name }}")
                    if (profile.id == mobile.id) matchedPhoneDelivered = true
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: PlayException) {
                    println("INTO_DEAD version=3924 profile=${profile.id}; refusal=${error.javaClass.simpleName}; reason=${error.message}")
                }
            }
            assertTrue("Play must deliver the reported version to the ARMv7/API30 mobile retry profile", matchedPhoneDelivered)
            val initial = clients.getValue(runtime.id)
            val metadata = CompatibleDeliveryResolver.resolveUsing(
                packageName, initial, true, false
            ) { isTv -> clients.getValue(if (isTv) tv.id else mobile.id) }
            assertEquals(3924L, metadata.app.versionCode)
            assertEquals(6, metadata.app.restrictionCode)
            val attempts = mutableListOf<String>()
            val result = CompatibleDeliveryResolver.resolveDeliveryUsing(
                packageName = packageName,
                versionCode = 3924L,
                client = metadata.client,
                allowCompatibility = true,
                tvOnly = false,
                runtime = "ABIs=armeabi-v7a,armeabi; Android API=30",
                createClient = { isTv -> clients.getValue(if (isTv) tv.id else mobile.id) }
            ) { client ->
                attempts += if (client === initial) "initial-TV" else "matched-mobile"
                client.delivery.resolve(packageName, 3924L, metadata.app.offerType).also { files ->
                    DeliveryAbi.requireCompatible(files.map { it.name }, listOf("armeabi-v7a", "armeabi"))
                }
            }
            assertEquals(listOf("initial-TV", "matched-mobile"), attempts)
            assertTrue("The retry must select the matched mobile client", result.client === clients.getValue(mobile.id))
            assertTrue("ARMv7 split provided", result.files.any { it.name == "config.armeabi_v7a.apk" })
            assertTrue("No ARM64-only split selected", result.files.none { it.name.contains("arm64") })
            println("INTO_DEAD PRODUCTION_RETRY PASSED: version=3924; attempts=$attempts; APKs=${result.files.map { it.name }}")
        } finally {
            http.dispatcher.executorService.shutdown()
            http.connectionPool.evictAll()
        }
    }
}
