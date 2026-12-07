/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.aurora.gplayapi.model.Artwork
import com.aurora.store.R
import com.aurora.store.tv.ui.commons.Button
import kotlinx.coroutines.android.awaitFrame

@Composable
internal fun ScreenshotDialog(
    screenshots: List<Artwork>,
    index: Int,
    onIndexChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        Surface {
            Column(
                modifier = Modifier.padding(dimensionResource(R.dimen.spacing_large)),
                verticalArrangement = Arrangement.spacedBy(
                    dimensionResource(R.dimen.spacing_medium)
                )
            ) {
                AsyncImage(
                    model = screenshots.getOrNull(index)?.url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(
                        dimensionResource(R.dimen.spacing_medium)
                    )
                ) {
                    Button(onClick = { onIndexChange(index - 1) }, enabled = index > 0) {
                        Text("◀")
                    }
                    Button(onClick = onDismiss, modifier = Modifier.focusRequester(closeFocus)) {
                        Text(stringResource(R.string.action_ok))
                    }
                    Button(
                        onClick = { onIndexChange(index + 1) },
                        enabled =
                        index < screenshots.lastIndex
                    ) {
                        Text("▶")
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        awaitFrame()
        closeFocus.requestFocus()
    }
}
