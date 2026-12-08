/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.installer

internal object AdbInstallResult {
    fun requireShell(result: String) {
        check(Regex("(?:^|\\s)uid=(?:2000|0)\\(").containsMatchIn(result)) {
            "Authorized ADB shell access is required"
        }
    }
    fun parseSession(output: String): Int? =
        Regex("^Success:.*\\[(\\d+)]", RegexOption.DOT_MATCHES_ALL)
            .find(output.trim())?.groupValues?.get(1)?.toIntOrNull()
    fun requireSuccess(output: String) {
        check(output.trim().startsWith("Success")) {
            output.ifBlank { "ADB package manager returned no success status" }
        }
    }
}
