/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.StreamBundle
import com.aurora.gplayapi.model.StreamCluster
import com.aurora.store.R
import com.aurora.store.tv.ui.commons.AppCard
import com.aurora.store.tv.ui.commons.Button
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay

@Composable
fun StreamRows(
    streamBundle: StreamBundle?,
    onAppClick: (App) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit = {},
    onLoadCluster: (StreamCluster) -> Unit = {},
    restoreFocusKey: String? = null,
    onFocusKeyChanged: (String) -> Unit = {}
) {
    val rawApps =
        remember(streamBundle) {
            streamBundle?.clusters.orEmpty().flatMap { it.apps }.distinctBy { it.packageName }
        }
    var filterRetry by remember { mutableIntStateOf(0) }
    val selection = com.aurora.store.tv.ui.commons.filteredCatalogApps(
        rawApps, fromTvStream = true, retry = filterRetry
    )
    val allowed = selection.apps
    val packages = remember(allowed) { allowed.map { it.packageName }.toSet() }
    val clusters =
        remember(streamBundle, packages) {
            streamBundle?.clusters.orEmpty().distinctBy { it.id }
                .map { it.copy(apps = it.apps.filter { app -> app.packageName in packages }) }
                .filter { it.title.isNotBlank() && it.apps.isNotEmpty() }
        }
    val listState = rememberLazyListState()
    val heroVisible by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val featured =
        remember(clusters) { featuredSuggestions(clusters.map { it.apps }) { it.packageName } }
    var featuredIndex by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var featuredFocused by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    LaunchedEffect(featured, featuredFocused, resumed, heroVisible) {
        if (!featuredFocused && resumed && heroVisible && featured.size > 1) {
            while (true) {
                delay(7000)
                featuredIndex = (featuredIndex + 1) % featured.size
            }
        }
    }
    if (clusters.isEmpty()) {
        Column(modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (selection.checking) {
                androidx.compose.material3.CircularProgressIndicator()
                Text(stringResource(R.string.device_compatible_checking))
            } else {
                Text(stringResource(when {
                    selection.unverified -> R.string.device_compatible_unverified
                    selection.deviceOnly -> R.string.device_compatible_empty
                    else -> R.string.no_apps_available
                }))
                if (selection.unverified) Button(onClick = { filterRetry++ }) {
                    Text(stringResource(R.string.action_retry))
                }
                if (streamBundle?.hasNext() == true) Button(onClick = onLoadMore) {
                    Text(stringResource(R.string.tv_more_apps))
                }
            }
        }
        return
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "featured") {
            Crossfade(
                featuredIndex % featured.size,
                animationSpec = tween(600),
                label = "featured"
            ) { index ->
                FeaturedApp(
                    app = featured.getOrNull(index) ?: return@Crossfade,
                    onClick = { featured.getOrNull(index)?.let(onAppClick) },
                    actionModifier = Modifier.onFocusChanged {
                        featuredFocused = it.hasFocus
                    }.restoreAppFocus(
                        "featured",
                        restoreFocusKey,
                        onFocusKeyChanged
                    )
                )
            }
        }
        items(items = clusters, key = { "cluster_${it.id}" }) { cluster ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = cluster.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 48.dp)
                )
                LazyRow(
                    modifier = Modifier.focusRestorer().focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(horizontal = 48.dp, vertical = 12.dp)
                ) {
                    items(
                        items = cluster.apps.distinctBy {
                            it.packageName
                        },
                        key = { it.packageName }
                    ) { app ->
                        AppCard(
                            app = app,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.restoreAppFocus(
                                "${cluster.id}/${app.packageName}",
                                restoreFocusKey,
                                onFocusKeyChanged
                            )
                        )
                    }
                    if (cluster.hasNext()) {
                        item(key = "more") {
                            Button(onClick = { onLoadCluster(cluster) }) {
                                Text(stringResource(R.string.tv_more_row, cluster.title))
                            }
                        }
                    }
                }
            }
        }
        if (selection.checking || selection.unverified) {
            item(key = "compatibility_status") {
                Column(Modifier.padding(horizontal = 48.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(if (selection.checking) R.string.device_compatible_checking else R.string.device_compatible_unverified))
                    if (!selection.checking) Button(onClick = { filterRetry++ }) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
        }
        if (streamBundle?.hasNext() == true) {
            item(key = "more") {
                Button(onClick = onLoadMore, modifier = Modifier.padding(horizontal = 48.dp)) {
                    Text(stringResource(R.string.tv_more_apps))
                }
            }
        }
    }
}

@Composable
internal fun FeaturedApp(app: App, onClick: () -> Unit, actionModifier: Modifier = Modifier) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val typography = MaterialTheme.typography
    val cardHeight = with(density) {
        maxOf(
            272.dp,
            48.dp + 24.dp + typography.labelLarge.lineHeight.toDp() +
                typography.headlineLarge.lineHeight.toDp() * 2 +
                typography.bodyMedium.lineHeight.toDp() +
                maxOf(48.dp, typography.labelLarge.lineHeight.toDp() + 20.dp)
        )
    }
    Box(
        modifier = Modifier.padding(horizontal = 48.dp).fillMaxWidth().height(cardHeight)
            .graphicsLayer {
                shape = RoundedCornerShape(16.dp)
                clip = true
                compositingStrategy = CompositingStrategy.Offscreen
            }.background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        AsyncImage(
            model = app.coverArtwork.url.ifBlank { app.iconArtwork.url },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF101318), Color(0xE6101318), Color.Transparent)
                )
            )
        )
        Column(
            modifier = Modifier.align(Alignment.CenterStart).padding(24.dp).widthIn(max = 420.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.tv_featured),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                app.displayName,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                app.developerName,
                style = typography.bodyMedium,
                color = Color(0xFFCBD0D8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Button(onClick = onClick, modifier = actionModifier) {
                Text(
                    stringResource(R.string.tv_view_app),
                    style = typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun Modifier.restoreAppFocus(
    key: String,
    restoreKey: String?,
    onFocused: (String) -> Unit
): Modifier {
    val requester = remember { FocusRequester() }
    // Snapshot the requested target on composition entry; later focus movement must not cause
    // effects in other cards to steal focus back from the remote.
    val shouldRestore = remember { key == restoreKey }
    LaunchedEffect(Unit) {
        if (shouldRestore) {
            awaitFrame()
            runCatching { requester.requestFocus() }
        }
    }
    return focusRequester(requester).onFocusChanged { if (it.isFocused) onFocused(key) }
}
