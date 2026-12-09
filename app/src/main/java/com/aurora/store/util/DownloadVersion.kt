/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.util

import com.aurora.gplayapi.model.App

class MissingDownloadVersionException(report: String? = null) : IllegalStateException(report)

/** Never submit a placeholder version to delivery, or invent a version from a web listing. */
suspend fun resolveDownloadApp(app: App, fetch: suspend (String) -> App): App {
    val resolved = if (app.versionCode > 0) app else fetch(app.packageName)
    if (resolved.packageName != app.packageName || resolved.versionCode <= 0) {
        throw MissingDownloadVersionException()
    }
    return resolved
}
