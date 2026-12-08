/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import com.aurora.gplayapi.engine.OkHttpEngine
import com.aurora.gplayapi.model.ContentType
import com.aurora.gplayapi.web.PlayFormFactor
import com.aurora.gplayapi.web.WebPlayClient
import java.util.Locale
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in account-free integration check; ordinary CI stays independent of Play availability. */
class TvCatalogLiveTest {
    @Test fun tvCatalogReturnsAppsWithoutPerAppSurfaceFiltering() = runBlocking {
        assumeTrue(System.getenv("AURORA_TV_LIVE_TEST") == "1")
        val http = OkHttpClient.Builder().callTimeout(java.time.Duration.ofSeconds(60)).build()
        try {
            val client = WebPlayClient(OkHttpEngine(http), Locale.US, PlayFormFactor.TV)
            for (category in listOf(ContentType.APPLICATION, ContentType.GAME)) {
                val apps = client.streams.categoryStream(category).clusters.flatMap { it.apps }
                println(
                    "TV $category: ${apps.size} entries; ${apps.take(5).map {
                        it.packageName
                    }}"
                )
                assertTrue("TV $category catalog must not be empty", apps.isNotEmpty())
            }
        } finally {
            http.dispatcher.executorService.shutdown()
            http.connectionPool.evictAll()
        }
    }
}
