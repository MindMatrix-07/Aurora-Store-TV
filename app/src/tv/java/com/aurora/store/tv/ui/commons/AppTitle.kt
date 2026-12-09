/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui.commons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.model.App
import com.aurora.store.R
import com.aurora.store.util.TvAppPolicy

/** General-mode badge requires TV catalog/surface evidence; TV-only mode needs no badge. */
@Composable
fun AppTitle(
    app: App,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    minLines: Int = 1
) {
    val tvPackages by TvAppPolicy.knownTvPackages.collectAsStateWithLifecycle()
    val tvOnly = rememberTvOnly()
    val tv = !tvOnly && (app.packageName in tvPackages || TvAppPolicy.hasTvSurface(app))
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            app.displayName,
            modifier = Modifier.weight(1f, fill = false),
            style = style,
            color = color,
            maxLines = maxLines,
            minLines = minLines,
            overflow = TextOverflow.Ellipsis
        )
        if (tv) {
            val description = stringResource(R.string.tv_app_badge_description)
            Text(
                stringResource(R.string.tv_app_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.secondaryContainer,
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .semantics { contentDescription = description }
            )
        }
    }
}
