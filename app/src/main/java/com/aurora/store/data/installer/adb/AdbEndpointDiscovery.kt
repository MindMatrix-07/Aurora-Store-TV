/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb

import android.content.Context
import com.aurora.store.data.installer.AdbInstaller
import com.aurora.store.util.Preferences
import java.net.NetworkInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

internal object AdbEndpointDiscovery {
    data class Endpoint(val host: String, val port: Int)

    /** Only known legacy ports on this device; no subnet scan, key offers or debugging changes. */
    suspend fun find(context: Context): Endpoint? = withContext(Dispatchers.IO) {
        val local = runCatching {
            NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp }
                .flatMap { it.inetAddresses.toList() }
                .filterNot { it.isLoopbackAddress || it.isLinkLocalAddress }
                .mapNotNull { it.hostAddress }
        }.getOrDefault(emptyList())
        fun property(name: String): Int? = runCatching {
            val process = ProcessBuilder("/system/bin/getprop", name).start()
            try {
                process.inputStream.bufferedReader().use { it.readText().trim().toIntOrNull() }
            } finally {
                process.destroy()
            }
        }.getOrNull()
        val endpoints = candidates(
            Preferences.getString(context, AdbInstaller.HOST),
            Preferences.getInteger(context, AdbInstaller.PORT, 0),
            listOfNotNull(property("service.adb.tcp.port"), property("persist.adb.tcp.port")),
            local
        )
        val limit = Semaphore(4)
        coroutineScope {
            endpoints.map { endpoint ->
                async {
                    limit.withPermit {
                        AdbWire().use { wire ->
                            endpoint.takeIf { wire.probe(it.host, it.port) }
                        }
                    }
                }
            }.awaitAll().firstOrNull { it != null }
        }
    }

    internal fun candidates(
        savedHost: String,
        savedPort: Int,
        reportedPorts: List<Int>,
        localAddresses: List<String>
    ): List<Endpoint> {
        val hosts = (listOf("127.0.0.1", "::1") + localAddresses).distinct().take(8)
        val ports = (listOf(savedPort) + reportedPorts + 5555).filter {
            it in 1..65535
        }.distinct().take(4)
        val saved = if (savedHost in hosts && savedPort in 1..65535) {
            listOf(Endpoint(savedHost, savedPort))
        } else {
            emptyList()
        }
        return (saved + hosts.flatMap { host -> ports.map { Endpoint(host, it) } }).distinct()
    }
}
