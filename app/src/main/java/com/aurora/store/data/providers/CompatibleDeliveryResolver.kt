/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.providers

import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppSource
import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.session.DefaultPlaySessions
import com.aurora.store.util.DeviceCompatibilityProfile
import com.aurora.store.util.TvAppPolicy
import javax.inject.Inject
import javax.inject.Singleton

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
    }

    data class Result(
        val app: App,
        val client: PlayClient,
        val report: String,
        val usedTvProfile: Boolean = false
    )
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
