/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.onboarding

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Text
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.aurora.store.R
import com.aurora.store.data.helper.UpdateHelper
import com.aurora.store.tv.theme.Theme
import com.aurora.store.tv.viewmodel.OnboardingViewModel
import com.aurora.store.util.FlavouredUtil
import com.aurora.store.util.Preferences
import com.aurora.store.viewmodel.commons.PermissionRationaleViewModel
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class OnboardingScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @Inject
    @ApplicationContext
    lateinit var context: Context

    @Inject
    lateinit var updateHelper: UpdateHelper

    private var savedPreferences: Map<String, *> = emptyMap<String, Any>()
    private var completionCount = 0
    private var introCompletedAtCallback = false
    private var finished by mutableStateOf(false)

    @Before
    fun setUp() {
        hiltRule.inject()
        savedPreferences = Preferences.getPrefs(context).all.toMap()
        Preferences.putBooleanNow(context, Preferences.PREFERENCE_INTRO, false)

        // HiltTestApplication does not supply AuroraApp's WorkManager configuration, and the
        // manifest disables its default initializer. Exercise real scheduling on Finish while
        // substituting no-op workers so this UI test cannot download apps or clear their cache.
        try {
            WorkManager.getInstance(context)
        } catch (_: IllegalStateException) {
            WorkManager.initialize(
                context,
                Configuration.Builder().setWorkerFactory(object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters
                    ): Worker = object : Worker(appContext, workerParameters) {
                        override fun doWork(): Result = Result.success()
                    }
                }).build()
            )
        }

        val onboardingViewModel = OnboardingViewModel(updateHelper, context)
        val permissionViewModel = PermissionRationaleViewModel(context)
        composeRule.setContent {
            Theme {
                if (finished) {
                    Text(context.getString(R.string.session_login))
                } else {
                    OnboardingScreen(
                        onFinished = {
                            introCompletedAtCallback = Preferences.getBoolean(
                                context,
                                Preferences.PREFERENCE_INTRO
                            )
                            completionCount++
                            finished = true
                        },
                        viewModel = onboardingViewModel,
                        permissionViewModel = permissionViewModel
                    )
                }
            }
        }
    }

    @After
    fun tearDown() {
        // Keep both recurring jobs and preference changes out of subsequent instrumentation tests.
        WorkManager.getInstance(context).cancelAllWork().result.get(10, TimeUnit.SECONDS)
        val editor = Preferences.getPrefs(context).edit().clear()
        savedPreferences.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        check(editor.commit())
    }

    @Test
    fun initialNextHasRemoteFocusAndCenterOpensPermissionsWithoutCompleting() {
        action(R.string.action_next).assertIsDisplayed().assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithText(context.getString(R.string.onboarding_title_permissions))
            .assertIsDisplayed()
        action(R.string.action_finish).assertIsDisplayed().assertIsFocused()
        assertNotCompleted()
    }

    @Test
    fun remoteBackFromPermissionsReturnsToWelcomeAndRestoresNextFocus() {
        action(R.string.action_next).performKeyInput { pressKey(Key.DirectionCenter) }
        action(R.string.action_finish).assertIsFocused()

        pressBack()

        action(R.string.action_next).assertIsDisplayed().assertIsFocused()
        action(R.string.action_finish).assertDoesNotExist()
        assertNotCompleted()
    }

    @Test
    fun remoteFinishPersistsOnboardingAndDefaultsBeforeCallingCompletion() {
        action(R.string.action_next).performKeyInput { pressKey(Key.DirectionCenter) }
        action(R.string.action_finish).assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithText(context.getString(R.string.session_login)).assertIsDisplayed()
        composeRule.runOnIdle {
            assertThat(completionCount).isEqualTo(1)
            assertThat(introCompletedAtCallback).isTrue()
            assertThat(Preferences.getBoolean(context, Preferences.PREFERENCE_INTRO)).isTrue()
            assertThat(Preferences.getStringSet(context, Preferences.PREFERENCE_DISPENSER_URLS))
                .containsExactlyElementsIn(FlavouredUtil.defaultDispensers)
            assertThat(Preferences.getBoolean(context, Preferences.PREFERENCE_AUTO_DELETE)).isTrue()
            assertThat(
                Preferences.getInteger(context, Preferences.PREFERENCE_UPDATES_CHECK_INTERVAL)
            )
                .isEqualTo(3)
        }
    }

    private fun action(stringId: Int) = composeRule.onNodeWithText(context.getString(stringId))

    private fun assertNotCompleted() {
        composeRule.runOnIdle {
            assertThat(completionCount).isEqualTo(0)
            assertThat(Preferences.getBoolean(context, Preferences.PREFERENCE_INTRO)).isFalse()
        }
    }
}
