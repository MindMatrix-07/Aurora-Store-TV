/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.aurora.extensions.areNotificationsEnabled
import com.aurora.extensions.isIgnoringBatteryOptimizations
import com.aurora.store.data.helper.UpdateHelper
import com.aurora.store.data.model.UpdateMode
import com.aurora.store.tv.ui.settings.ScheduleAction
import com.aurora.store.tv.ui.settings.SettingsState
import com.aurora.store.tv.ui.settings.UpdateSettings
import com.aurora.store.tv.ui.settings.canSelectMode
import com.aurora.store.tv.ui.settings.scheduleActions
import com.aurora.store.tv.ui.settings.updateIntervalHours
import com.aurora.store.tv.ui.settings.validatedInterval
import com.aurora.store.tv.ui.settings.validatedMode
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val updateHelper: UpdateHelper
) : ViewModel() {
    private val preferences = Preferences.getPrefs(context)
    private var scheduledSettings: UpdateSettings? = null
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()

    // Hold a strong reference: SharedPreferences only keeps weak references to listeners.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key in observedKeys) refresh()
    }

    init {
        preferences.registerOnSharedPreferenceChangeListener(listener)
        refresh()
    }

    /** Also called on resume, since Android permissions can change outside this process. */
    fun refresh() {
        val storedMode = Preferences.getInteger(context, Preferences.PREFERENCE_UPDATES_AUTO, 2)
        val storedInterval = Preferences.getInteger(
            context,
            Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL,
            3
        )
        val mode = validatedMode(storedMode)
        val interval = validatedInterval(storedInterval)
        // Repair corrupt values before UpdateWorker indexes the enum or WorkManager reads hours.
        val repairs = preferences.edit()
        if (mode.ordinal !=
            storedMode
        ) {
            repairs.putInt(Preferences.PREFERENCE_UPDATES_AUTO, mode.ordinal)
        }
        if (interval !=
            storedInterval
        ) {
            repairs.putInt(Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL, interval)
        }
        repairs.apply()

        val updates = UpdateSettings(
            mode = mode,
            intervalHours = interval,
            unmeteredOnly = Preferences.getBoolean(
                context,
                Preferences.PREFERENCES_UPDATES_RESTRICTIONS_METERED,
                true
            ),
            requiresIdle = Preferences.getBoolean(
                context,
                Preferences.PREFERENCES_UPDATES_RESTRICTIONS_IDLE,
                true
            ),
            batteryNotLow = Preferences.getBoolean(
                context,
                Preferences.PREFERENCES_UPDATES_RESTRICTIONS_BATTERY,
                true
            )
        )
        val actions = scheduleActions(scheduledSettings, updates)
        scheduledSettings = updates
        mutableState.value = SettingsState(
            mode = updates.mode,
            intervalHours = updates.intervalHours,
            unmeteredOnly = updates.unmeteredOnly,
            requiresIdle = updates.requiresIdle,
            batteryNotLow = updates.batteryNotLow,
            autoDelete = Preferences.getBoolean(context, Preferences.PREFERENCE_AUTO_DELETE, true),
            canInstall = PackageUtil.canRequestPackageInstalls(context),
            notificationsEnabled = context.areNotificationsEnabled(),
            batteryExempt = context.isIgnoringBatteryOptimizations()
        )
        actions.forEach { action ->
            when (action) {
                ScheduleAction.CANCEL -> updateHelper.cancelAutomatedCheck()
                ScheduleAction.SCHEDULE -> updateHelper.scheduleAutomatedCheck()
                ScheduleAction.UPDATE -> updateHelper.updateAutomatedCheck()
            }
        }
    }

    /** Denied/cancelled permission requests must leave the previous choice intact. */
    fun setMode(mode: UpdateMode): Boolean {
        refresh()
        if (!canSelectMode(
                mode,
                state.value.notificationsEnabled,
                state.value.batteryExempt
            )
        ) {
            return false
        }
        Preferences.putInteger(context, Preferences.PREFERENCE_UPDATES_AUTO, mode.ordinal)
        refresh()
        return true
    }

    fun setInterval(hours: Int) {
        require(hours in updateIntervalHours) { "Choose a supported update interval" }
        Preferences.putInteger(context, Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL, hours)
        refresh()
    }

    fun setUnmeteredOnly(enabled: Boolean) = saveBoolean(
        Preferences.PREFERENCES_UPDATES_RESTRICTIONS_METERED,
        enabled
    )

    fun setRequiresIdle(enabled: Boolean) = saveBoolean(
        Preferences.PREFERENCES_UPDATES_RESTRICTIONS_IDLE,
        enabled
    )

    fun setBatteryNotLow(enabled: Boolean) = saveBoolean(
        Preferences.PREFERENCES_UPDATES_RESTRICTIONS_BATTERY,
        enabled
    )

    fun setAutoDelete(enabled: Boolean) = saveBoolean(Preferences.PREFERENCE_AUTO_DELETE, enabled)

    private fun saveBoolean(key: String, enabled: Boolean) {
        Preferences.putBoolean(context, key, enabled)
        refresh()
    }

    override fun onCleared() {
        preferences.unregisterOnSharedPreferenceChangeListener(listener)
        super.onCleared()
    }

    private companion object {
        val observedKeys = setOf(
            Preferences.PREFERENCE_UPDATES_AUTO,
            Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL,
            Preferences.PREFERENCES_UPDATES_RESTRICTIONS_METERED,
            Preferences.PREFERENCES_UPDATES_RESTRICTIONS_IDLE,
            Preferences.PREFERENCES_UPDATES_RESTRICTIONS_BATTERY,
            Preferences.PREFERENCE_AUTO_DELETE
        )
    }
}
