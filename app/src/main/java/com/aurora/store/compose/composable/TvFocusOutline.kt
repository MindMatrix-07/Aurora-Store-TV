/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aurora.store.BuildConfig

/** Outline is drawn inside layout bounds and never changes the size of a focused row. */
fun Modifier.tvFocusOutline(): Modifier = if (BuildConfig.FLAVOR != "tv") {
    this
} else {
    composed {
        var focused by remember { mutableStateOf(false) }
        onFocusChanged { focused = it.hasFocus }.border(
            2.dp,
            if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
            RoundedCornerShape(8.dp)
        )
    }
}
