/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.viewmodel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.AccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
@HiltViewModel
class ProfileViewModel @Inject constructor(repository: AccountRepository) : ViewModel() {
    val account = repository.defaultAccount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )
}
