/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.aurora.extensions.areNotificationsEnabled
import com.aurora.extensions.isIgnoringBatteryOptimizations
import com.aurora.store.data.helper.UpdateHelper
import com.aurora.store.data.model.UpdateMode
import com.aurora.store.data.work.CacheWorker
import com.aurora.store.util.FlavouredUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.save
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val updateHelper: UpdateHelper,
    @ApplicationContext private val context: Context
) : ViewModel() {

    /**
     * Completes TV first-run setup, mirroring the phone onboarding's defaults: seed the shared
     * first-run preferences (dispenser URLs, filters, installer, …), schedule background
     * auto-updates and periodic cache cleanup, and mark the intro as completed. Unlike phone
     * onboarding there is no ProcessPhoenix restart — the prefs are read after this in the normal
     * flow.
     */
    fun finishOnboarding() {
        if (Preferences.getBoolean(context, Preferences.PREFERENCE_INTRO)) return
        saveDefaultPreferences()
        setupDefaultAutoUpdates()
        CacheWorker.scheduleAutomatedCacheCleanup(context)
        Preferences.putBooleanNow(context, Preferences.PREFERENCE_INTRO, true)
    }

    // Master keeps these defaults private to the phone ViewModel. Keep the TV copy in this
    // source set so completing onboarding does not restart into the phone activity.
    private fun saveDefaultPreferences() = with(context) {
        save(Preferences.PREFERENCE_FILTER_AURORA_ONLY, false)
        save(Preferences.PREFERENCE_FILTER_FDROID, true)
        save(Preferences.PREFERENCE_DISPENSER_URLS, FlavouredUtil.defaultDispensers)
        save(Preferences.PREFERENCE_VENDING_VERSION, 0)
        save(Preferences.PREFERENCE_THEME_STYLE, 0)
        save(Preferences.PREFERENCE_DEFAULT_SELECTED_TAB, 0)
        save(Preferences.PREFERENCE_FOR_YOU, true)
        save(Preferences.PREFERENCE_AUTO_DELETE, true)
        save(Preferences.PREFERENCE_INSTALLER_ID, 0)
        save(Preferences.PREFERENCE_UPDATES_EXTENDED, false)
    }

    private fun setupDefaultAutoUpdates() {
        val updateMode = when {
            context.isIgnoringBatteryOptimizations() -> UpdateMode.CHECK_AND_INSTALL
            context.areNotificationsEnabled() -> UpdateMode.CHECK_AND_NOTIFY
            else -> UpdateMode.DISABLED
        }
        context.save(Preferences.PREFERENCE_UPDATES_AUTO, updateMode.ordinal)
        context.save(Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL, 3)
        updateHelper.scheduleAutomatedCheck()
    }
}
