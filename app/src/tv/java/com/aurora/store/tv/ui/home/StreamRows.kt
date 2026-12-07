/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    val clusters = streamBundle?.clusters.orEmpty().distinctBy { it.id }
        .filter { it.title.isNotBlank() && it.apps.isNotEmpty() }
    if (clusters.isEmpty()) {
        TvStatus(stringResource(R.string.no_apps_available))
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "featured") {
            FeaturedApp(
                app = clusters.first().apps.first(),
                onClick = { onAppClick(clusters.first().apps.first()) },
                actionModifier = Modifier.restoreAppFocus(
                    "featured",
                    restoreFocusKey,
                    onFocusKeyChanged
                )
            )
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
private fun FeaturedApp(app: App, onClick: () -> Unit, actionModifier: Modifier = Modifier) {
    Box(
        modifier = Modifier.padding(horizontal = 48.dp).fillMaxWidth().height(236.dp)
            .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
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
            modifier = Modifier.align(Alignment.CenterStart).padding(28.dp).widthIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                overflow = TextOverflow.Ellipsis
            )
            Text(app.developerName, color = Color(0xFFCBD0D8))
            Button(onClick = onClick, modifier = actionModifier) {
                Text(stringResource(R.string.tv_view_app))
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
