/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import android.content.ActivityNotFoundException
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.text.HtmlCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.aurora.extensions.requiresGMS
import com.aurora.extensions.requiresObbDir
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.SectionHeader
import com.aurora.store.compose.composable.app.AnimatedAppIcon
import com.aurora.store.compose.composable.tvFocusOutline
import com.aurora.store.compose.ui.details.composable.Changelog
import com.aurora.store.compose.ui.details.composable.Compatibility
import com.aurora.store.compose.ui.details.composable.DataSafety
import com.aurora.store.compose.ui.details.composable.DeveloperDetails
import com.aurora.store.compose.ui.details.composable.Privacy
import com.aurora.store.data.model.AppState
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.model.StorageRequirement
import com.aurora.store.data.model.resolveTrackers
import com.aurora.store.tv.ui.commons.ActionIcon
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.tv.ui.commons.StoreLogo
import com.aurora.store.tv.ui.downloads.DownloadProgress
import com.aurora.store.util.PackageUtil
import com.aurora.store.viewmodel.details.AppDetailsViewModel
import kotlinx.coroutines.android.awaitFrame

@Composable
fun AppDetailsScreen(
    packageName: String,
    onBack: () -> Unit = {},
    onDownloads: () -> Unit = {},
    viewModel: AppDetailsViewModel = hiltViewModel(key = packageName),
    downloadsViewModel: DetailsDownloadsViewModel = hiltViewModel(key = "$packageName/downloads")
) {
    val context = LocalContext.current
    val ratingLocale = androidx.core.os.ConfigurationCompat.getLocales(
        androidx.compose.ui.platform.LocalConfiguration.current
    )[0] ?: java.util.Locale.ROOT
    val installWithPermissions = rememberInstallWithPermissions()
    val reviewUpdate = rememberUpdateReview(viewModel::getNewTrackers)
    val app by viewModel.app.collectAsStateWithLifecycle()
    val appState by viewModel.state.collectAsStateWithLifecycle()
    val downloads by downloadsViewModel.downloads.collectAsStateWithLifecycle()
    val download = downloads.find {
        it.packageName == packageName &&
            (app?.versionCode == 0L || it.versionCode == app?.versionCode)
    }
    // The shared state bridges COMPLETED to Installing, but cached APKs and a missed system
    // prompt must remain actionable on TV. enqueueDownload reuses verified files for installation.
    val state = when (download?.status) {
        DownloadStatus.INSTALLING -> AppState.Installing(0f)
        DownloadStatus.COMPLETED, DownloadStatus.AWAITING_INSTALL -> when (appState) {
            is AppState.Installing -> if (PackageUtil.isInstalled(context, packageName)) {
                AppState.Updatable
            } else {
                AppState.Unavailable
            }
            else -> appState
        }
        else -> appState
    }
    val canDownload by viewModel.canDownload.collectAsStateWithLifecycle()
    var storageWarning by remember(packageName) { mutableStateOf<StorageRequirement?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.storageWarning.collect { storageWarning = it }
    }
    storageWarning?.let { requirement ->
        StorageWarningDialog(requirement) { storageWarning = null }
    }
    val featuredReviews by viewModel.featuredReviews.collectAsStateWithLifecycle()
    val dataSafetyReport by viewModel.dataSafetyReport.collectAsStateWithLifecycle()
    val exodusReport by viewModel.exodusReport.collectAsStateWithLifecycle()
    val plexusScores by viewModel.plexusScores.collectAsStateWithLifecycle()
    val trackerCatalogue by viewModel.exodusTrackers.collectAsStateWithLifecycle()
    val installError by viewModel.installError.collectAsStateWithLifecycle()

    LaunchedEffect(packageName, viewModel) { viewModel.fetchAppDetails(packageName) }

    if (app == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(
                dimensionResource(R.dimen.tv_content_padding)
            ),
            verticalArrangement = Arrangement.spacedBy(
                dimensionResource(R.dimen.spacing_large),
                Alignment.CenterVertically
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
            val currentState = state
            if (currentState is AppState.Error) {
                currentState.message?.let { Text(it) }
                Button(onClick = { viewModel.fetchAppDetails(packageName) }) {
                    Text(stringResource(R.string.action_retry))
                }
            } else {
                CircularProgressIndicator()
                Text(stringResource(R.string.loading))
            }
        }
        return
    }

    val loadedApp = app!!
    val focusRequester = remember { FocusRequester() }

    var showFullDescription by remember(packageName) { mutableStateOf(false) }
    var showPermissions by remember(packageName) { mutableStateOf(false) }
    var showTrackers by remember(packageName) { mutableStateOf(false) }
    var showReviews by remember(packageName) { mutableStateOf(false) }
    var screenshotIndex by remember(packageName) { mutableStateOf<Int?>(null) }
    screenshotIndex?.let { index ->
        ScreenshotDialog(
            screenshots = loadedApp.screenshots.distinctBy { it.url },
            index = index,
            onIndexChange = { screenshotIndex = it },
            onDismiss = { screenshotIndex = null }
        )
    }

    LaunchedEffect(packageName) {
        awaitFrame()
        runCatching { focusRequester.requestFocus() }
    }

    installError?.let { err ->
        InstallErrorDialog(
            app = loadedApp,
            error = err.error,
            extra = err.extra,
            onDismiss = viewModel::dismissInstallError
        )
    }

    val listState = rememberLazyListState()
    var headerFocused by remember { mutableStateOf(false) }
    LaunchedEffect(headerFocused) {
        if (headerFocused) listState.scrollToItem(0)
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = dimensionResource(R.dimen.tv_content_padding))
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                vertical = dimensionResource(R.dimen.tv_content_padding)
            ),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large))
        ) {
            item(key = "navigation") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        vertical = dimensionResource(R.dimen.spacing_small)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(
                        dimensionResource(R.dimen.spacing_medium)
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionIcon(
                        R.drawable.ic_arrow_back,
                        stringResource(R.string.action_back),
                        onBack
                    )
                    StoreLogo()
                    Spacer(Modifier.weight(1f))
                    ActionIcon(
                        R.drawable.ic_download_manager,
                        stringResource(R.string.action_filter_downloads),
                        onDownloads
                    )
                }
            }
            item(key = "app-header") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedAppIcon(
                                modifier = Modifier.size(88.dp),
                                iconUrl = loadedApp.iconArtwork.url,
                                progress = state.progress(),
                                inProgress = state.inProgress()
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    loadedApp.displayName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (loadedApp.developerName.isNotBlank()) {
                                    Text(
                                        loadedApp.developerName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                val status =
                                    statusText(loadedApp.versionName, loadedApp.versionCode, state)
                                if (status.isNotBlank()) {
                                    Text(status, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            InstallButton(
                                state = state,
                                canInstall = loadedApp.isFree ||
                                    canDownload ||
                                    download?.status in DownloadStatus.installable,
                                onInstall = {
                                    val permissions = if (PackageUtil.isInstalled(
                                            context,
                                            packageName
                                        )
                                    ) {
                                        PackageUtil.getNewPermissions(
                                            context,
                                            packageName,
                                            loadedApp.permissions
                                        )
                                    } else {
                                        emptyList()
                                    }
                                    reviewUpdate(
                                        listOf(UpdateReviewTarget(packageName, permissions))
                                    ) {
                                        installWithPermissions(
                                            loadedApp.fileList.requiresObbDir()
                                        ) {
                                            viewModel.enqueueDownload(loadedApp)
                                        }
                                    }
                                },
                                onCancel = { viewModel.cancelDownload(loadedApp) },
                                onOpen = {
                                    val launchIntent = PackageUtil.getLaunchIntent(
                                        context,
                                        packageName
                                    )
                                    if (launchIntent != null) {
                                        try {
                                            context.startActivity(launchIntent)
                                        } catch (_: ActivityNotFoundException) {
                                            context.toast(R.string.unable_to_open)
                                        }
                                    } else {
                                        context.toast(R.string.unable_to_open)
                                    }
                                },
                                modifier = Modifier.width(144.dp).focusRequester(focusRequester)
                                    .onFocusChanged { headerFocused = it.hasFocus }
                            )
                        }
                        DetailsMetadata(loadedApp)
                        download?.let { DownloadProgress(it) }
                    }
                }
            }

            if (loadedApp.changes.isNotBlank()) {
                item {
                    Column(Modifier.tvFocusOutline().focusable()) {
                        Changelog(changelog = loadedApp.changes)
                    }
                }
            }

            // More about app — clickable header expands the full description inline.
            item {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.details_more_about_app),
                        subtitle = loadedApp.shortDescription,
                        onClick = { showFullDescription = !showFullDescription }
                    )
                    if (showFullDescription) {
                        Text(
                            text = HtmlCompat.fromHtml(
                                loadedApp.description,
                                HtmlCompat.FROM_HTML_MODE_LEGACY
                            ).toString().trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(
                                horizontal = dimensionResource(R.dimen.tv_content_padding)
                            ).tvFocusOutline().focusable()
                        )
                    }
                }
            }

            if (loadedApp.screenshots.isNotEmpty()) {
                item {
                    DetailsScreenshots(
                        screenshots = loadedApp.screenshots,
                        onScreenshot = { screenshotIndex = it }
                    )
                }
            }

            item {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.details_ratings),
                        subtitle = if (loadedApp.rating.average > 0) {
                            String.format(
                                ratingLocale,
                                "%.1f / 5",
                                loadedApp.rating.average
                            ) +
                                "  •  " + loadedApp.rating.abbreviatedLabel
                        } else {
                            null
                        },
                        onClick = { showReviews = !showReviews }
                    )
                    if (showReviews) {
                        featuredReviews.forEach { review ->
                            Text(
                                text = listOf(review.title, review.comment)
                                    .filter { it.isNotBlank() }.joinToString("\n"),
                                modifier = Modifier.padding(
                                    vertical = dimensionResource(R.dimen.spacing_small)
                                ).tvFocusOutline().focusable(),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            item {
                Column(Modifier.tvFocusOutline().focusable()) {
                    Compatibility(needsGms = loadedApp.requiresGMS(), plexusScores = plexusScores)
                }
            }

            // Permissions — clickable header expands the requested-permission list inline.
            item {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.details_permission),
                        subtitle = if (loadedApp.permissions.isNotEmpty()) {
                            stringResource(
                                R.string.permissions_requested,
                                loadedApp.permissions.size
                            )
                        } else {
                            stringResource(R.string.details_no_permission)
                        },
                        onClick = if (loadedApp.permissions.isNotEmpty()) {
                            { showPermissions = !showPermissions }
                        } else {
                            null
                        }
                    )
                    if (showPermissions) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = dimensionResource(R.dimen.tv_content_padding)
                            )
                        ) {
                            loadedApp.permissions.forEach { permission ->
                                Text(
                                    text = permission,
                                    modifier = Modifier.tvFocusOutline().focusable(),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            dataSafetyReport?.let { report ->
                item { DataSafety(report = report, privacyPolicyUrl = loadedApp.privacyPolicyUrl) }
            }

            // Privacy (Exodus) — clickable header expands the resolved tracker list inline.
            item {
                val hasTrackers = (exodusReport?.trackers?.isNotEmpty() == true)
                Column {
                    Privacy(
                        report = exodusReport,
                        onNavigateToDetailsExodus = if (hasTrackers) {
                            { showTrackers = !showTrackers }
                        } else {
                            null
                        }
                    )
                    if (showTrackers) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = dimensionResource(R.dimen.tv_content_padding)
                            )
                        ) {
                            exodusReport?.resolveTrackers(trackerCatalogue)?.forEach { tracker ->
                                Text(
                                    text = tracker.name,
                                    modifier = Modifier.tvFocusOutline().focusable(),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item {
                DeveloperDetails(
                    address = loadedApp.developerAddress,
                    website = loadedApp.developerWebsite,
                    email = loadedApp.developerEmail
                )
            }
        }
    }
}

@Composable
private fun statusText(versionName: String, versionCode: Long, state: AppState): String =
    when (state) {
        is AppState.Downloading -> "${state.progress.toInt()}%"
        is AppState.Installing -> stringResource(R.string.action_installing)
        is AppState.Queued -> stringResource(R.string.status_queued)
        is AppState.Purchasing -> stringResource(R.string.preparing_to_download)
        is AppState.Verifying -> stringResource(R.string.verifying_downloads)
        is AppState.Installed -> if (state.versionName.isNotBlank() && state.versionCode > 0) {
            stringResource(R.string.version, state.versionName, state.versionCode)
        } else {
            ""
        }
        else -> if (versionName.isNotBlank() && versionCode > 0) {
            stringResource(R.string.version, versionName, versionCode)
        } else {
            ""
        }
    }
