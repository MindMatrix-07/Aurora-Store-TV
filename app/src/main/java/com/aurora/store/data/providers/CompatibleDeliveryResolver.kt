/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.providers

import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.PlayException
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppFile
import com.aurora.gplayapi.model.AppSource
import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.session.DefaultPlaySessions
import com.aurora.store.util.DeviceCompatibilityProfile
import com.aurora.store.util.TvAppPolicy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

@Singleton
class CompatibleDeliveryResolver @Inject constructor(
    private val engine: HttpEngine,
    private val spoofProvider: SpoofProvider
) {
    companion object {
        internal fun canRetry(app: App, allowed: Boolean): Boolean = allowed &&
            app.versionCode <= 0 &&
            app.source == AppSource.GET_ITEMS &&
            app.restrictionCode == 6 &&
            app.isFree

        internal fun candidateModes(tvOnly: Boolean): List<Boolean> =
            if (tvOnly) listOf(true) else listOf(false, true)

        /** Shared by the worker and live regression tests; never changes the package name. */
        internal suspend fun resolveUsing(
            packageName: String,
            client: PlayClient,
            allowCompatibility: Boolean,
            tvOnly: Boolean,
            createClient: (Boolean) -> PlayClient?
        ): Result {
            val native = client.apps.details(packageName)
            val report =
                StringBuilder(
                    "package=$packageName; catalog=${if (tvOnly) "TV" else "general"}; retry=$allowCompatibility"
                )
            fun record(label: String, app: App) {
                report.append(
                    "\n$label: source=${app.source}, version=${app.versionCode}, restriction=${app.restrictionCode}, free=${app.isFree}"
                )
            }
            record("current", native)
            if (!canRetry(
                    native,
                    allowCompatibility
                )
            ) {
                return Result(native, client, report.toString())
            }
            for (tv in candidateModes(tvOnly)) {
                val label = if (tv) "TV" else "mobile"
                val candidate = createClient(tv)
                if (candidate == null) {
                    report.append("\n$label: no matching runtime profile")
                    continue
                }
                val retry = candidate.apps.details(packageName)
                record(label, retry)
                if (retry.packageName == packageName &&
                    retry.versionCode > 0 &&
                    retry.restrictionCode == 1 &&
                    retry.isFree
                ) {
                    return Result(retry, candidate, report.toString(), tv)
                }
                // Do not continue across a purchase, country, SDK or unknown refusal.
                if (!canRetry(retry, true)) break
            }
            return Result(native, client, report.toString())
        }
        /** Production delivery retry core, also exercised by opt-in live regression checks. */
        internal suspend fun resolveDeliveryUsing(
            packageName: String,
            versionCode: Long,
            client: PlayClient,
            allowCompatibility: Boolean,
            tvOnly: Boolean,
            runtime: String,
            createClient: (Boolean) -> PlayClient?,
            deliver: suspend (PlayClient) -> List<AppFile>
        ): Files {
            val original = try {
                return Files(deliver(client), client)
            } catch (refused: PlayException.AppNotSupported) {
                refused
            }
            val report = StringBuilder(
                "package=$packageName; requestedVersion=$versionCode; catalog=${if (tvOnly) "TV" else "general"}; retry=$allowCompatibility\n${runtime}"
            )
            fun record(label: String, app: App) {
                report.append("\n$label: version=${app.versionCode}, restriction=${app.restrictionCode}, source=${app.source}, free=${app.isFree}")
            }
            fun eligible(app: App): Boolean = app.packageName == packageName && app.isFree &&
                app.source == AppSource.GET_ITEMS && app.restrictionCode in setOf(1, 6)
            try {
                if (allowCompatibility && versionCode > 0 && original.code in setOf(2, 9)) {
                    val current = client.apps.details(packageName)
                    record("current", current)
                    if (eligible(current)) {
                        for (tv in candidateModes(tvOnly)) {
                            val label = if (tv) "TV" else "mobile"
                            val candidate = createClient(tv)
                            if (candidate == null || candidate === client) continue
                            val metadata = candidate.apps.details(packageName)
                            record(label, metadata)
                            if (eligible(metadata) && metadata.restrictionCode == 1 && metadata.versionCode > 0) {
                                try {
                                    // The callback retains the caller's version, certificate and patch parameters.
                                    val files = deliver(candidate)
                                    if (tv) TvAppPolicy.rememberTvApps(listOf(metadata))
                                    return Files(files, candidate)
                                } catch (refused: PlayException.AppNotSupported) {
                                    report.append("\n$label delivery: AppNotSupported(${refused.code})")
                                }
                            } else if (!eligible(metadata) || metadata.restrictionCode != 6) {
                                break
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                report.append("\nRetry stopped: ${error.javaClass.simpleName}")
                if (error is PlayException.RequiresAccount || error is PlayException.AppNotPurchased ||
                    error is PlayException.Unauthorized
                ) {
                    error.addSuppressed(IllegalStateException(report.toString()))
                    throw error
                }
                // Preserve the initial refusal for inconclusive retries; never log signed URLs.
            }
            original.addSuppressed(IllegalStateException(report.toString()))
            throw original
        }
    }

    data class Result(
        val app: App,
        val client: PlayClient,
        val report: String,
        val usedTvProfile: Boolean = false
    )
    data class Files(val files: List<AppFile>, val client: PlayClient)
    private var cached: Pair<String, PlayClient>? = null

    @Synchronized private fun compatibleClient(tvOnly: Boolean): PlayClient? {
        val profile =
            DeviceCompatibilityProfile.forCatalog(spoofProvider.nativeDeviceProperties, tvOnly)
                ?: return null
        val locale = spoofProvider.locale
        val languages = spoofProvider.additionalLocales
        val key =
            profile.fingerprint + locale.toLanguageTag() +
                languages.joinToString { it.toLanguageTag() }
        cached?.takeIf { it.first == key }?.let { return it.second }
        return PlayClient(engine, DefaultPlaySessions(engine, profile, locale, languages)).also {
            cached = key to it
        }
    }

    fun runtimeSummary(): String {
        val native = spoofProvider.nativeDeviceProperties
        return "ABIs=${native.getProperty(
            "Platforms"
        )}; Android API=${native.getProperty("Build.VERSION.SDK_INT")}"
    }

    /** Retry an explicit delivery refusal without changing the requested package or version. */
    suspend fun resolveDelivery(
        packageName: String,
        versionCode: Long,
        client: PlayClient,
        allowCompatibility: Boolean,
        tvOnly: Boolean,
        deliver: suspend (PlayClient) -> List<AppFile>
    ): Files = resolveDeliveryUsing(
        packageName, versionCode, client, allowCompatibility, tvOnly,
        runtimeSummary(), ::compatibleClient
    ) { candidate ->
        deliver(candidate).also { files ->
            com.aurora.store.util.DeliveryAbi.requireCompatible(
                files.map { it.name }, android.os.Build.SUPPORTED_ABIS.toList()
            )
        }
    }

    suspend fun resolve(
        packageName: String,
        client: PlayClient,
        allowCompatibility: Boolean,
        tvOnly: Boolean = false
    ): Result {
        val result =
            resolveUsing(packageName, client, allowCompatibility, tvOnly, ::compatibleClient)
        if (result.usedTvProfile) TvAppPolicy.rememberTvApps(listOf(result.app))
        return result
    }
}
