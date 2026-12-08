/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.providers

import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.web.PlayFormFactor
import com.aurora.gplayapi.web.WebPlayClient
import javax.inject.Inject

/** Each catalog owns a fixed form factor, including its in-flight pagination requests. */
class WebCatalogClientFactory @Inject constructor(
    private val engine: HttpEngine,
    private val spoofProvider: SpoofProvider
) {
    fun create(formFactor: PlayFormFactor): WebPlayClient =
        WebPlayClient(engine, locale = { spoofProvider.locale }, formFactor = { formFactor })
}
