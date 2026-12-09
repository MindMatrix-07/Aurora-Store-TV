/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.aurora.gplayapi.model.ContentType
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.tvFocusOutline
import com.aurora.store.data.model.ViewState
import com.aurora.store.tv.ui.commons.ActionIcon
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.tv.ui.commons.StoreLogo
import com.aurora.store.util.Preferences
import com.aurora.store.viewmodel.homestream.StreamViewModel

internal enum class HomeSection(@StringRes val title: Int) {
    SEARCH(R.string.action_search),
    APPS(R.string.title_apps),
    GAMES(R.string.title_games),
    UPDATES(R.string.title_updates)
}

@Composable
fun HomeScreen(
    onAppClick: (String) -> Unit,
    onSettings: () -> Unit = {},
    onAccounts: () -> Unit = {}
) {
    val tvOnly = com.aurora.store.tv.ui.commons.rememberTvOnly()
    val compatibleOnly = com.aurora.store.tv.ui.commons.rememberDeviceCompatibleOnly()
    androidx.compose.runtime.key(tvOnly, compatibleOnly) {
        HomeContent(onAppClick, onSettings, onAccounts, tvOnly, compatibleOnly)
    }
}

@Composable
private fun HomeContent(
    onAppClick: (String) -> Unit,
    onSettings: () -> Unit,
    onAccounts: () -> Unit,
    tvOnly: Boolean,
    compatibleOnly: Boolean
) {
    val profile: com.aurora.store.tv.viewmodel.ProfileViewModel = hiltViewModel()
    val account by profile.account.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val defaultSection = remember {
        when (Preferences.getInteger(context, Preferences.PREFERENCE_DEFAULT_SELECTED_TAB)) {
            1 -> HomeSection.GAMES
            2 -> HomeSection.UPDATES
            else -> HomeSection.APPS
        }
    }
    var section by rememberSaveable { mutableStateOf(defaultSection) }
    val forYouEnabled = Preferences.getBoolean(context, Preferences.PREFERENCE_FOR_YOU, true)
    val sectionState = rememberSaveableStateHolder()
    var lastAppFocus by rememberSaveable { mutableStateOf<String?>(null) }
    val appsViewModel: StreamViewModel = hiltViewModel(key = "tv_stream_apps_$tvOnly")
    val gamesViewModel: StreamViewModel = hiltViewModel(key = "tv_stream_games_$tvOnly")
    val appsState by appsViewModel.liveData.observeAsState()
    val gamesState by gamesViewModel.liveData.observeAsState()
    val tabFocus = remember { HomeSection.entries.associateWith { FocusRequester() } }
    val settingsFocus = remember { FocusRequester() }
    var contentFocused by remember { mutableStateOf(false) }
    var lastHeaderFocus by rememberSaveable { mutableStateOf(defaultSection.name) }
    var restoreContent by rememberSaveable { mutableStateOf(false) }

    // Check the ViewModel instead of saving a loaded flag which outlives data after process death.
    LaunchedEffect(section, forYouEnabled, tvOnly) {
        if (!forYouEnabled && !tvOnly) return@LaunchedEffect
        when (section) {
            HomeSection.APPS -> if (appsState ==
                null
            ) {
                appsViewModel.getStreamBundle(ContentType.APPLICATION)
            }
            HomeSection.GAMES -> if (gamesState ==
                null
            ) {
                gamesViewModel.getStreamBundle(ContentType.GAME)
            }
            else -> Unit
        }
    }
    LaunchedEffect(Unit) {
        if (!restoreContent ||
            lastAppFocus == null ||
            section == HomeSection.SEARCH ||
            section == HomeSection.UPDATES
        ) {
            if (lastHeaderFocus == "settings") {
                settingsFocus.requestFocus()
            } else {
                val lastTab =
                    HomeSection.entries.firstOrNull { it.name == lastHeaderFocus } ?: section
                tabFocus.getValue(lastTab).requestFocus()
            }
        }
    }
    BackHandler(enabled = contentFocused) { tabFocus.getValue(section).requestFocus() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        HomeTopNavigation(
            section = section,
            account = account,
            onAccounts = onAccounts,
            tabFocus = tabFocus,
            settingsFocus = settingsFocus,
            onHeaderFocus = {
                lastHeaderFocus = it
                restoreContent = false
            },
            onSection = { section = it },
            onSettings = onSettings
        )
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .onFocusChanged {
                    contentFocused = it.hasFocus
                    if (it.hasFocus) restoreContent = true
                }.focusGroup()
        ) {
            sectionState.SaveableStateProvider("${section.name}_${tvOnly}_$compatibleOnly") {
                when (section) {
                    HomeSection.SEARCH -> SearchSection(
                        onAppClick = onAppClick,
                        viewModel = hiltViewModel(key = "tv_search_${tvOnly}_$compatibleOnly")
                    )
                    HomeSection.UPDATES -> UpdatesSection(onAppClick = onAppClick)
                    HomeSection.APPS, HomeSection.GAMES -> {
                        val category = if (section ==
                            HomeSection.APPS
                        ) {
                            ContentType.APPLICATION
                        } else {
                            ContentType.GAME
                        }
                        val viewModel = if (section ==
                            HomeSection.APPS
                        ) {
                            appsViewModel
                        } else {
                            gamesViewModel
                        }
                        val state = if (section == HomeSection.APPS) appsState else gamesState

                        @Suppress("UNCHECKED_CAST")
                        val stash = (state as? ViewState.Success<*>)?.data as? HomeStash
                        if (!forYouEnabled && !tvOnly) {
                            TopChartsSection(category, onAppClick)
                        } else {
                            when (state) {
                                is ViewState.Success<*> -> StreamRows(
                                    streamBundle = stash?.get(category),
                                    onAppClick = { onAppClick(it.packageName) },
                                    onLoadMore = { viewModel.observe(category) },
                                    onLoadCluster = { viewModel.observeCluster(category, it) },
                                    restoreFocusKey = if (restoreContent) lastAppFocus else null,
                                    onFocusKeyChanged = { lastAppFocus = it }
                                )
                                is ViewState.Error -> TvStatus(
                                    message = stringResource(R.string.tv_load_error),
                                    action = stringResource(R.string.action_retry),
                                    onAction = { viewModel.getStreamBundle(category) }
                                )
                                ViewState.Empty -> TvStatus(
                                    stringResource(R.string.no_apps_available)
                                )
                                else -> CircularProgressIndicator(
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeTopNavigation(
    section: HomeSection,
    tabFocus: Map<HomeSection, FocusRequester>,
    settingsFocus: FocusRequester,
    onHeaderFocus: (String) -> Unit,
    onSection: (HomeSection) -> Unit,
    onSettings: () -> Unit,
    account: com.aurora.store.data.room.account.Account? = null,
    onAccounts: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 20.dp)
            .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            StoreLogo()
        }
        HomeSection.entries.forEach { item ->
            Button(
                onClick = { onSection(item) },
                modifier = Modifier.focusRequester(tabFocus.getValue(item))
                    .onFocusChanged { if (it.isFocused) onHeaderFocus(item.name) }
                    .semantics { selected = item == section },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (item == section) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.background
                    },
                    contentColor = if (item == section) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            ) { Text(stringResource(item.title)) }
        }
        ActionIcon(
            R.drawable.ic_menu_settings,
            stringResource(R.string.title_settings),
            onSettings,
            Modifier.focusRequester(settingsFocus)
                .onFocusChanged { if (it.isFocused) onHeaderFocus("settings") }
        )
        androidx.compose.material3.IconButton(
            onClick = onAccounts,
            modifier = Modifier.tvFocusOutline()
        ) {
            val photo = account?.profilePicUrl
            val label = account?.takeUnless { it.isAnonymous }?.let { it.displayName ?: it.email }
                ?: stringResource(R.string.tv_settings_accounts)
            if (!photo.isNullOrBlank()) {
                AsyncImage(
                    photo,
                    contentDescription = label,
                    modifier = Modifier.size(36.dp).clip(CircleShape)
                )
            } else if (account != null && account?.isAnonymous == false) {
                Text(label.take(1).uppercase())
            } else {
                androidx.compose.material3.Icon(
                    androidx.compose.ui.res.painterResource(R.drawable.ic_account),
                    label
                )
            }
        }
    }
}

@Composable
internal fun TvStatus(message: String, action: String? = null, onAction: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(text = message, style = MaterialTheme.typography.titleMedium)
            if (action != null) Button(onClick = onAction) { Text(action) }
        }
    }
}
