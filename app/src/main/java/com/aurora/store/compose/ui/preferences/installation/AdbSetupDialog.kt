/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.compose.ui.preferences.installation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.data.installer.AdbInstallResult
import com.aurora.store.data.installer.AdbInstaller
import com.aurora.store.data.installer.adb.AdbEndpointDiscovery
import com.aurora.store.data.installer.adb.AdbIdentity
import com.aurora.store.data.installer.adb.AdbWire
import com.aurora.store.util.Preferences
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AdbSetupDialog(onDismiss: () -> Unit, onConfigured: () -> Unit) {
    val context = LocalContext.current
    var host by remember {
        mutableStateOf(Preferences.getString(context, AdbInstaller.HOST).ifBlank { "127.0.0.1" })
    }
    var port by remember {
        mutableStateOf(Preferences.getInteger(context, AdbInstaller.PORT, 5555).toString())
    }
    var manual by remember { mutableStateOf(false) }
    var detected by remember { mutableStateOf<AdbEndpointDiscovery.Endpoint?>(null) }
    var discovering by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var errorResource by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val pending = remember { AtomicReference<AdbWire?>(null) }
    DisposableEffect(Unit) { onDispose { pending.getAndSet(null)?.close() } }

    fun discover() {
        if (busy || discovering) return
        discovering = true
        error = null
        errorResource = null
        scope.launch {
            try {
                detected = AdbEndpointDiscovery.find(context)
                detected?.let {
                    host = it.host
                    port = it.port.toString()
                }
                if (detected == null) errorResource = R.string.adb_detect_none
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorResource = R.string.adb_detect_none
            } finally {
                discovering = false
            }
        }
    }

    fun connect(address: String, number: Int) {
        busy = true
        error = null
        errorResource = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    AdbWire().use { wire ->
                        pending.set(wire)
                        wire.connect(address, number, AdbIdentity.load(context))
                        AdbInstallResult.requireShell(wire.exec("id"))
                    }
                    check(
                        Preferences.getPrefs(context).edit().putString(AdbInstaller.HOST, address)
                            .putInt(AdbInstaller.PORT, number).commit()
                    ) {
                        "Could not save ADB configuration"
                    }
                }
                onConfigured()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message
                if (error == null) errorResource = R.string.adb_connect_failed
            } finally {
                pending.getAndSet(null)?.close()
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) { discover() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.installer_adb_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.adb_detect_description))
                when {
                    discovering -> Text(stringResource(R.string.adb_detect_searching))
                    detected != null -> Text(
                        stringResource(
                            R.string.adb_detect_found,
                            detected!!.host,
                            detected!!.port
                        )
                    )
                }
                if (manual) {
                    OutlinedTextField(
                        host,
                        { host = it },
                        label = { Text(stringResource(R.string.adb_host)) },
                        singleLine = true,
                        enabled = !busy && !discovering,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    )
                    OutlinedTextField(
                        port,
                        { port = it },
                        label = { Text(stringResource(R.string.adb_port)) },
                        singleLine = true,
                        enabled = !busy && !discovering,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                if (busy) Text(stringResource(R.string.adb_connecting))
                error?.let { Text(it) }
                errorResource?.let { Text(stringResource(it)) }
                TextButton(enabled = !busy && !discovering, onClick = { discover() }) {
                    Text(stringResource(R.string.adb_detect_retry))
                }
                TextButton(enabled = !busy && !discovering, onClick = {
                    manual = !manual
                    error = null
                    errorResource = null
                }) {
                    Text(
                        stringResource(
                            if (manual) R.string.adb_use_detected else R.string.adb_manual
                        )
                    )
                }
                Text(stringResource(R.string.adb_connection_privacy))
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy &&
                    !discovering &&
                    if (manual) {
                        host.isNotBlank() && port.toIntOrNull() in 1..65535
                    } else {
                        detected != null
                    },
                onClick = {
                    if (manual) {
                        connect(host.trim(), port.toInt())
                    } else {
                        detected?.let { connect(it.host, it.port) }
                    }
                }
            ) {
                Text(
                    stringResource(
                        if (manual) R.string.adb_test_select else R.string.adb_connect_device
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}
