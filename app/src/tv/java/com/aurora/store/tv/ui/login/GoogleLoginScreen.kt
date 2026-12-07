/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.login

import android.content.Context
import android.net.http.SslError
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.aurora.gplayapi.session.TokenType
import com.aurora.store.AuroraApp
import com.aurora.store.R
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.model.AuthState
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.util.AC2DMUtil
import com.aurora.store.viewmodel.auth.AuthViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONTokener

private const val GOOGLE_SETUP = "https://accounts.google.com/EmbeddedSetup"
private const val PROFILE_EMAIL = """
    (function() {
        var el = document.querySelector('[data-profile-identifier][data-email]');
        return el ? el.getAttribute('data-email') : null;
    })();
"""

private enum class LoginStep { Browsing, Exchanging, Saving, Complete }

/** Route-owned memory only: no passwords, cookies or tokens in Compose/saved instance state. */
private class GoogleLoginSession(
    private val auth: AuthViewModel,
    private val addAccount: Boolean
) : ViewModel() {
    var step by mutableStateOf(LoginStep.Browsing)
        private set
    var error by mutableStateOf<Int?>(null)
    var loading by mutableStateOf(true)
    var delivered = false
    var history: Bundle? = null
    var cookiesInitialized = false
    var extracting = false
    var generation = 0
    private var pendingEmail: String? = null
    private var listeners: Job? = null
    val busy get() = step != LoginStep.Browsing
    val inFlight get() = step == LoginStep.Exchanging || step == LoginStep.Saving

    fun attach() {
        if (listeners?.isActive == true) return
        listeners = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            launch(start = CoroutineStart.UNDISPATCHED) {
                AuroraApp.events.authEvent.collect { event ->
                    // The shared bus has no request IDs. Only accept a pending route exchange;
                    // successful events must also belong to the email extracted by this route.
                    if (event !is AuthEvent.GoogleLogin || step != LoginStep.Exchanging) {
                        return@collect
                    }
                    if (event.success && !event.email.equals(pendingEmail, ignoreCase = true)) {
                        return@collect
                    }
                    if (!event.success || !validEmail(event.email) || event.token.isBlank()) {
                        // AC2DM can clear legacy prefs even on failure. Restore the active
                        // account before unlocking Back in add-account mode.
                        if (addAccount) runCatching { auth.authProvider.syncDefaultToPrefs() }
                        fail(R.string.tv_google_auth_error)
                    } else {
                        step = LoginStep.Saving // Gate duplicate events before starting work.
                        if (addAccount) {
                            auth.addGoogleAuthData(event.email, event.token)
                        } else {
                            auth.buildGoogleAuthData(event.email, event.token, TokenType.AAS)
                        }
                    }
                }
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                auth.accountAdded.collect { failure ->
                    if (addAccount && step == LoginStep.Saving) {
                        if (failure == null) {
                            step = LoginStep.Complete
                        } else {
                            fail(R.string.tv_google_auth_error)
                        }
                    }
                }
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                auth.authState.collect { state ->
                    // Existing Valid/SignedIn states must never finish an add-account route.
                    if (!addAccount && step == LoginStep.Saving) {
                        when (state) {
                            AuthState.Valid, AuthState.SignedIn -> step = LoginStep.Complete
                            is AuthState.Failed -> fail(R.string.tv_google_auth_error)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    fun submit(context: Context, email: String, token: String) {
        if (busy || error != null || !validEmail(email) || token.isBlank()) return
        pendingEmail = email
        step = LoginStep.Exchanging
        auth.buildAuthData(context.applicationContext, email, token)
    }

    fun fail(message: Int) {
        error = message
        loading = false
        extracting = false
        pendingEmail = null
        step = LoginStep.Browsing
        generation++
    }

    fun pageFailure(message: Int) {
        // Page/provider errors must not unlock navigation while shared auth is writing prefs.
        if (inFlight) {
            error = message
            loading = false
        } else {
            fail(message)
        }
    }

    fun detach() {
        listeners?.cancel()
        listeners = null
        history = null
        pendingEmail = null
        generation++
    }
}

@Composable
fun GoogleLoginScreen(
    addAccount: Boolean = false,
    onComplete: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val activity = LocalActivity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val session = composeViewModel<GoogleLoginSession>(
        key = "tv-google-login-$addAccount",
        factory = remember(viewModel, addAccount) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GoogleLoginSession(viewModel, addAccount) as T
            }
        }
    )
    val complete by rememberUpdatedState(onComplete)
    val back by rememberUpdatedState(onBack)
    var instance by remember { mutableStateOf(0) }
    var browser by remember(instance) { mutableStateOf<WebView?>(null) }
    val backFocus = remember { FocusRequester() }

    fun goBack() {
        if (session.inFlight) return
        val web = browser
        if (!session.busy && session.error == null && web?.canGoBack() == true) {
            web.goBack()
        } else {
            back()
        }
    }

    BackHandler { goBack() }
    LaunchedEffect(session.step) {
        if (session.step == LoginStep.Complete && !session.delivered) {
            session.delivered = true
            complete()
        }
    }
    LaunchedEffect(session.error, session.busy) {
        if (session.error != null && !session.inFlight) backFocus.requestFocus()
    }
    LaunchedEffect(Unit) { backFocus.requestFocus() }

    DisposableEffect(session) {
        session.attach()
        onDispose {
            // Keep exchange listeners alive over activity recreation, but never after leaving.
            if (activity?.isChangingConfigurations != true) session.detach()
        }
    }

    DisposableEffect(browser, lifecycle) {
        val web = browser
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> web?.onResume()
                Lifecycle.Event.ON_PAUSE -> web?.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            web?.onResume()
        } else {
            web?.onPause()
        }
        onDispose {
            lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(instance) {
        onDispose {
            val web = browser
            if (web != null) {
                session.generation++
                session.extracting = false
                web.tag = null
                // saveState retains history, not DOM/JavaScript or entered password fields.
                if (activity?.isChangingConfigurations == true) {
                    session.history = Bundle().also { web.saveState(it) }
                }
                web.stopLoading()
                web.onPause()
                web.webChromeClient = null
                web.webViewClient = WebViewClient()
                (web.parent as? ViewGroup)?.removeView(web)
                web.removeAllViews()
                web.destroy()
            }
        }
    }

    var showHelp by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { goBack() },
                enabled = !session.inFlight,
                modifier = Modifier.focusRequester(backFocus)
            ) {
                Text(stringResource(R.string.tv_google_back))
            }
            Text(
                stringResource(R.string.tv_google_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = !session.busy,
                onClick = {
                    session.generation++
                    session.extracting = false
                    session.error = null
                    session.loading = true
                    session.history = null
                    instance++
                }
            ) {
                Text(
                    stringResource(
                        if (session.error !=
                            null
                        ) {
                            R.string.tv_google_retry
                        } else {
                            R.string.tv_google_reload
                        }
                    )
                )
            }
            Button(
                enabled = browser != null && !session.busy && session.error == null,
                onClick = { browser?.requestFocus() }
            ) {
                Text(stringResource(R.string.tv_google_open_page))
            }
            Button(onClick = { showHelp = !showHelp }) {
                Text(stringResource(R.string.tv_google_help))
            }
        }
        if (showHelp) {
            Text(
                stringResource(R.string.tv_google_limitations),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                stringResource(R.string.tv_google_remote_hint),
                style = MaterialTheme.typography.bodySmall
            )
        }
        session.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        if (session.busy) {
            Text(stringResource(R.string.tv_google_finishing))
        } else if (session.loading) {
            Text(stringResource(R.string.tv_google_loading))
        }
        if (session.loading || session.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Changing this key retries WebView construction after a missing/broken provider.
            androidx.compose.runtime.key(instance) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        if (session.error == R.string.tv_google_webview_unavailable) {
                            return@AndroidView android.widget.FrameLayout(ctx)
                        }
                        var created: WebView? = null
                        try {
                            WebView(ctx).also { web ->
                                created = web
                                web.settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    setSupportZoom(true)
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    javaScriptCanOpenWindowsAutomatically = false
                                    setSupportMultipleWindows(false)
                                }
                                web.isFocusable = true
                                web.isFocusableInTouchMode = true
                                val lifetime = Any()
                                web.tag = lifetime
                                // Native WebView handles D-pad/Select and text input; no key shim.
                                web.webViewClient = googleClient(session) {
                                    session.error = R.string.tv_google_webview_unavailable
                                    session.loading = false
                                    // Replacing the AndroidView destroys the dead renderer now.
                                    // Preserve any already-running authentication exchange.
                                    instance++
                                }
                                browser = web
                                val cookies = CookieManager.getInstance()
                                cookies.setAcceptCookie(true)
                                cookies.setAcceptThirdPartyCookies(web, false)
                                val saved = session.history
                                session.history = null
                                if (saved != null && web.restoreState(saved) != null) {
                                    web.reload()
                                } else if (session.cookiesInitialized) {
                                    web.loadUrl(GOOGLE_SETUP)
                                } else {
                                    cookies.removeAllCookies {
                                        if (web.tag === lifetime) {
                                            session.cookiesInitialized = true
                                            web.loadUrl(GOOGLE_SETUP)
                                        }
                                    }
                                }
                            }
                        } catch (_: Exception) {
                            created?.destroy()
                            browser = null
                            session.pageFailure(R.string.tv_google_webview_unavailable)
                            android.widget.FrameLayout(ctx)
                        } catch (_: LinkageError) {
                            created?.destroy()
                            browser = null
                            session.pageFailure(R.string.tv_google_webview_unavailable)
                            android.widget.FrameLayout(ctx)
                        }
                    },
                    update = { view ->
                        // Freeze the page during exchange; repeated Select cannot submit twice.
                        view.visibility = if (session.error == null && !session.busy) {
                            android.view.View.VISIBLE
                        } else {
                            android.view.View.INVISIBLE
                        }
                    }
                )
            }
        }
    }
}

