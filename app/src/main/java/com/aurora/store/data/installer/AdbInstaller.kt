/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.installer
import android.content.Context
import android.os.Process
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.data.event.InstallerEvent
import com.aurora.store.data.installer.adb.AdbIdentity
import com.aurora.store.data.installer.adb.AdbWire
import com.aurora.store.data.installer.base.InstallerBase
import com.aurora.store.data.model.Installer
import com.aurora.store.data.model.InstallerInfo
import com.aurora.store.data.room.download.Download
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class AdbInstaller @Inject constructor(
    @ApplicationContext private val context: Context
) : InstallerBase(context) {
    companion object {
        const val HOST = "ADB_INSTALL_HOST"
        const val PORT = "ADB_INSTALL_PORT"
        fun configured(context: Context) = Preferences.getString(context, HOST).isNotBlank() &&
            Preferences.getInteger(context, PORT, 0) in 1..65535
        val installerInfo get() = InstallerInfo(
            7,
            Installer.ADB,
            emptyList(),
            R.string.installer_adb_title,
            R.string.installer_adb_subtitle,
            R.string.installer_adb_description
        )
    }
    private val jobs = ConcurrentHashMap<String, Job>()
    private val serial = Mutex()

    @Volatile private var active: Pair<String, AdbWire>? = null
    override fun install(download: Download) {
        synchronized(jobs) {
            if (jobs[download.packageName]?.isActive == true) return
            val job = AuroraApp.scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
                serial.withLock {
                    super.install(download)
                    try {
                        check(configured(context)) {
                            "Configure and authorize Built-in ADB in Installation settings first."
                        }
                        AdbWire().use { wire ->
                            active = download.packageName to wire
                            wire.connect(
                                Preferences.getString(context, HOST),
                                Preferences.getInteger(context, PORT),
                                AdbIdentity.load(context)
                            )
                            AdbInstallResult.requireShell(wire.exec("id"))
                            AuroraApp.events.send(
                                InstallerEvent.Installing(download.packageName, 0f)
                            )
                            download.sharedLibs.forEach { lib ->
                                if (!PackageUtil.isSharedLibraryInstalled(
                                        context,
                                        lib.packageName,
                                        lib.versionCode
                                    )
                                ) {
                                    installFiles(wire, download, lib.packageName)
                                }
                            }
                            installFiles(wire, download)
                            AppInstaller.recordPlayAttributedInstall(context, download.packageName)
                            AuroraApp.events.send(InstallerEvent.Installed(download.packageName))
                            onInstallationSuccess()
                        }
                    } catch (
                        cancelled: CancellationException
                    ) {
                        throw cancelled
                    } catch (error: Exception) {
                        currentCoroutineContext().ensureActive()
                        postError(
                            download.packageName,
                            error.message ?: "ADB install failed",
                            if (error is java.security.GeneralSecurityException ||
                                error is ClassCastException
                            ) {
                                "Aurora could not load or use its local ADB key. This is not a network authorization failure. No system installer fallback was used."
                            } else {
                                "Check network debugging and Aurora's ADB authorization. No system installer fallback was used."
                            }
                        )
                    } finally {
                        active = null
                        removeFromInstallQueue(download.packageName)
                    }
                }
            }
            jobs[download.packageName] = job
            job.invokeOnCompletion { jobs.remove(download.packageName, job) }
            job.start()
        }
    }
    private fun installFiles(wire: AdbWire, item: Download, library: String = "") {
        val files = getFiles(item.packageName, item.versionCode, library).sortedBy { it.name }
        check(
            files.isNotEmpty() &&
                files.all {
                    it.length() > 0
                }
        ) { "No complete APK files are available" }
        val totalSize = files.sumOf { it.length() }
        val user = Process.myUid() / 100000
        val created = wire.exec(
            "pm install-create -r --user $user -i com.android.vending -S $totalSize"
        )
        val session = AdbInstallResult.parseSession(created) ?: throw IOException(created)
        var committed = false
        try {
            files.forEachIndexed { index, file ->
                AdbInstallResult.requireSuccess(
                    wire.exec(
                        "pm install-write -S ${file.length()} $session split_$index.apk -",
                        file
                    )
                )
            }
            AdbInstallResult.requireSuccess(wire.exec("pm install-commit $session"))
            committed = true
        } finally {
            if (!committed) {
                runCatching { wire.exec("pm install-abandon $session") }.onFailure {
                    // Cancellation closes the data socket; abandon on a fresh authorized connection.
                    AuroraApp.scope.launch(Dispatchers.IO) {
                        runCatching {
                            AdbWire().use { cleanup ->
                                cleanup.connect(
                                    Preferences.getString(context, HOST),
                                    Preferences.getInteger(context, PORT),
                                    AdbIdentity.load(context)
                                )
                                AdbInstallResult.requireShell(cleanup.exec("id"))
                                cleanup.exec("pm install-abandon $session")
                            }
                        }
                    }
                }
            }
        }
    }
    override fun cancelInstall(packageName: String) {
        jobs[packageName]?.cancel()
        active?.takeIf { it.first == packageName }?.second?.close()
    }
    override fun clearQueue() {
        jobs.keys.toList().forEach(::cancelInstall)
        super.clearQueue()
    }
}
