package com.example.ui.components

import android.annotation.SuppressLint
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.core.TotpGenerator
import com.example.ui.state.AccountActionTool
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

private const val TWO_FA_VIEW_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.6478.122 Mobile Safari/537.36"
private val TWO_FA_INTRO_URL get() = com.example.core.SecurityVault.ACCOUNTS_CENTER_2FA_URL
private val TWO_FA_SETTINGS_URL get() = com.example.core.SecurityVault.M_FB_2FA_SETTINGS_URL

private class TwoFaViewJsBridge(
    private val webView: WebView,
    private val onTwoFaDetected: (String) -> Unit,
    private val onTwoFaStage: (stage: String, detail: String) -> Unit,
    private val onNativeTwoFaTapRequested: (stage: String, detail: String, normX: Float, normY: Float) -> Unit
) {
    @JavascriptInterface
    fun reportTwoFactorSecret(rawSecret: String) {
        val normalized = TotpGenerator.normalizeSecret(rawSecret)
        if (normalized.length >= 16 && TotpGenerator.generateNow(normalized) != null) {
            webView.post { onTwoFaDetected(normalized) }
        }
    }

    @JavascriptInterface
    fun reportTwoFaStage(stage: String, detail: String) {
        webView.post { onTwoFaStage(stage, detail) }
    }

    @JavascriptInterface
    fun requestNativeTwoFaTap(stage: String, detail: String, normX: Float, normY: Float) {
        webView.post { onNativeTwoFaTapRequested(stage, detail, normX, normY) }
    }
}

private fun dispatchTwoFaWebViewTap(webView: WebView, normX: Float, normY: Float) {
    if (isWebViewDestroyed(webView) || webView.width <= 0 || webView.height <= 0) return
    val x = normX.coerceIn(0.02f, 0.98f) * webView.width.toFloat()
    val y = normY.coerceIn(0.02f, 0.98f) * webView.height.toFloat()
    val downTime = SystemClock.uptimeMillis()
    val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
    webView.dispatchTouchEvent(down)
    down.recycle()
    webView.postDelayed({
        if (!isWebViewDestroyed(webView)) {
            val up = MotionEvent.obtain(downTime, downTime + 45L, MotionEvent.ACTION_UP, x, y, 0)
            webView.dispatchTouchEvent(up)
            up.recycle()
        }
    }, 45L)
}

