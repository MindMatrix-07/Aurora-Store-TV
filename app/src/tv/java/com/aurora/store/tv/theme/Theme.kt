/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor as Material3LocalContentColor
import androidx.compose.material3.MaterialTheme as Material3Theme
import androidx.compose.material3.darkColorScheme as material3DarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.darkColorScheme

private val Background = Color(0xFF101318)
private val SurfaceColor = Color(0xFF1B2028)
private val SurfaceVariant = Color(0xFF252D38)
private val Primary = Color(0xFFA8C7FA)
private val OnPrimary = Color(0xFF102544)
private val OnSurface = Color(0xFFE3E7EF)

private val tvColorScheme = darkColorScheme(
    background = Background,
    onBackground = OnSurface,
    surface = SurfaceColor,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurface,
    primary = Primary,
    onPrimary = OnPrimary
)

private val material3ColorScheme = material3DarkColorScheme(
    background = Background,
    onBackground = OnSurface,
    surface = SurfaceColor,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurface,
    surfaceDim = Background,
    surfaceBright = SurfaceVariant,
    surfaceContainerLowest = Background,
    surfaceContainerLow = SurfaceColor,
    surfaceContainer = SurfaceColor,
    surfaceContainerHigh = SurfaceVariant,
    surfaceContainerHighest = SurfaceVariant,
    primary = Primary,
    onPrimary = OnPrimary
)

/**
 * App theme for the TV flavor.
 *
 * TV screens mix two design systems: our own chrome uses Compose-for-TV (`androidx.tv.material3`),
 * while the reused app-details sections come from the phone UI and use Material3
 * (`androidx.compose.material3`). The two libraries have *separate* `MaterialTheme` and
 * `LocalContentColor` composition locals, so both must be themed or one set of components renders
 * with wrong/black colors. We therefore:
 *  - provide the TV color scheme + a TV [Surface] (themed background and TV content color), and
 *  - provide the Material3 color scheme + explicitly set the Material3 content color to onSurface
 *    (the TV [Surface] only sets the TV content color; the Material3 one would otherwise default to
 *    black and be invisible in dark mode).
 *
 * Always use the dark Play Store TV palette, independent of system appearance.
 */
@Composable
fun Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = tvColorScheme) {
        Material3Theme(colorScheme = material3ColorScheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                colors = SurfaceDefaults.colors(
                    containerColor = Background,
                    contentColor = OnSurface
                )
            ) {
                CompositionLocalProvider(
                    Material3LocalContentColor provides material3ColorScheme.onSurface
                ) {
                    content()
                }
            }
        }
    }
}
