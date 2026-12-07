/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme as PhoneTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.aurora.store.compose.theme.AuroraTheme

/** Mirror the upstream appearance preferences into Compose for TV's separate theme locals. */
@Composable
fun Theme(content: @Composable () -> Unit) {
    AuroraTheme {
        val palette = PhoneTheme.colorScheme
        val base = if (palette.background.luminance() <
            0.5f
        ) {
            darkColorScheme()
        } else {
            lightColorScheme()
        }
        MaterialTheme(
            colorScheme = base.copy(
                background = palette.background,
                onBackground = palette.onBackground,
                surface = palette.surface,
                onSurface = palette.onSurface,
                surfaceVariant = palette.surfaceVariant,
                onSurfaceVariant = palette.onSurfaceVariant,
                primary = palette.primary,
                onPrimary = palette.onPrimary,
                error = palette.error,
                border = palette.primary
            )
        ) {
            Surface(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(
                    LocalContentColor provides palette.onSurface,
                    content = content
                )
            }
        }
    }
}
