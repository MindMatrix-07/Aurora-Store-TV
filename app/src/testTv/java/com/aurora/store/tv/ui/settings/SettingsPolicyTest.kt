/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.settings

import com.aurora.store.data.model.UpdateMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPolicyTest {
    @Test
    fun everyEnabledModeIncludingCheckOnlyStartsPeriodicWorkAfterOff() {
        val disabled = UpdateSettings(mode = UpdateMode.DISABLED)
        UpdateMode.entries.filterNot { it == UpdateMode.DISABLED }.forEach { mode ->
            assertEquals(
                listOf(ScheduleAction.SCHEDULE, ScheduleAction.UPDATE),
                scheduleActions(disabled, disabled.copy(mode = mode))
            )
        }
    }

    @Test
    fun offCancelsWorkAndEditingRestrictionsWhileOffCannotStartIt() {
        val enabled = UpdateSettings()
        val disabled = enabled.copy(mode = UpdateMode.DISABLED)
        assertEquals(listOf(ScheduleAction.CANCEL), scheduleActions(enabled, disabled))
        assertEquals(
            listOf(ScheduleAction.CANCEL),
            scheduleActions(disabled, disabled.copy(intervalHours = 168, requiresIdle = false))
        )
    }

    @Test
    fun firstReadReconcilesMissingOrStaleWorkAndRepeatedReadsDoNothing() {
        assertEquals(
            listOf(ScheduleAction.CANCEL),
            scheduleActions(null, UpdateSettings(mode = UpdateMode.DISABLED))
        )
        val enabled = UpdateSettings(mode = UpdateMode.CHECK_ONLY)
        assertEquals(
            listOf(ScheduleAction.SCHEDULE, ScheduleAction.UPDATE),
            scheduleActions(null, enabled)
        )
        assertTrue(scheduleActions(enabled, enabled).isEmpty())
    }

    @Test
    fun activeIntervalAndEachConstraintChangeRefreshExistingWork() {
        val before = UpdateSettings(mode = UpdateMode.CHECK_ONLY)
        listOf(
            before.copy(intervalHours = 360),
            before.copy(unmeteredOnly = false),
            before.copy(requiresIdle = false),
            before.copy(batteryNotLow = false)
        ).forEach { after ->
            assertEquals(
                listOf(ScheduleAction.SCHEDULE, ScheduleAction.UPDATE),
                scheduleActions(before, after)
            )
        }
    }

    @Test
    fun switchingActiveModesDoesNotResetThePeriodicClock() {
        val before = UpdateSettings(mode = UpdateMode.CHECK_ONLY)
        assertTrue(
            scheduleActions(before, before.copy(mode = UpdateMode.CHECK_AND_NOTIFY)).isEmpty()
        )
        assertTrue(
            scheduleActions(before, before.copy(mode = UpdateMode.CHECK_AND_INSTALL)).isEmpty()
        )
    }

    @Test
    fun corruptedPreferencesCannotIndexPastModeEnumOrCreateInvalidWork() {
        listOf(-1, 4, Int.MAX_VALUE, Int.MIN_VALUE).forEach {
            assertEquals(UpdateMode.DISABLED, validatedMode(it))
        }
        listOf(0, -1, Int.MIN_VALUE).forEach { assertEquals(3, validatedInterval(it)) }
        UpdateMode.entries.forEach { assertEquals(it, validatedMode(it.ordinal)) }
    }

    @Test
    fun legacySliderHoursArePreservedUntilUserChoosesAPreset() {
        listOf(1, 2, 5, 23, 24).forEach { assertEquals(it, validatedInterval(it)) }
        assertEquals(listOf(3, 6, 12, 24, 72, 168, 360), updateIntervalHours)
    }

    @Test
    fun permissionPrerequisitesMatchWhatTheWorkerNeeds() {
        assertFalse(
            canSelectMode(
                UpdateMode.CHECK_AND_NOTIFY,
                notificationsEnabled = false,
                batteryExempt = true
            )
        )
        assertTrue(
            canSelectMode(
                UpdateMode.CHECK_AND_NOTIFY,
                notificationsEnabled = true,
                batteryExempt = false
            )
        )
        assertFalse(
            canSelectMode(
                UpdateMode.CHECK_AND_INSTALL,
                notificationsEnabled = true,
                batteryExempt = false
            )
        )
        assertTrue(
            canSelectMode(
                UpdateMode.CHECK_AND_INSTALL,
                notificationsEnabled = false,
                batteryExempt = true
            )
        )
        listOf(UpdateMode.CHECK_ONLY, UpdateMode.DISABLED).forEach {
            assertTrue(canSelectMode(it, notificationsEnabled = false, batteryExempt = false))
        }
    }
}