private fun googleClient(session: GoogleLoginSession, onProviderFailure: () -> Unit) =
    object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            if (trustedGooglePage(request.url.toString())) return false
            session.pageFailure(R.string.tv_google_blocked_page)
            return true
        }

        @Deprecated("Required for Android 6 WebView")
        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
            if (trustedGooglePage(url)) return false
            session.pageFailure(R.string.tv_google_blocked_page)
            return true
        }

        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
            session.generation++
            session.extracting = false
            if (!trustedGooglePage(url)) {
                view.stopLoading()
                session.pageFailure(R.string.tv_google_blocked_page)
            } else if (session.error == null) {
                session.loading = true
            }
        }

        override fun onPageFinished(view: WebView, url: String) {
            session.loading = false
            if (session.busy ||
                session.error != null ||
                session.extracting ||
                !trustedGooglePage(url) ||
                !trustedGooglePage(view.url) ||
                view.url != url
            ) {
                return
            }
            val cookies = CookieManager.getInstance().getCookie(GOOGLE_SETUP) ?: return
            val token =
                AC2DMUtil.parseCookieString(cookies)["oauth_token"]?.takeIf { it.isNotBlank() }
                    ?: return
            session.extracting = true
            val generation = session.generation
            view.evaluateJavascript(PROFILE_EMAIL) { result ->
                if (generation != session.generation ||
                    !trustedGooglePage(view.url) ||
                    view.url != url
                ) {
                    return@evaluateJavascript
                }
                session.extracting = false
                val email = runCatching { JSONTokener(result).nextValue() as? String }.getOrNull()
                if (!validEmail(email)) {
                    session.fail(R.string.tv_google_email_error)
                } else {
                    session.submit(view.context, requireNotNull(email), token)
                }
            }
        }

        override fun onReceivedError(
            view: WebView,
            request: WebResourceRequest,
            error: WebResourceError
        ) {
            if (request.isForMainFrame && !session.busy) session.fail(R.string.tv_google_page_error)
        }

        @Deprecated("Required for Android 6 WebView")
        override fun onReceivedError(
            view: WebView,
            code: Int,
            description: String?,
            failingUrl: String?
        ) {
            if (!session.busy) session.fail(R.string.tv_google_page_error)
        }

        override fun onReceivedHttpError(
            view: WebView,
            request: WebResourceRequest,
            errorResponse: WebResourceResponse
        ) {
            if (request.isForMainFrame && !session.busy) session.fail(R.string.tv_google_page_error)
        }

        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
            handler.cancel()
            if (!session.busy) session.fail(R.string.tv_google_secure_error)
        }

        override fun onRenderProcessGone(
            view: WebView,
            detail: android.webkit.RenderProcessGoneDetail
        ): Boolean {
            onProviderFailure()
            return true
        }
    }
