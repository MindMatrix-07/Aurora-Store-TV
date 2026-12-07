/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.login

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleLoginValidationTest {
    @Test
    fun acceptsOnlyTheGoogleHttpsOrigin() {
        listOf(
            "https://accounts.google.com/EmbeddedSetup",
            "https://accounts.google.com:443/signin?continue=%2FEmbeddedSetup#profile",
            "HTTPS://ACCOUNTS.GOOGLE.COM/"
        ).forEach { assertTrue(it, trustedGooglePage(it)) }
    }

    @Test
    fun rejectsHostileOrAmbiguousOrigins() {
        listOf(
            null,
            "",
            "http://accounts.google.com/",
            "javascript:alert(1)",
            "file:///accounts.google.com",
            "//accounts.google.com/",
            "https://accounts.google.com.evil.example/",
            "https://evil.example/accounts.google.com",
            "https://accounts.google.com@evil.example/",
            "https://evil.example@accounts.google.com/",
            "https://user:password@accounts.google.com/",
            "https://@accounts.google.com/",
            "https://accounts.google.com:80/",
            "https://accounts.google.com:444/",
            "https://accounts.google.com:/",
            "https://accounts.google.com:0443/",
            "https://accounts.google.com./",
            "https://%61ccounts.google.com/",
            "https://accounts.google.com%2Fevil.example/",
            "https://accounts.google.com\\@evil.example/",
            "https://accounts.google.com/\n"
        ).forEach { assertFalse("Unexpected trusted URL: $it", trustedGooglePage(it)) }
    }

    @Test
    fun acceptsDecodedAccountEmails() {
        listOf("person@gmail.com", "first.last+tv@example.co.uk", "User@EXAMPLE.COM")
            .forEach { assertTrue(it, validEmail(it)) }
    }

    @Test
    fun rejectsNullMalformedAndUndecodedEmails() {
        listOf(
            null, "", " ", "null", "NULL", "\"null\"", "\"person@gmail.com\"",
            "person", "person@", "@gmail.com", "person@@gmail.com", "person@localhost",
            " person@gmail.com", "person@gmail.com\n", "a..b@gmail.com", ".a@gmail.com",
            "a.@gmail.com", "person@-example.com", "person@example-.com", "person@a..com",
            "a".repeat(65) + "@gmail.com", "person@" + "a".repeat(64) + ".com"
        ).forEach { assertFalse("Unexpected valid email: $it", validEmail(it)) }
    }
}
