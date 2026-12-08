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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aurora.store.data.installer.AdbInstaller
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
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pending = remember { AtomicReference<AdbWire?>(null) }
    DisposableEffect(Unit) { onDispose { pending.getAndSet(null)?.close() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Built-in ADB (TCP)") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Enable network debugging on this STB and approve Aurora’s ADB key. The default address connects to this box. This does not enable debugging automatically and does not use Shizuku. Wireless pairing/TLS endpoints are not supported."
                )
                OutlinedTextField(
                    host,
                    {
                        host = it
                    },
                    label = { Text("STB address") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                )
                OutlinedTextField(
                    port,
                    {
                        port = it
                    },
                    label = { Text("ADB TCP port") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (busy) Text("Connecting… Accept the authorization prompt on the STB if shown.")
                error?.let { Text(it) }
                Text(
                    "Use only a trusted debugging connection. Aurora stores its own key privately and outside backups. Disconnect or disable network debugging when it is no longer needed."
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && host.isNotBlank() && port.toIntOrNull() in 1..65535,
                onClick = {
                    busy = true
                    error = null
                    val address = host.trim()
                    val number = port.toInt()
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                AdbWire().use { wire ->
                                    pending.set(wire)
                                    wire.connect(address, number, AdbIdentity.load(context))
                                    check(
                                        Regex(
                                            "(?:^|\\s)uid=(?:2000|0)\\("
                                        ).containsMatchIn(wire.exec("id"))
                                    ) {
                                        "The connection did not provide Android shell installation access"
                                    }
                                }
                            }
                            check(
                                Preferences.getPrefs(
                                    context
                                ).edit().putString(AdbInstaller.HOST, address)
                                    .putInt(AdbInstaller.PORT, number).commit()
                            ) {
                                "Could not save ADB configuration"
                            }
                            onConfigured()
                        } catch (
                            cancelled: CancellationException
                        ) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error =
                                failure.message ?: "ADB connection failed"
                        } finally {
                            pending.getAndSet(null)?.close()
                            busy = false
                        }
                    }
                }
            ) { Text("Test connection and select") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
