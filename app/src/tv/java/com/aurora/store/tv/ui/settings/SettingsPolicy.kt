/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.settings

import com.aurora.store.data.model.UpdateMode

internal val updateIntervalHours = listOf(3, 6, 12, 24, 72, 168, 360)

internal data class UpdateSettings(
    val mode: UpdateMode = UpdateMode.CHECK_AND_INSTALL,
    val intervalHours: Int = 3,
    val unmeteredOnly: Boolean = true,
    val requiresIdle: Boolean = true,
    val batteryNotLow: Boolean = true
)

internal enum class ScheduleAction { CANCEL, SCHEDULE, UPDATE }

/** The worker reads mode at execution time; only interval/constraints require updating its request. */
internal fun scheduleActions(before: UpdateSettings?, after: UpdateSettings): List<ScheduleAction> {
    if (before == after) return emptyList()
    if (after.mode == UpdateMode.DISABLED) return listOf(ScheduleAction.CANCEL)
    if (before != null &&
        before.mode != UpdateMode.DISABLED &&
        before.copy(mode = after.mode) == after
    ) {
        return emptyList()
    }
    // KEEP ensures the job exists; updateWork refreshes the existing job without resetting its clock.
    return listOf(ScheduleAction.SCHEDULE, ScheduleAction.UPDATE)
}

internal fun validatedMode(stored: Int): UpdateMode =
    UpdateMode.entries.getOrNull(stored) ?: UpdateMode.DISABLED

/** Preserve old slider values (e.g. 1 or 5 hours); never silently round a valid saved interval. */
internal fun validatedInterval(stored: Int): Int = if (stored > 0) stored else 3

internal fun canSelectMode(
    mode: UpdateMode,
    notificationsEnabled: Boolean,
    batteryExempt: Boolean
): Boolean = when (mode) {
    UpdateMode.CHECK_AND_NOTIFY -> notificationsEnabled
    UpdateMode.CHECK_AND_INSTALL -> batteryExempt
    UpdateMode.DISABLED, UpdateMode.CHECK_ONLY -> true
}

data class SettingsState(
    val mode: UpdateMode = UpdateMode.CHECK_AND_INSTALL,
    val intervalHours: Int = 3,
    val unmeteredOnly: Boolean = true,
    val requiresIdle: Boolean = true,
    val batteryNotLow: Boolean = true,
    val autoDelete: Boolean = true,
    val canInstall: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val batteryExempt: Boolean = false
)
