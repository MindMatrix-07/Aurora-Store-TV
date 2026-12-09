/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.providers

import android.content.Context
import android.os.SystemClock
import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.PlayException
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppSource
import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.session.PlaySessions
import com.aurora.store.data.AccountRepository
import com.aurora.store.module.NoAuth
import com.aurora.store.util.Preferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout

/** Optional availability filter. No APK is downloaded and no purchase is attempted. */
@Singleton
class DeviceCompatibilityFilter @Inject constructor(
    @NoAuth private val anonymous: PlayClient,
    private val resolver: CompatibleDeliveryResolver,
    private val spoof: SpoofProvider,
    private val accounts: AccountRepository,
    private val auth: AuthProvider,
    private val engine: HttpEngine
) {
    companion object {
        const val KEY = "DEVICE_COMPATIBLE_APPS_ONLY"
        fun enabled(context: Context): Boolean = Preferences.getBoolean(context, KEY, false)
    }

    enum class Verdict { AVAILABLE, UNAVAILABLE, UNVERIFIED }
    data class Batch(val apps: List<App>, val unverified: Int)
    private data class Entry(val verdict: Verdict, val expires: Long)
    private val slots = Semaphore(4)
    private val cache = LinkedHashMap<String, Entry>(128, 0.75f, true)

    private fun cached(key: String): Verdict? = synchronized(cache) {
        cache[key]?.takeIf { it.expires > SystemClock.elapsedRealtime() }?.verdict
    }

    suspend fun assess(app: App, tvOnly: Boolean): Verdict {
        return try {
            val bound = accounts.boundAccountId(app.packageName)
            val key = listOf(
                app.packageName, tvOnly.toString(), bound.orEmpty(),
                spoof.deviceProfile().fingerprint, spoof.locale.toLanguageTag(),
                spoof.additionalLocales.joinToString { it.toLanguageTag() }
            ).joinToString("|")
            cached(key)?.let { return it }
            slots.withPermit {
                cached(key)?.let { return@withPermit it }
                val verdict = withTimeout(20_000L) {
                    val client = if (bound == null) anonymous else {
                        val session = auth.sessionFor(bound)
                        PlayClient(engine, PlaySessions { session })
                    }
                    val result = resolver.resolve(app.packageName, client, bound == null, tvOnly)
                    val metadata = result.app
                    when {
                        metadata.packageName != app.packageName -> Verdict.UNVERIFIED
                        metadata.source != AppSource.GET_ITEMS -> Verdict.UNVERIFIED
                        metadata.restrictionCode == 0 -> Verdict.UNVERIFIED
                        metadata.restrictionCode != 1 || metadata.versionCode <= 0 -> Verdict.UNAVAILABLE
                        // Metadata only for paid/bound apps: browsing must not acquire or purchase.
                        bound != null || !metadata.isFree -> Verdict.AVAILABLE
                        resolver.resolveDelivery(
                            packageName = metadata.packageName,
                            versionCode = metadata.versionCode,
                            client = result.client,
                            allowCompatibility = true,
                            tvOnly = tvOnly
                        ) { deliveryClient ->
                            deliveryClient.delivery.resolve(
                                metadata.packageName, metadata.versionCode, metadata.offerType
                            )
                        }.files.isNotEmpty() -> Verdict.AVAILABLE
                        else -> Verdict.UNAVAILABLE
                    }
                }
                if (verdict != Verdict.UNVERIFIED) {
                    synchronized(cache) {
                        val ttl = if (verdict == Verdict.AVAILABLE) 5 * 60_000L else 60_000L
                        cache[key] = Entry(verdict, SystemClock.elapsedRealtime() + ttl)
                        while (cache.size > 1000) cache.remove(cache.keys.first())
                    }
                }
                verdict
            }
        } catch (_: TimeoutCancellationException) {
            Verdict.UNVERIFIED
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: PlayException) {
            when (error) {
                is PlayException.AppNotSupported, is PlayException.NotFound,
                is PlayException.AppRemoved, is PlayException.NoFilesAvailable -> Verdict.UNAVAILABLE
                else -> Verdict.UNVERIFIED
            }
        } catch (_: Exception) {
            // Connectivity/account failures never become persistent incompatibility decisions.
            Verdict.UNVERIFIED
        }
    }

    suspend fun filter(apps: List<App>, tvOnly: Boolean): Batch = coroutineScope {
        val accepted = mutableListOf<App>()
        var unverified = 0
        val unique = apps.distinctBy { it.packageName }
        for (chunk in unique.chunked(4)) {
            val results = chunk.map { app -> async { app to assess(app, tvOnly) } }.awaitAll()
            accepted += results.filter { it.second == Verdict.AVAILABLE }.map { it.first }
            unverified += results.count { it.second == Verdict.UNVERIFIED }
            if (results.all { it.second == Verdict.UNVERIFIED }) {
                unverified += unique.size - (unique.indexOf(chunk.last()) + 1)
                break
            }
        }
        Batch(accepted, unverified)
    }
}
