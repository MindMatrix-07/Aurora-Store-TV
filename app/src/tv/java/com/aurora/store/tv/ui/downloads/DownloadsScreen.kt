/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.requiresObbDir
import com.aurora.store.R
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.data.helper.DownloadHelper
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.room.download.Download
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.tv.ui.details.rememberInstallWithPermissions
import com.aurora.store.util.CommonUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltViewModel
class TvDownloadsViewModel @Inject constructor(private val helper: DownloadHelper) : ViewModel() {
    val downloads = helper.downloadsList
    fun cancel(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) { helper.cancelDownload(packageName) }
    }
    fun retry(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) { helper.retryDownload(packageName) }
    }
    fun install(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) { helper.installPending(packageName) }
    }
    fun clearFinished() {
        viewModelScope.launch(Dispatchers.IO) { helper.clearFinishedDownloads() }
    }
}

@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    onAppClick: (String) -> Unit,
    viewModel: TvDownloadsViewModel = hiltViewModel()
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val installWithPermissions = rememberInstallWithPermissions()
    DownloadsContent(
        downloads = downloads,
        onBack = onBack,
        onAppClick = onAppClick,
        onCancel = viewModel::cancel,
        onRetry = viewModel::retry,
        onInstall = { download ->
            installWithPermissions(download.fileList.requiresObbDir()) {
                viewModel.install(download.packageName)
            }
        },
        onClearFinished = viewModel::clearFinished
    )
}

@Composable
internal fun DownloadsContent(
    downloads: List<Download>,
    onBack: () -> Unit,
    onAppClick: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onInstall: (Download) -> Unit,
    onClearFinished: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
            Text(
                stringResource(R.string.action_filter_downloads),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium
            )
            Button(onClick = onClearFinished, enabled = downloads.any { it.isFinished }) {
                Text(stringResource(R.string.download_clear_finished))
            }
        }
        if (downloads.isEmpty()) {
            Text(stringResource(R.string.tv_downloads_empty), Modifier.padding(vertical = 40.dp))
        }
        LazyColumn(
            contentPadding = PaddingValues(4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val active = downloads.filter { it.isActive || it.status == DownloadStatus.INSTALLING }
            val finished = downloads.filterNot { it in active }
            items(active + finished, key = { it.packageName }) { download ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedAppIcon(
                                iconUrl = download.iconURL,
                                modifier = Modifier.size(64.dp),
                                inProgress =
                                download.isActive ||
                                    download.status == DownloadStatus.INSTALLING,
                                progress = download.progress.toFloat()
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    download.displayName,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    download.packageName,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(onClick = { onAppClick(download.packageName) }) {
                                Text(stringResource(R.string.details_more_info))
                            }
                        }
                        DownloadProgress(download)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            when {
                                download.isActive -> Button(onClick = {
                                    onCancel(download.packageName)
                                }) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                                download.status in DownloadStatus.installable -> Button(onClick = {
                                    onInstall(download)
                                }) {
                                    Text(stringResource(R.string.action_install))
                                }
                                download.status in
                                    setOf(
                                        DownloadStatus.FAILED,
                                        DownloadStatus.CANCELLED,
                                        DownloadStatus.UNAVAILABLE
                                    ) ->
                                    Button(onClick = {
                                        onRetry(download.packageName)
                                    }) { Text(stringResource(R.string.action_retry)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DownloadProgress(download: Download) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            listOfNotNull(
                stringResource(download.status.localized),
                if (download.status ==
                    DownloadStatus.DOWNLOADING
                ) {
                    "${download.progress.coerceIn(0, 100)}%"
                } else {
                    null
                },
                download.size.takeIf { it > 0 }?.let { CommonUtil.addSiPrefix(it) },
                download.speed.takeIf { it > 0 && download.status == DownloadStatus.DOWNLOADING }
                    ?.let { "${CommonUtil.addSiPrefix(it)}/s" }
            ).joinToString("  •  "),
            style = MaterialTheme.typography.bodyMedium
        )
        when {
            download.status == DownloadStatus.DOWNLOADING -> LinearProgressIndicator(
                progress = {
                    download.progress.coerceIn(0, 100) / 100f
                },
                modifier = Modifier.fillMaxWidth()
            )
            download.isActive || download.status == DownloadStatus.INSTALLING ->
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}
