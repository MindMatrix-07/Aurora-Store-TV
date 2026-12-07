/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.Artwork
import com.aurora.store.R
import com.aurora.store.compose.composable.details.ScreenshotListItem
import com.aurora.store.compose.composable.tvFocusOutline
import com.aurora.store.util.CommonUtil

/** Missing catalog fields are omitted instead of showing 0 B, an empty date or an empty chip. */
@Composable
internal fun DetailsMetadata(app: App) {
    val context = LocalContext.current
    val labels = buildList {
        if (app.rating.average >
            0
        ) {
            add("★ ${app.labeledRating.ifBlank { app.rating.average.toString() }}")
        }
        if (app.installs >
            0
        ) {
            CommonUtil.addDiPrefix(app.installs)?.takeIf { it.isNotBlank() }?.let { count ->
                add(stringResource(R.string.tv_install_count, count))
            }
        }
        if (app.size > 0) add(Formatter.formatShortFileSize(context, app.size))
        if (app.updatedOn.isNotBlank()) add(app.updatedOn)
        add(stringResource(if (app.isFree) R.string.details_free else R.string.details_paid))
        add(
            stringResource(
                if (app.containsAds) R.string.details_contains_ads else R.string.details_no_ads
            )
        )
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(labels) { label ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    label,
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** A consistent thumbnail height keeps wide screenshots from dominating the TV viewport. */
@Composable
internal fun DetailsScreenshots(screenshots: List<Artwork>, onScreenshot: (Int) -> Unit) {
    val unique = screenshots.distinctBy { it.url }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.tv_screenshots),
            Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.titleMedium
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(unique, key = { it.url }) { artwork ->
                ScreenshotListItem(
                    modifier = Modifier.height(144.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .tvFocusOutline()
                        .clickable { onScreenshot(unique.indexOf(artwork)) },
                    url = "${artwork.url}=rw-w640-v1-e15"
                )
            }
        }
    }
}
