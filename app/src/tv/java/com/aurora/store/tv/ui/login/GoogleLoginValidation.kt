/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.login

import java.net.URI

/** Exact HTTPS origin only; URI parsing rejects malformed/escaped authorities. */
internal fun trustedGooglePage(url: String?): Boolean {
    if (url == null) return false
    return runCatching {
        val uri = URI(url)
        uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals("accounts.google.com", ignoreCase = true) &&
            uri.rawUserInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            // Reject ambiguous empty ports ("host:") and alternate authority encodings.
            (
                uri.rawAuthority.equals("accounts.google.com", ignoreCase = true) ||
                    uri.rawAuthority.equals("accounts.google.com:443", ignoreCase = true)
                )
    }.getOrDefault(false)
}

private val emailLocalPart =
    Regex("[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*")
private val emailDomainLabel = Regex("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?")

/** Validate the decoded JavaScript result, including Google's literal null response. */
internal fun validEmail(email: String?): Boolean {
    if (email.isNullOrBlank() || email.equals("null", ignoreCase = true) || email.length > 254) {
        return false
    }
    val parts = email.split('@')
    if (parts.size != 2 || parts[0].length > 64 || !emailLocalPart.matches(parts[0])) return false
    val labels = parts[1].split('.')
    return labels.size >= 2 && labels.all(emailDomainLabel::matches)
}