private fun injectTwoFaCookies(cookieManager: CookieManager, rawCookie: String) {
    cookieManager.setAcceptCookie(true)
    val domains = com.example.core.SecurityVault.FB_COOKIE_DOMAINS
    val pairs = rawCookie.split(';')
        .map { it.trim() }
        .filter { '=' in it }
        .filterNot {
            val k = it.substringBefore('=').trim().lowercase()
            k in setOf("path", "domain", "expires", "max-age", "secure", "httponly", "samesite")
        }
    domains.forEach { domain ->
        pairs.forEach { pair ->
            cookieManager.setCookie(domain, "$pair; Domain=.facebook.com; Path=/")
        }
    }
    runCatching { cookieManager.flush() }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TwoFaViewDialog(
    tool: AccountActionTool,
    onDismiss: () -> Unit,
    onSaveTwoFaKey: (cUser: String, secret: String) -> Unit,
    onUpdateStatusMessage: (cUser: String, message: String) -> Unit,
    onMessage: (String) -> Unit
) {
    val record = tool.record
    val clipboard = LocalClipboardManager.current

    var currentUrl by remember(tool.requestId) { mutableStateOf(TWO_FA_INTRO_URL) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember(tool.requestId) { mutableStateOf<WebView?>(null) }

    var twoFaDraft by remember(tool.requestId) { mutableStateOf(record.twoFactorKey) }
    val latestTwoFaDraft by rememberUpdatedState(twoFaDraft)
    var lastAutoSavedSecret by remember(tool.requestId) { mutableStateOf(record.twoFactorKey) }
    var autoTwoFaState by remember(tool.requestId) {
        mutableStateOf(
            AutoTwoFaState(
                enabled = true,
                phase = AutoTwoFaPhase.RUNNING,
                statusText = "Setting up 2FA...",
                startedAtMs = System.currentTimeMillis()
            )
        )
    }
    val latestAutoTwoFaState by rememberUpdatedState(autoTwoFaState)
    var lastTwoFaTapAtMs by remember(tool.requestId) { mutableLongStateOf(0L) }
    var lastTwoFaTapStage by remember(tool.requestId) { mutableStateOf("") }
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun handleTwoFaStage(stage: String, detail: String) {
        val st = latestAutoTwoFaState
        if (st.phase == AutoTwoFaPhase.DONE) return
        val wv = webViewRef
        val now = System.currentTimeMillis()
        val draft = latestTwoFaDraft

        when (stage) {
            "fallback_settings" -> {
                if (!st.fallbackSettingsTried && wv != null && !isWebViewDestroyed(wv)) {
                    autoTwoFaState = st.copy(
                        statusText = detail,
                        fallbackSettingsTried = true,
                        stepIndex = 1
                    )
                    currentUrl = TWO_FA_SETTINGS_URL
                    wv.loadUrl(TWO_FA_SETTINGS_URL)
                }
            }
            "twofa_step",
            "twofa_submit_password",
            "twofa_select_auth_app",
            "twofa_next_from_key",
            "twofa_select_account",
            "twofa_advance" -> {
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = if (draft.isNotBlank()) 2 else 1
                )
            }
            "twofa_already_created" -> {
                autoTwoFaState = st.copy(
                    phase = AutoTwoFaPhase.DONE,
                    statusText = "2fa arlady created"
                )
                onUpdateStatusMessage(record.cUser, "2fa arlady created")
                onMessage("2fa arlady created")
            }
            "twofa_not_available", "checkpoint_error" -> {
                autoTwoFaState = st.copy(
                    phase = AutoTwoFaPhase.ERROR,
                    statusText = "this account 2fa not available"
                )
                onUpdateStatusMessage(record.cUser, "this account 2fa not available")
                onMessage("this account 2fa not available")
            }
            "code_filled" -> {
                val snap = TotpGenerator.generateNow(draft)
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = 3,
                    lastFilledCode = snap?.code.orEmpty(),
                    codeFilledAtMs = now
                )
            }
            "code_submitted" -> {
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = 3,
                    codeSubmittedAtMs = now
                )
            }
            "twofa_done_clicked" -> {
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = 4,
                    doneClickedAtMs = if (st.doneClickedAtMs > 0L) st.doneClickedAtMs else now
                )
            }
            "twofa_done" -> {
                if (st.doneClickedAtMs <= 0L) return
                if (draft.isNotBlank() && draft != lastAutoSavedSecret) {
                    lastAutoSavedSecret = draft
                    onSaveTwoFaKey(record.cUser, draft)
                }
                autoTwoFaState = st.copy(
                    phase = AutoTwoFaPhase.DONE,
                    stepIndex = 4,
                    statusText = "2fa arlady created"
                )
                onUpdateStatusMessage(record.cUser, "2fa arlady created")
                onMessage("2fa arlady created")
            }
        }
    }

    fun handleNativeTwoFaTap(stage: String, detail: String, normX: Float, normY: Float) {
        val st = latestAutoTwoFaState
        if (!st.enabled || st.phase != AutoTwoFaPhase.RUNNING) return
        val wv = webViewRef ?: return
        if (isWebViewDestroyed(wv)) return

        val now = System.currentTimeMillis()
        val cooldown = if (stage == lastTwoFaTapStage) {
            if (stage == "twofa_submit_password" || stage == "code_submitted") 2200L else 1400L
        } else {
            350L
        }
        if (now - lastTwoFaTapAtMs < cooldown) return

        lastTwoFaTapAtMs = now
        lastTwoFaTapStage = stage
        dispatchTwoFaWebViewTap(wv, normX, normY)
        handleTwoFaStage(stage, detail)
    }

    val totpSnapshot = remember(twoFaDraft, tickMs) {
        TotpGenerator.generateNow(twoFaDraft, tickMs)
    }

    LaunchedEffect(tool.requestId, autoTwoFaState.enabled, autoTwoFaState.phase, autoTwoFaState.startedAtMs) {
        while (true) {
            val now = System.currentTimeMillis()
            tickMs = now
            val st = latestAutoTwoFaState
            val draft = latestTwoFaDraft
            if (st.enabled && st.phase == AutoTwoFaPhase.RUNNING && (st.startedAtMs > 0L || draft.isNotBlank())) {
                if (now - st.startedAtMs >= 120_000L) {
                    autoTwoFaState = st.copy(
                        phase = AutoTwoFaPhase.ERROR,
                        statusText = "Timed out — tap Retry to continue 2FA setup"
                    )
                } else {
                    val wv = webViewRef
                    if (wv != null && !isWebViewDestroyed(wv)) {
                        val liveSnap = TotpGenerator.generateNow(draft, now)
                        wv.evaluateJavascript(
                            buildTwoFaAutoSetupJs(
                                accountPassword = record.password,
                                detectedSecret = draft,
                                totpCode = liveSnap?.code,
                                secondsRemaining = liveSnap?.secondsRemaining ?: 30,
                                state = st
                            ),
                            null
                        )
                    }
                }
            }
            delay(500L)
        }
    }

    DisposableEffect(tool.requestId) {
        onDispose {
            destroyWebViewSafely(webViewRef)
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "2FA Setup",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "2FA Setup & Authenticator",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UID ${record.cUser}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_account_tool_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = currentUrl.contains(com.example.core.SecurityVault.ACCOUNTS_CENTER_KEYWORD) || currentUrl.contains("two_factor"),
                        onClick = {
                            currentUrl = TWO_FA_INTRO_URL
                            webViewRef?.loadUrl(TWO_FA_INTRO_URL)
                        },
                        label = { Text("Accounts Center", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = currentUrl.contains("2fac"),
                        onClick = {
                            currentUrl = TWO_FA_SETTINGS_URL
                            webViewRef?.loadUrl(TWO_FA_SETTINGS_URL)
                        },
                        label = { Text("m.fb 2FA", style = MaterialTheme.typography.labelSmall) }
                    )
                    if (record.password.isNotBlank()) {
                        Spacer(modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(record.password))
                                onMessage("Password copied")
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Copy Pass",
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Pass", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TwoFaAutoStatusStrip(
                            state = autoTwoFaState,
                            hasKey = twoFaDraft.isNotBlank(),
                            onRetryAuto = {
                                lastTwoFaTapAtMs = 0L
                                lastTwoFaTapStage = ""
                                autoTwoFaState = AutoTwoFaState(
                                    enabled = true,
                                    phase = AutoTwoFaPhase.RUNNING,
                                    statusText = "Retrying Accounts Center 2FA...",
                                    startedAtMs = System.currentTimeMillis()
                                )
                                val wv = webViewRef
                                if (wv != null && !isWebViewDestroyed(wv)) {
                                    wv.loadUrl(TWO_FA_INTRO_URL)
                                }
                            },
                            onToggleEnabled = {
                                val cur = autoTwoFaState
                                autoTwoFaState = cur.copy(
                                    enabled = !cur.enabled,
                                    statusText = if (!cur.enabled) "Resumed auto 2FA setup..." else "Auto 2FA paused"
                                )
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = twoFaDraft,
                                onValueChange = { twoFaDraft = it },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = "2FA Secret Key",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("2FA Secret Key", style = MaterialTheme.typography.labelSmall) },
                                placeholder = { Text("Auto-detecting Base32 key...", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("two_fa_secret_input")
                            )
                            Button(
                                onClick = { onSaveTwoFaKey(record.cUser, twoFaDraft) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("save_two_fa_key_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Save,
                                    contentDescription = "Save 2FA Key",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (totpSnapshot != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        clipboard.setText(AnnotatedString(totpSnapshot.code))
                                        onMessage("2FA Code copied: ${totpSnapshot.code}")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "2FA Code:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = totpSnapshot.code,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "(${totpSnapshot.secondsRemaining}s)",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy 2FA Code",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }

                // Live visible 2FA WebView (kept ON per user request)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                val wv = AutomatedWebView(ctx).apply {
                                    blockKeyboardCompletely = true
                                    manualKeyboardAllowedUntilMs = 0L
                                    isFocusable = false
                                    isFocusableInTouchMode = false
                                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    var cm = CookieManager.getInstance()
                                    if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }.getOrDefault(false)) {
                                        runCatching {
                                            WebViewCompat.setProfile(this, "rc_account_tool")
                                            cm = WebViewCompat.getProfile(this).cookieManager
                                        }
                                    }
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(this, true)
                                    cm.removeAllCookies {
                                        injectTwoFaCookies(cm, record.cookie)
                                        post { loadUrl(TWO_FA_INTRO_URL) }
                                    }
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        databaseEnabled = true
                                        allowFileAccess = false
                                        allowContentAccess = true
                                        useWideViewPort = true
                                        loadWithOverviewMode = true
                                        userAgentString = TWO_FA_VIEW_UA
                                        cacheMode = WebSettings.LOAD_DEFAULT
                                    }
                                    addJavascriptInterface(
                                        TwoFaViewJsBridge(
                                            webView = this,
                                            onTwoFaDetected = { detected ->
                                                val curDraft = latestTwoFaDraft
                                                val changed = detected != curDraft && (curDraft.isBlank() || detected.length >= curDraft.length)
                                                if (changed) {
                                                    twoFaDraft = detected
                                                    val st = latestAutoTwoFaState
                                                    if (st.phase == AutoTwoFaPhase.RUNNING) {
                                                        autoTwoFaState = st.copy(
                                                            statusText = "Key captured (${detected.length} chars) — generating 6-digit code..."
                                                        )
                                                    }
                                                }
                                            },
                                            onTwoFaStage = { stage, detail ->
                                                handleTwoFaStage(stage, detail)
                                            },
                                            onNativeTwoFaTapRequested = { stage, detail, normX, normY ->
                                                handleNativeTwoFaTap(stage, detail, normX, normY)
                                            }
                                        ),
                                        "RchubAccountToolBridge"
                                    )
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress
                                        }
                                    }
                                    webViewClient = object : WebViewClient() {
                                        @SuppressLint("NewApi")
                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: RenderProcessGoneDetail?
                                        ): Boolean {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && detail?.didCrash() == true) {
                                                onMessage("2FA WebView restarted")
                                            }
                                            destroyWebViewSafely(view)
                                            return true
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            currentUrl = url.orEmpty()
                                            if (view == null || isWebViewDestroyed(view)) return
                                            val st = latestAutoTwoFaState
                                            val curDraft = latestTwoFaDraft
                                            if (st.enabled && st.phase == AutoTwoFaPhase.RUNNING) {
                                                val liveSnap = TotpGenerator.generateNow(curDraft)
                                                view.evaluateJavascript(
                                                    buildTwoFaAutoSetupJs(
                                                        accountPassword = record.password,
                                                        detectedSecret = curDraft,
                                                        totpCode = liveSnap?.code,
                                                        secondsRemaining = liveSnap?.secondsRemaining ?: 30,
                                                        state = st
                                                    ),
                                                    null
                                                )
                                            }
                                        }
                                    }
                                }
                                webViewRef = wv
                                addView(wv)
                            }
                        }
                    )
                }
            }
        }
    }
}
