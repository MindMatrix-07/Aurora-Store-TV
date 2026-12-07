/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.Constants
import com.aurora.gplayapi.session.TokenType
import com.aurora.store.data.AccountRepository
import com.aurora.store.data.model.AccountType
import com.aurora.store.data.providers.AuthProvider
import com.aurora.store.data.providers.GoogleAccountTokenProvider
import com.aurora.store.data.room.account.Account
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Presentation data deliberately excludes stored tokens and serialized sessions. */
data class TvAccount(
    val id: String,
    val email: String,
    val name: String?,
    val anonymous: Boolean,
    val active: Boolean
)

enum class AccountAction { SET_DEFAULT, REMOVE, SIGN_OUT_ALL }
data class AccountConfirmation(val action: AccountAction, val account: TvAccount? = null)
enum class AccountsError { LOAD, ACTION, REFRESH, DEVICE, RESTART }

data class AccountsState(
    val accounts: List<TvAccount> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val deviceSupported: Boolean = false,
    val deviceEmails: List<String> = emptyList(),
    val confirmation: AccountConfirmation? = null,
    val error: AccountsError? = null,
    val refreshFailures: Int = 0,
    val refreshed: Boolean = false,
    val restartRequired: Boolean = false
) {
    val canAct: Boolean get() = !loading && !busy && !restartRequired
    val availableDeviceEmails: List<String>
        get() = deviceEmails.filter { email ->
            accounts.none { !it.anonymous && it.email.equals(email, ignoreCase = true) }
        }
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val authProvider: AuthProvider,
    private val tokenProvider: GoogleAccountTokenProvider,
    private val savedState: SavedStateHandle,
    @ApplicationContext private val context: Context
) : ViewModel() {
    private val _state = MutableStateFlow(
        AccountsState(restartRequired = savedState[RESTART_REQUIRED] ?: false)
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.accounts.flowOn(Dispatchers.IO).catch {
                _state.update { it.copy(loading = false, error = AccountsError.LOAD) }
            }.collect { accounts ->
                _state.update {
                    it.copy(accounts = accounts.map(Account::toTvAccount), loading = false)
                }
            }
        }
        discoverDeviceAccounts()
        if (_state.value.restartRequired) prepareRestart()
    }

    fun discoverDeviceAccounts() {
        if (_state.value.busy || _state.value.restartRequired) return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { discover() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(error = AccountsError.DEVICE) }
            }
        }
    }

    private fun request(action: AccountAction, id: String? = null) {
        val current = _state.value
        if (!current.canAct || current.confirmation != null) return
        val account = id?.let { target -> current.accounts.find { it.id == target } ?: return }
        if (action == AccountAction.SET_DEFAULT && account?.active != false) return
        if (action == AccountAction.SIGN_OUT_ALL && current.accounts.isEmpty()) return
        _state.update { it.copy(confirmation = AccountConfirmation(action, account)) }
    }

    fun requestDefault(id: String) = request(AccountAction.SET_DEFAULT, id)
    fun requestRemoval(id: String) = request(AccountAction.REMOVE, id)
    fun requestSignOutAll() = request(AccountAction.SIGN_OUT_ALL)
    fun cancelConfirmation() {
        _state.update { it.copy(confirmation = null) }
    }
    fun dismissError() {
        _state.update { it.copy(error = null, refreshed = false) }
    }
    fun restartFailed() {
        _state.update { it.copy(error = AccountsError.RESTART) }
    }

    /** Reconcile again before retrying a restart, including restored pending restarts. */
    fun prepareRestart() {
        if (!_state.value.restartRequired || _state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch(Dispatchers.IO) {
            withContext(NonCancellable) {
                try {
                    syncPreferences()
                } catch (_: Exception) {
                    _state.update { it.copy(error = AccountsError.ACTION) }
                } finally {
                    _state.update { it.copy(busy = false) }
                }
            }
        }
    }

    fun confirm(activity: Activity?) {
        val pending = _state.value.confirmation ?: return
        perform(mutation = true) {
            when (pending.action) {
                AccountAction.SET_DEFAULT -> {
                    val account = repository.getById(requireNotNull(pending.account).id)
                        ?: error("Account no longer exists")
                    if (!account.isDefault) {
                        // Refresh with the foreground Activity so microG can request consent.
                        authProvider.refresh(account.id, activity).getOrThrow()
                        withContext(NonCancellable) {
                            repository.setDefault(account.id)
                        }
                    }
                }
                AccountAction.REMOVE -> withContext(NonCancellable) {
                    repository.removeAccount(requireNotNull(pending.account).id)
                }
                AccountAction.SIGN_OUT_ALL -> withContext(NonCancellable) {
                    authProvider.logout()
                    requireRestart()
                }
            }
        }
    }

    fun addAnonymous() = perform(mutation = true) {
        if (repository.getAll().any { it.isAnonymous }) return@perform
        val session = authProvider.buildAnonymousAuthData().getOrThrow()
        withContext(NonCancellable) {
            // Recheck after network work: persistAccount upserts and could demote a duplicate.
            if (repository.getAll().none { it.isAnonymous }) {
                authProvider.persistAccount(
                    session,
                    AccountType.ANONYMOUS,
                    false,
                    makeDefault = false
                )
            }
        }
    }

    fun addDeviceAccount(email: String, activity: Activity?) = perform(mutation = true) {
        check(
            PackageUtil.hasSupportedMicroGVariant(context) &&
                Preferences.getBoolean(context, Preferences.PREFERENCE_MICROG_AUTH, true)
        )
        check(tokenProvider.systemGoogleAccountEmails().any { it.equals(email, true) })
        if (hasGoogleAccount(email)) return@perform
        val token = tokenProvider.fetchAuthToken(email = email, activity = activity)
        val session = authProvider.buildGoogleAuthData(email, token, TokenType.AUTH).getOrThrow()
        withContext(NonCancellable) {
            if (!hasGoogleAccount(email) && !hasGoogleAccount(session.email)) {
                authProvider.persistAccount(session, AccountType.GOOGLE, true, makeDefault = false)
            }
        }
    }

    fun refreshSessions(activity: Activity?) = perform(mutation = true) {
        var failures = 0
        repository.getAll().forEach { account ->
            val result = authProvider.refresh(account.id, activity)
            // Some existing providers wrap cancellation in Result.
            (result.exceptionOrNull() as? CancellationException)?.let { throw it }
            if (result.isFailure) failures++
        }
        _state.update {
            it.copy(
                refreshed = true,
                refreshFailures = failures,
                error = if (failures > 0) AccountsError.REFRESH else null
            )
        }
    }

    /** Allows retry after a failed initial DB read without building a second Flow collector. */
    fun reload() = perform(mutation = false) { }

    private suspend fun hasGoogleAccount(email: String): Boolean = repository.getAll().any {
        !it.isAnonymous && it.email.equals(email, ignoreCase = true)
    }

    private suspend fun discover() {
        val supported = PackageUtil.hasSupportedMicroGVariant(context) &&
            Preferences.getBoolean(context, Preferences.PREFERENCE_MICROG_AUTH, true)
        val emails = if (supported) tokenProvider.systemGoogleAccountEmails() else emptyList()
        _state.update {
            it.copy(
                deviceSupported = supported,
                deviceEmails = emails.distinctBy(String::lowercase)
            )
        }
    }

    private suspend fun syncPreferences() {
        authProvider.syncDefaultToPrefs()
        val active = repository.getDefault()
        val editor = Preferences.getPrefs(context).edit()
        if (active != null) {
            // The shared legacy mirror does not remove the previous token type or a missing
            // session. Leaving an AAS token behind would make an AUTH account reuse it.
            editor.remove(
                if (active.tokenType == TokenType.AAS) {
                    Constants.ACCOUNT_AUTH_PLAIN
                } else {
                    Constants.ACCOUNT_AAS_PLAIN
                }
            )
            if (active.authDataJson == null) editor.remove(Preferences.PREFERENCE_AUTH_DATA)
        }
        // Wait for the shared provider's apply() writes before ProcessPhoenix kills us.
        check(editor.commit())
    }

    private suspend fun requireRestart() = withContext(Dispatchers.Main.immediate) {
        savedState[RESTART_REQUIRED] = true
        _state.update { it.copy(restartRequired = true) }
    }

    /**
     * Reserve busy synchronously, so repeated remote clicks cannot queue mutations. Completion
     * is state, including non-default removal; it never depends on a one-shot navigation event.
     * Final reconciliation also handles a DB mutation followed by a prefs/discovery failure.
     */
    private fun perform(mutation: Boolean, action: suspend () -> Unit) {
        val current = _state.value
        if (current.busy || current.restartRequired || (current.loading && mutation)) return
        _state.update {
            it.copy(busy = true, confirmation = null, error = null, refreshed = false)
        }
        viewModelScope.launch(Dispatchers.IO) {
            var before: String? = null
            var snapshotRead = false
            try {
                before = repository.getDefault()?.id
                snapshotRead = true
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Never expose provider messages: they can contain tokens or session payloads.
                _state.update { it.copy(error = AccountsError.ACTION) }
            } finally {
                withContext(NonCancellable) {
                    try {
                        val after = repository.getDefault()?.id
                        if (snapshotRead && before != after) requireRestart()
                        if (mutation) syncPreferences()
                        val accounts = repository.getAll().map(Account::toTvAccount)
                        _state.update { it.copy(accounts = accounts, loading = false) }
                        discover()
                    } catch (_: Exception) {
                        _state.update { it.copy(error = AccountsError.ACTION, loading = false) }
                    } finally {
                        _state.update { it.copy(busy = false) }
                    }
                }
            }
        }
    }

    private companion object {
        const val RESTART_REQUIRED = "tv.accounts.restartRequired"
    }
}

private fun Account.toTvAccount() = TvAccount(id, email, displayName, isAnonymous, isDefault)
