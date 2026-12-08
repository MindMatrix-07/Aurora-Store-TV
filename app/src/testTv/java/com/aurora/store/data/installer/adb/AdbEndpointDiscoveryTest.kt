/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdbEndpointDiscoveryTest {
    @Test fun candidatesStayOnThisDeviceAndIncludeReportedPorts() {
        val endpoints = AdbEndpointDiscovery.candidates(
            "192.0.2.9",
            6000,
            listOf(7777),
            listOf("192.0.2.2")
        )
        assertTrue(endpoints.contains(AdbEndpointDiscovery.Endpoint("192.0.2.2", 7777)))
        assertTrue(endpoints.contains(AdbEndpointDiscovery.Endpoint("127.0.0.1", 5555)))
        assertFalse(endpoints.any { it.host == "192.0.2.9" })
    }

    @Test fun invalidPortsAreExcludedAndCandidateCountIsBounded() {
        val endpoints = AdbEndpointDiscovery.candidates(
            "",
            -1,
            listOf(-1, 0, 65536),
            (1..100).map {
                "192.0.2.$it"
            }
        )
        assertTrue(endpoints.size <= 32)
        assertTrue(endpoints.all { it.port == 5555 })
    }
}
