package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.core.PpCategory
import com.example.core.ProfilePicturePool
import com.example.core.TotpGenerator
import com.example.ui.state.AccountActionTool
import com.example.ui.state.AccountActionToolMode
import kotlinx.coroutines.delay

private const val HIDDEN_MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.6478.122 Mobile Safari/537.36"
private val HIDDEN_M_FB_PROFILE_URL get() = com.example.core.SecurityVault.M_FB_PROFILE_URL
private val HIDDEN_M_FB_2FA_INTRO_URL get() = com.example.core.SecurityVault.ACCOUNTS_CENTER_2FA_URL
private val HIDDEN_M_FB_2FA_SETTINGS_URL get() = com.example.core.SecurityVault.M_FB_2FA_SETTINGS_URL

private class NonTouchBlockingFrameLayout(context: Context) : FrameLayout(context) {
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false
    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean = false
    override fun onTouchEvent(event: MotionEvent?): Boolean = false
}

private class HiddenAccountToolJsBridge(
    private val webView: WebView,
    private val onTwoFaDetected: (String) -> Unit,
    private val onPpStage: (stage: String, detail: String) -> Unit,
    private val onNativeTapRequested: (stage: String, detail: String, normX: Float, normY: Float) -> Unit,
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
    fun reportPpStage(stage: String, detail: String) {
        webView.post { onPpStage(stage, detail) }
    }

    @JavascriptInterface
    fun requestNativeTap(stage: String, detail: String, normX: Float, normY: Float) {
        webView.post { onNativeTapRequested(stage, detail, normX, normY) }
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

private fun dispatchHiddenWebViewTap(webView: WebView, normX: Float, normY: Float) {
    if (isWebViewDestroyed(webView) || webView.width <= 0 || webView.height <= 0) return
    val x = normX.coerceIn(0.02f, 0.98f) * webView.width.toFloat()
    val y = normY.coerceIn(0.02f, 0.98f) * webView.height.toFloat()
    val automatedWv = webView as? AutomatedWebView
    val downTime = SystemClock.uptimeMillis()
    val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
    if (automatedWv != null) automatedWv.isDispatchingAutomatedTap = true
    try {
        runCatching { webView.dispatchTouchEvent(down) }
    } finally {
        if (automatedWv != null) automatedWv.isDispatchingAutomatedTap = false
    }
    down.recycle()
    webView.postDelayed({
        if (!isWebViewDestroyed(webView)) {
            val up = MotionEvent.obtain(downTime, downTime + 45L, MotionEvent.ACTION_UP, x, y, 0)
            if (automatedWv != null) automatedWv.isDispatchingAutomatedTap = true
            try {
                runCatching { webView.dispatchTouchEvent(up) }
            } finally {
                if (automatedWv != null) automatedWv.isDispatchingAutomatedTap = false
            }
            up.recycle()
        }
    }, 45L)
}

private fun injectHiddenAccountCookies(cookieManager: CookieManager, rawCookie: String) {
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
            val name = pair.substringBefore('=').trim()
            val formatted = if (name.startsWith("__Host-", ignoreCase = true)) {
                "$pair; Path=/; Secure"
            } else {
                "$pair; Domain=.facebook.com; Path=/"
            }
            cookieManager.setCookie(domain, formatted)
        }
    }
    runCatching { cookieManager.flush() }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HiddenAccountToolHost(
    tool: AccountActionTool,
    onProgress: (cUser: String, mode: AccountActionToolMode, detail: String) -> Unit,
    onFinished: () -> Unit,
    onMarkPpDone: (cUser: String, photoPath: String?) -> Unit,
    onSaveTwoFaKey: (cUser: String, secret: String) -> Unit,
    onUpdateStatusMessage: (cUser: String, message: String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val record = tool.record
    val isPpMode = tool.mode == AccountActionToolMode.PP
    val initialUrl = if (isPpMode) "https://mbasic.facebook.com/profile_picture/" else HIDDEN_M_FB_2FA_INTRO_URL

    var webViewRef by remember(tool.requestId) { mutableStateOf<WebView?>(null) }
    var isFinished by remember(tool.requestId) { mutableStateOf(false) }
    var cookiesReady by remember(tool.requestId) { mutableStateOf(false) }
    var photoPayloadSynced by remember(tool.requestId) { mutableStateOf(false) }

    val toolStartedAtMs = remember(tool.requestId) { System.currentTimeMillis() }
    var autoPpState by remember(tool.requestId) { mutableStateOf<AutoPpUploadState?>(null) }
    val latestAutoPpState by rememberUpdatedState(autoPpState)
    var lastNativeTapAtMs by remember(tool.requestId) { mutableLongStateOf(0L) }
    var lastTapStage by remember(tool.requestId) { mutableStateOf("") }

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

    fun finishTool() {
        if (!isFinished) {
            isFinished = true
            onFinished()
        }
    }

    fun handlePpStage(stage: String, detail: String) {
        val st = latestAutoPpState ?: return
        if (st.phase == AutoPpPhase.DONE || st.phase == AutoPpPhase.ERROR) return
        val now = System.currentTimeMillis()

        when (stage) {
            "need_photo_payload" -> {
                photoPayloadSynced = false
            }
            "reopen_file_chooser" -> {
                autoPpState = st.copy(
                    phase = AutoPpPhase.SELECTING_ON_PROFILE,
                    fileInjectedAtMs = 0L,
                    saveClickedAtMs = 0L,
                    statusText = detail
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "profile_trigger_clicked" -> {
                autoPpState = st.copy(
                    statusText = detail,
                    profileTriggerAttempts = st.profileTriggerAttempts + 1
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "wizard_step_clicked" -> {
                autoPpState = st.copy(
                    statusText = detail,
                    wizardSkipCount = st.wizardSkipCount + 1
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "fallback_profile_edit", "retry_profile_edit" -> {
                if (!st.editProfileTried || stage == "retry_profile_edit") {
                    val wv = webViewRef
                    autoPpState = st.copy(
                        statusText = detail,
                        editProfileTried = true,
                        editProfileTriedAtMs = now,
                        wizardSkipCount = maxOf(st.wizardSkipCount, 2),
                        profileTriggerAttempts = 0
                    )
                    photoPayloadSynced = false
                    onProgress(record.cUser, tool.mode, detail)
                    if (wv != null && !isWebViewDestroyed(wv)) {
                        wv.loadUrl("https://m.facebook.com/profile/edit/")
                    }
                }
            }
            "fallback_profile_pp" -> {
                val canRunFallback = st.editProfileTried && (now - st.editProfileTriedAtMs >= 4_500L)
                if (!st.fallbackProfileTried && canRunFallback) {
                    val wv = webViewRef
                    autoPpState = st.copy(
                        statusText = detail,
                        fallbackProfileTried = true,
                        fallbackProfileTriedAtMs = now,
                        wizardSkipCount = maxOf(st.wizardSkipCount, 2),
                        profileTriggerAttempts = 0
                    )
                    photoPayloadSynced = false
                    onProgress(record.cUser, tool.mode, detail)
                    if (wv != null && !isWebViewDestroyed(wv)) {
                        wv.loadUrl("https://mbasic.facebook.com/profile_picture/")
                    }
                }
            }
            "fallback_mfb_profile" -> {
                val wv = webViewRef
                autoPpState = st.copy(
                    statusText = detail,
                    fallbackProfileTried = true,
                    fallbackProfileTriedAtMs = now,
                    wizardSkipCount = maxOf(st.wizardSkipCount, 2)
                )
                photoPayloadSynced = false
                onProgress(record.cUser, tool.mode, detail)
                if (wv != null && !isWebViewDestroyed(wv)) {
                    wv.loadUrl(HIDDEN_M_FB_PROFILE_URL)
                }
            }
            "menu_option_clicked" -> {
                autoPpState = st.copy(
                    statusText = detail,
                    menuOptionClicked = true
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "file_injected" -> {
                autoPpState = st.copy(
                    phase = AutoPpPhase.UPLOADING_PHOTO,
                    statusText = detail,
                    fileInjectedAtMs = if (st.fileInjectedAtMs > 0L) st.fileInjectedAtMs else now,
                    submissionCount = maxOf(st.submissionCount, 1)
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "save_clicked" -> {
                autoPpState = st.copy(
                    phase = AutoPpPhase.UPLOADING_PHOTO,
                    statusText = detail,
                    saveClickedAtMs = now,
                    submissionCount = st.submissionCount + 1
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "upload_done" -> {
                autoPpState = st.copy(
                    phase = AutoPpPhase.DONE,
                    statusText = "Profile Uploaded"
                )
                onMarkPpDone(record.cUser, st.photo?.file?.absolutePath)
                onUpdateStatusMessage(record.cUser, "Profile Uploaded")
                onMessage("Profile Uploaded (${st.category.label})")
                finishTool()
            }
            "pp_problem", "checkpoint_error" -> {
                autoPpState = st.copy(
                    phase = AutoPpPhase.ERROR,
                    statusText = "please menual pp and 2fa this account has problem \uD83E\uDD72"
                )
                onUpdateStatusMessage(record.cUser, "please menual pp and 2fa this account has problem \uD83E\uDD72")
                onMessage("please menual pp and 2fa this account has problem \uD83E\uDD72")
                finishTool()
            }
            "pp_not_available" -> {
                autoPpState = st.copy(
                    phase = AutoPpPhase.ERROR,
                    statusText = "this account 2fa not available"
                )
                onUpdateStatusMessage(record.cUser, "this account 2fa not available")
                onMessage("this account 2fa not available")
                finishTool()
            }
        }
    }

    fun handleNativeTap(stage: String, detail: String, normX: Float, normY: Float) {
        val st = latestAutoPpState ?: return
        if (st.phase == AutoPpPhase.DONE || st.phase == AutoPpPhase.ERROR) return
        val wv = webViewRef ?: return
        if (isWebViewDestroyed(wv)) return

        val now = System.currentTimeMillis()
        val cooldown = if (stage == lastTapStage) 700L else 220L
        if (now - lastNativeTapAtMs < cooldown) return

        lastNativeTapAtMs = now
        lastTapStage = stage
        dispatchHiddenWebViewTap(wv, normX, normY)
        handlePpStage(stage, detail)
    }

    fun handleTwoFaStage(stage: String, detail: String) {
        val st = latestAutoTwoFaState
        if (st.phase == AutoTwoFaPhase.DONE || st.phase == AutoTwoFaPhase.ERROR) return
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
                    onProgress(record.cUser, tool.mode, detail)
                    wv.loadUrl(HIDDEN_M_FB_2FA_SETTINGS_URL)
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
                onProgress(record.cUser, tool.mode, detail)
            }
            "twofa_already_created" -> {
                autoTwoFaState = st.copy(
                    phase = AutoTwoFaPhase.DONE,
                    statusText = "2fa arlady created"
                )
                onUpdateStatusMessage(record.cUser, "2fa arlady created")
                onMessage("2fa arlady created")
                finishTool()
            }
            "twofa_not_available", "checkpoint_error" -> {
                autoTwoFaState = st.copy(
                    phase = AutoTwoFaPhase.ERROR,
                    statusText = "this account 2fa not available"
                )
                onUpdateStatusMessage(record.cUser, "this account 2fa not available")
                onMessage("this account 2fa not available")
                finishTool()
            }
            "code_filled" -> {
                val snap = TotpGenerator.generateNow(draft)
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = 3,
                    lastFilledCode = snap?.code.orEmpty(),
                    codeFilledAtMs = now
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "code_submitted" -> {
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = 3,
                    codeSubmittedAtMs = now
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "twofa_done_clicked" -> {
                autoTwoFaState = st.copy(
                    statusText = detail,
                    stepIndex = 4,
                    doneClickedAtMs = if (st.doneClickedAtMs > 0L) st.doneClickedAtMs else now
                )
                onProgress(record.cUser, tool.mode, detail)
            }
            "twofa_done" -> {
                // Only save the 2FA key to the banner after Done button has been clicked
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
                finishTool()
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
        dispatchHiddenWebViewTap(wv, normX, normY)
        handleTwoFaStage(stage, detail)
    }

    // Prepare PP photo immediately when started in PP mode
    LaunchedEffect(tool.requestId, isPpMode) {
        if (!isPpMode) return@LaunchedEffect
        val category = tool.initialCategory ?: PpCategory.MALE
        onProgress(record.cUser, tool.mode, "Uploading PP...")
        autoPpState = AutoPpUploadState(
            category = category,
            phase = AutoPpPhase.LOADING_PHOTO,
            statusText = "Uploading PP..."
        )
        val prepared = runCatching {
            ProfilePicturePool.acquirePhoto(context, category)
        }.getOrNull()

        if (prepared == null) {
            autoPpState = AutoPpUploadState(
                category = category,
                phase = AutoPpPhase.ERROR,
                statusText = "Could not prepare ${category.label} photo"
            )
            onUpdateStatusMessage(record.cUser, "Could not prepare ${category.label} photo")
            onMessage("Could not prepare ${category.label} photo")
            finishTool()
            return@LaunchedEffect
        }

        val nextState = AutoPpUploadState(
            category = category,
            photo = prepared,
            phase = AutoPpPhase.SELECTING_ON_PROFILE,
            statusText = "Uploading PP...",
            startedAtMs = toolStartedAtMs
        )
        autoPpState = nextState
        onProgress(record.cUser, tool.mode, nextState.statusText)

        val wv = webViewRef
        if (cookiesReady && wv != null && !isWebViewDestroyed(wv)) {
            val cur = wv.url.orEmpty()
            if (cur.contains("m.facebook.com") && !cur.contains("checkpoint")) {
                val needPayload = !photoPayloadSynced
                photoPayloadSynced = true
                wv.evaluateJavascript(
                    buildPpAutoUploadJs(prepared, nextState, System.currentTimeMillis(), includePhotoPayload = needPayload),
                    null
                )
            } else if (cur.isNotBlank()) {
                photoPayloadSynced = false
                wv.loadUrl(HIDDEN_M_FB_PROFILE_URL)
            }
        }
    }

    // Step-by-step PP automation driver
    LaunchedEffect(tool.requestId, isPpMode, autoPpState?.photo?.file?.absolutePath) {
        if (!isPpMode) return@LaunchedEffect
        while (true) {
            val st = latestAutoPpState ?: break
            if (st.phase != AutoPpPhase.SELECTING_ON_PROFILE && st.phase != AutoPpPhase.UPLOADING_PHOTO) {
                break
            }
            val photo = st.photo ?: break
            val now = System.currentTimeMillis()
            val elapsedMs = now - st.startedAtMs
            val wv = webViewRef

            if (elapsedMs >= 20_000L) {
                autoPpState = st.copy(
                    phase = AutoPpPhase.ERROR,
                    statusText = "PP upload timed out"
                )
                onUpdateStatusMessage(record.cUser, "PP upload timed out")
                onMessage("PP upload timed out")
                finishTool()
                break
            } else if (cookiesReady && wv != null && !isWebViewDestroyed(wv)) {
                val needPayload = !photoPayloadSynced && st.fileInjectedAtMs <= 0L
                if (needPayload) photoPayloadSynced = true
                wv.evaluateJavascript(
                    buildPpAutoUploadJs(photo, st, now, includePhotoPayload = needPayload),
                    null
                )
            }
            delay(300L)
        }
    }

    // Step-by-step 2FA automation driver
    LaunchedEffect(tool.requestId, isPpMode, autoTwoFaState.enabled, autoTwoFaState.phase, autoTwoFaState.startedAtMs) {
        if (isPpMode) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            val st = latestAutoTwoFaState
            val draft = latestTwoFaDraft
            if (!st.enabled || st.phase != AutoTwoFaPhase.RUNNING) break
            if (now - st.startedAtMs >= 120_000L) {
                autoTwoFaState = st.copy(
                    phase = AutoTwoFaPhase.ERROR,
                    statusText = "2FA setup timed out"
                )
                onUpdateStatusMessage(record.cUser, "2FA setup timed out")
                onMessage("2FA setup timed out for ${record.cUser}")
                finishTool()
                break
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
            delay(500L)
        }
    }

    DisposableEffect(tool.requestId) {
        onDispose {
            destroyWebViewSafely(webViewRef)
            webViewRef = null
        }
    }

    // Visible live preview Dialog so the user can watch the PP / 2FA automation in real time
    Dialog(
        onDismissRequest = { finishTool() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(580.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isPpMode) "Profile Picture Live Automation" else "2FA Live Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = record.cUser,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { finishTool() },
                        modifier = Modifier.size(32.dp).testTag("close_tool_dialog")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    NonTouchBlockingFrameLayout(ctx).apply {
                        isSoundEffectsEnabled = false
                        isHapticFeedbackEnabled = false
                        isClickable = false
                        isLongClickable = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                            defaultFocusHighlightEnabled = false
                        }
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        val wv = AutomatedWebView(ctx).apply {
                            blockKeyboardCompletely = true
                            isSoundEffectsEnabled = false
                            isHapticFeedbackEnabled = false
                            isLongClickable = false
                            setOnLongClickListener { true }
                            isVerticalScrollBarEnabled = false
                            isHorizontalScrollBarEnabled = false
                            overScrollMode = View.OVER_SCROLL_NEVER
                            isFocusable = false
                            isFocusableInTouchMode = false
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                defaultFocusHighlightEnabled = false
                                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                            }
                            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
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
                            val loadedOnce = java.util.concurrent.atomic.AtomicBoolean(false)
                            val startWithCookies = {
                                if (loadedOnce.compareAndSet(false, true) && !isWebViewDestroyed(this)) {
                                    injectHiddenAccountCookies(cm, record.cookie)
                                    cookiesReady = true
                                    loadUrl(initialUrl)
                                }
                            }
                            cm.removeAllCookies {
                                post { startWithCookies() }
                            }
                            postDelayed({ startWithCookies() }, 100L)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                allowFileAccess = false
                                allowContentAccess = true
                                saveFormData = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                userAgentString = HIDDEN_MOBILE_CHROME_UA
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }
                            addJavascriptInterface(
                                HiddenAccountToolJsBridge(
                                    webView = this,
                                    onTwoFaDetected = { detected ->
                                        val curDraft = latestTwoFaDraft
                                        if (detected != curDraft && (curDraft.isBlank() || detected.length >= curDraft.length)) {
                                            twoFaDraft = detected
                                            onProgress(record.cUser, tool.mode, "Setting up 2FA...")
                                        }
                                    },
                                    onPpStage = { stage, detail ->
                                        handlePpStage(stage, detail)
                                    },
                                    onNativeTapRequested = { stage, detail, normX, normY ->
                                        handleNativeTap(stage, detail, normX, normY)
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
                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    val autoSt = latestAutoPpState
                                    val autoPhoto = autoSt?.photo
                                    if (
                                        autoPhoto != null &&
                                        (autoSt.phase == AutoPpPhase.SELECTING_ON_PROFILE || autoSt.phase == AutoPpPhase.UPLOADING_PHOTO)
                                    ) {
                                        val contentUri = runCatching {
                                            FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                autoPhoto.file
                                            )
                                        }.getOrElse { Uri.fromFile(autoPhoto.file) }
                                        filePathCallback?.onReceiveValue(arrayOf(contentUri))
                                        handlePpStage("file_injected", "Uploading PP...")
                                        return true
                                    }
                                    filePathCallback?.onReceiveValue(null)
                                    return true
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                @SuppressLint("NewApi")
                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && detail?.didCrash() == true) {
                                        onMessage("Tool session restarted")
                                    }
                                    destroyWebViewSafely(view)
                                    if (webViewRef === view) {
                                        webViewRef = null
                                    }
                                    finishTool()
                                    return true
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    photoPayloadSynced = false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (view == null || isWebViewDestroyed(view)) return
                                    if (isPpMode) {
                                        val st = latestAutoPpState
                                        val photo = st?.photo
                                        if (
                                            photo != null &&
                                            (st.phase == AutoPpPhase.SELECTING_ON_PROFILE || st.phase == AutoPpPhase.UPLOADING_PHOTO)
                                        ) {
                                            val needPayload = st.fileInjectedAtMs <= 0L
                                            if (needPayload) photoPayloadSynced = true
                                            view.evaluateJavascript(
                                                buildPpAutoUploadJs(photo, st, System.currentTimeMillis(), includePhotoPayload = needPayload),
                                                null
                                            )
                                        }
                                    } else {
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
                        }
                        webViewRef = wv
                        addView(wv)
                    }
                }
            )
        }

                Button(
                    onClick = { finishTool() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("finish_tool_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Close / Finish", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
