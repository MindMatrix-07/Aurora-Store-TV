/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.providers

import com.aurora.gplayapi.net.CachePolicy
import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.net.HttpResponse
import com.aurora.gplayapi.net.PlayRequest
import java.net.URI

/** Delivery responses depend on the requesting device profile, including its native ABIs. */
class FreshDeliveryHttpEngine(private val delegate: HttpEngine) : HttpEngine {
    override suspend fun execute(request: PlayRequest): HttpResponse {
        val delivery = URI(request.url).path == "/fdfe/delivery"
        return delegate.execute(
            if (delivery) request.copy(
                cachePolicy = CachePolicy.NoCache,
                headers = request.headers.filterKeys { !it.equals("Pragma", true) } +
                    ("Pragma" to "no-cache")
            ) else request
        )
    }
}
