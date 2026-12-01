package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal enum class AutoTwoFaPhase {
    RUNNING,
    DONE,
    ERROR
}

internal data class AutoTwoFaState(
    val enabled: Boolean = true,
    val phase: AutoTwoFaPhase = AutoTwoFaPhase.RUNNING,
    val stepIndex: Int = 1,
    val statusText: String = "Setting up 2FA...",
    val startedAtMs: Long = System.currentTimeMillis(),
    val lastFilledCode: String = "",
    val codeFilledAtMs: Long = 0L,
    val codeSubmittedAtMs: Long = 0L,
    val doneClickedAtMs: Long = 0L,
    val fallbackSettingsTried: Boolean = false
)

@Composable
internal fun TwoFaAutoStatusStrip(
    state: AutoTwoFaState,
    hasKey: Boolean,
    onRetryAuto: () -> Unit,
    onToggleEnabled: () -> Unit
) {
    val bgColor = when (state.phase) {
        AutoTwoFaPhase.DONE -> Color(0xFF10B981).copy(alpha = 0.14f)
        AutoTwoFaPhase.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        AutoTwoFaPhase.RUNNING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }

    val effectiveStep = when {
        state.phase == AutoTwoFaPhase.DONE -> 4
        state.lastFilledCode.length == 6 -> 3
        hasKey -> 2
        else -> state.stepIndex.coerceIn(1, 4)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (state.phase) {
                    AutoTwoFaPhase.DONE -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "2FA Complete",
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(18.dp)
                    )
                    AutoTwoFaPhase.ERROR -> Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "2FA Error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    AutoTwoFaPhase.RUNNING -> if (state.enabled) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Auto Paused",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = when {
                            state.phase == AutoTwoFaPhase.DONE -> "2FA Enabled & Key Saved"
                            state.phase == AutoTwoFaPhase.ERROR -> "Auto 2FA Needs Attention"
                            state.enabled -> "Setting up 2FA..."
                            else -> "Auto 2FA Paused"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.phase == AutoTwoFaPhase.ERROR) {
                    OutlinedButton(
                        onClick = onRetryAuto,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("retry_auto_two_fa_button")
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                } else if (state.phase == AutoTwoFaPhase.RUNNING) {
                    OutlinedButton(
                        onClick = onToggleEnabled,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("toggle_auto_two_fa_button")
                    ) {
                        Text(
                            text = if (state.enabled) "Pause" else "Resume",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (state.phase == AutoTwoFaPhase.RUNNING) {
                LinearProgressIndicator(
                    progress = { effectiveStep / 4f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

private fun escapeJsSingleQuoted(value: String): String {
    return value
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "")
        .replace("\r", "")
}

internal fun buildTwoFaAutoSetupJs(
    accountPassword: String,
    detectedSecret: String,
    totpCode: String?,
    secondsRemaining: Int,
    state: AutoTwoFaState
): String {
    val safePass = escapeJsSingleQuoted(accountPassword)
    val safeSecret = escapeJsSingleQuoted(detectedSecret)
    val safeCode = escapeJsSingleQuoted(totpCode.orEmpty())
    val safeFilledCode = escapeJsSingleQuoted(state.lastFilledCode)
    val nowMs = System.currentTimeMillis()
    val elapsedSinceCode = if (state.codeSubmittedAtMs > 0L) (nowMs - state.codeSubmittedAtMs) else -1L
    val elapsedSinceFill = if (state.codeFilledAtMs > 0L) (nowMs - state.codeFilledAtMs) else -1L
    val elapsedSinceDone = if (state.doneClickedAtMs > 0L) (nowMs - state.doneClickedAtMs) else -1L
    val codeSubmittedBool = if (state.codeSubmittedAtMs > 0L) "true" else "false"
    val doneClickedBool = if (state.doneClickedAtMs > 0L) "true" else "false"

    return """
        (function() {
            try {
                var bridge = window.RchubAccountToolBridge;
                if (!bridge) return;
                if (document.readyState === 'loading') return;

                var href = (window.location && window.location.href) ? window.location.href : '';
                var lowerHref = href.toLowerCase();
                var vw = window.innerWidth || document.documentElement.clientWidth || 360;
                var vh = window.innerHeight || document.documentElement.clientHeight || 640;

                if (lowerHref.indexOf('/checkpoint') !== -1 || lowerHref.indexOf('/login') !== -1) {
                    bridge.reportTwoFaStage('checkpoint_error', 'this account 2fa not available');
                    return;
                }

                var bodyText = (document.body && document.body.innerText) || '';
                if (bodyText.replace(/\s+/g, '').length < 4) return;
                var htmlText = (document.documentElement && document.documentElement.innerHTML) || '';
                var bodyLower = bodyText.toLowerCase();

                try {
                    if (!document.getElementById('rc-hide-tap-style') && document.head) {
                        var stTap = document.createElement('style');
                        stTap.id = 'rc-hide-tap-style';
                        stTap.textContent = '*, *::before, *::after { -webkit-tap-highlight-color: transparent !important; outline: none !important; user-select: none !important; }';
                        document.head.appendChild(stTap);
                    }
                } catch (e) {}

                if (/sorry, something went wrong/i.test(bodyLower)) {
                    bridge.reportTwoFaStage('fallback_settings', 'Setting up 2FA...');
                    return;
                }

                // If Accounts Center shows a foreground dialog/sheet, scope searches to the topmost visible dialog first
                function getActiveRoot() {
                    var dialogs = document.querySelectorAll('[role="dialog"]');
                    for (var di = dialogs.length - 1; di >= 0; di--) {
                        var dlg = dialogs[di];
                        var st = window.getComputedStyle(dlg);
                        if (st && st.display !== 'none' && st.visibility !== 'hidden') {
                            var r = dlg.getBoundingClientRect();
                            if (r.width > 120 && r.height > 80) return dlg;
                        }
                    }
                    return document;
                }
                var activeRoot = getActiveRoot();

                function isDisplayedInDom(el) {
                    if (!el || !el.getBoundingClientRect) return false;
                    if (el.closest && el.closest('[aria-hidden="true"]')) return false;
                    var st = window.getComputedStyle(el);
                    if (!st || st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') <= 0.05) {
                        return false;
                    }
                    var rect = el.getBoundingClientRect();
                    if (rect.width < 6 || rect.height < 6) return false;
                    return true;
                }

                function isEnabled(el) {
                    if (!el) return false;
                    if (el.disabled) return false;
                    if (el.getAttribute && el.getAttribute('aria-disabled') === 'true') return false;
                    return true;
                }

                function ensureInViewportAndCenter(el) {
                    try {
                        var r = el.getBoundingClientRect();
                        if (r.top < 24 || r.bottom > vh - 24 || r.left < 0 || r.right > vw) {
                            el.scrollIntoView({ behavior: 'instant', block: 'center', inline: 'center' });
                        }
                    } catch (e) {}
                    var r2 = el.getBoundingClientRect();
                    var vv = window.visualViewport;
                    var vpW = (vv && vv.width) ? vv.width : vw;
                    var vpH = (vv && vv.height) ? vv.height : vh;
                    var vpOffX = (vv && vv.offsetLeft) ? vv.offsetLeft : 0;
                    var vpOffY = (vv && vv.offsetTop) ? vv.offsetTop : 0;

                    var px = r2.left + r2.width * 0.5;
                    var py = r2.top + r2.height * 0.5;
                    try {
                        var hit = document.elementFromPoint(px, py);
                        if (hit && hit !== el && !el.contains(hit) && !(hit.contains && hit.contains(el))) {
                            el.scrollIntoView({ behavior: 'instant', block: 'center', inline: 'center' });
                            r2 = el.getBoundingClientRect();
                            px = r2.left + r2.width * 0.5;
                            py = r2.top + r2.height * 0.5;
                        }
                    } catch (e) {}

                    var cx = Math.max(0.03, Math.min(0.97, (px - vpOffX) / vpW));
                    var cy = Math.max(0.03, Math.min(0.97, (py - vpOffY) / vpH));
                    return { x: cx, y: cy, px: px, py: py };
                }

                function getInteractiveElements(root) {
                    var r = root || activeRoot || document;
                    return r.querySelectorAll('button, input[type="submit"], input[type="button"], a, label, [role="button"], [role="radio"], [role="link"], [tabindex="0"], [aria-label]');
                }

                function getLabel(el) {
                    return ((el.innerText || el.textContent || el.value || el.getAttribute('aria-label') || '') + '').replace(/\s+/g, ' ').trim();
                }

                function setNativeInputValue(input, val) {
                    try {
                        try { input.dispatchEvent(new FocusEvent('focus', { bubbles: true })); } catch (e) {}
                        var lastVal = input.value;
                        var proto = window.HTMLInputElement && window.HTMLInputElement.prototype;
                        var setter = proto ? Object.getOwnPropertyDescriptor(proto, 'value').set : null;
                        if (setter) {
                            setter.call(input, val);
                        } else {
                            input.value = val;
                        }
                        var tracker = input._valueTracker;
                        if (tracker) {
                            tracker.setValue(lastVal === val ? '' : lastVal);
                        }
                        try {
                            input.dispatchEvent(new InputEvent('input', { bubbles: true, cancelable: true, data: val, inputType: 'insertText' }));
                        } catch (ie) {
                            input.dispatchEvent(new Event('input', { bubbles: true }));
                        }
                        input.dispatchEvent(new Event('change', { bubbles: true }));
                        input.dispatchEvent(new KeyboardEvent('keydown', { key: 'a', bubbles: true }));
                        input.dispatchEvent(new KeyboardEvent('keyup', { key: 'a', bubbles: true }));
                    } catch (e) {}
                }

                function dispatchSyntheticClick(el) {
                    try {
                        var rect = el.getBoundingClientRect();
                        var cx = rect.left + rect.width * 0.5;
                        var cy = rect.top + rect.height * 0.5;
                        if (window.PointerEvent) {
                            el.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                            el.dispatchEvent(new PointerEvent('pointerup', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        }
                        el.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        el.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        el.click();
                    } catch (e) {
                        try { el.click(); } catch (e2) {}
                    }
                }

                function findButtonByRegex(regex, maxLen, excludeNav) {
                    var limit = maxLen || 60;
                    var roots = (activeRoot && activeRoot !== document) ? [activeRoot, document] : [document];
                    for (var ri = 0; ri < roots.length; ri++) {
                        var root = roots[ri];
                        var els = getInteractiveElements(root);
                        var best = null;
                        var bestScore = 999999999;
                        for (var i = 0; i < els.length; i++) {
                            var el = els[i];
                            if (!isDisplayedInDom(el) || !isEnabled(el)) continue;
                            if (excludeNav && el.closest && el.closest('header, nav')) continue;
                            var label = getLabel(el);
                            if (!label || label.length > limit) continue;
                            if (regex.test(label)) {
                                var r = el.getBoundingClientRect();
                                var area = r.width * r.height;
                                var isSemantic = (el.tagName === 'BUTTON' || el.tagName === 'INPUT' || el.getAttribute('role') === 'button');
                                var score = area + (isSemantic ? 0 : 100000);
                                if (score < bestScore) {
                                    bestScore = score;
                                    best = el;
                                }
                            }
                        }
                        if (!best) {
                            var divs = root.querySelectorAll('div, span');
                            for (var j = 0; j < divs.length; j++) {
                                var d = divs[j];
                                if (!isDisplayedInDom(d) || !isEnabled(d)) continue;
                                if (excludeNav && d.closest && d.closest('header, nav')) continue;
                                if (d.children && d.children.length > 3) continue;
                                var dLabel = getLabel(d);
                                if (!dLabel || dLabel.length > limit) continue;
                                if (regex.test(dLabel)) {
                                    var dr = d.getBoundingClientRect();
                                    var dArea = dr.width * dr.height;
                                    if (dr.height >= 26 && dr.width >= 44 && dArea < bestScore) {
                                        bestScore = dArea;
                                        best = d;
                                    }
                                }
                            }
                        }
                        if (best) return best;
                    }
                    return null;
                }

                window._rcActionTimes = window._rcActionTimes || {};
                window._rcActionCounts = window._rcActionCounts || {};
                var nowMs = Date.now();

                function canAttemptAction(actionKey, minIntervalMs) {
                    var last = window._rcActionTimes[actionKey] || 0;
                    if (nowMs - last < minIntervalMs) return false;
                    window._rcActionTimes[actionKey] = nowMs;
                    window._rcActionCounts[actionKey] = (window._rcActionCounts[actionKey] || 0) + 1;
                    return true;
                }

                function tapElement(stage, detail, el, isToggle) {
                    var pt = ensureInViewportAndCenter(el);
                    var attempt = window._rcActionCounts[stage] || 1;
                    if (!isToggle && attempt >= 2) {
                        dispatchSyntheticClick(el);
                    }
                    try {
                        var hit = document.elementFromPoint(pt.px, pt.py);
                        if (hit && hit !== el && !el.contains(hit) && !(hit.contains && hit.contains(el))) {
                            dispatchSyntheticClick(el);
                        }
                    } catch (e) {}
                    bridge.requestNativeTwoFaTap(stage, detail, pt.x, pt.y);
                }

                // 0. Accurate Base32 2FA Secret Key extraction — always prefer the LONGEST valid full key (e.g. 32 chars)
                function normalizeSecretCandidate(raw) {
                    return (raw || '').replace(/[^A-Za-z2-7]/g, '').toUpperCase();
                }

                function isLikelyBase32Secret(raw, fromOtpAuth) {
                    var clean = normalizeSecretCandidate(raw);
                    if (clean.length < 16 || clean.length > 64) return false;
                    if (/^\d+$/.test(clean)) return false;
                    if (fromOtpAuth) return true;
                    // Reject normal English prose containing lowercase words
                    if (/[a-z]{3,}/.test(raw || '')) return false;
                    return /[2-7]/.test(clean) || clean.length >= 28;
                }

                var bestKeyRaw = '';
                var bestKeyCleanLen = 0;
                function considerCandidate(raw, fromOtpAuth) {
                    if (!isLikelyBase32Secret(raw, fromOtpAuth)) return;
                    var cleanLen = normalizeSecretCandidate(raw).length;
                    if (cleanLen > bestKeyCleanLen) {
                        bestKeyCleanLen = cleanLen;
                        bestKeyRaw = raw;
                    }
                }

                var otpMatch = htmlText.match(/otpauth:\/\/totp\/[^"'<\s]*secret=([A-Za-z2-7]{16,64})/i);
                if (otpMatch && otpMatch[1]) {
                    considerCandidate(otpMatch[1], true);
                }

                var keyContainers = document.querySelectorAll('code, pre, input[readonly], [dir="ltr"], [style*="monospace"], strong, b, span, div, p');
                for (var kc = 0; kc < keyContainers.length; kc++) {
                    var kEl = keyContainers[kc];
                    if (kEl.children && kEl.children.length > 10) continue;
                    var kRaw = ((kEl.value || kEl.innerText || kEl.textContent || '') + '')
                        .replace(/[\u200B-\u200D\uFEFF]/g, '')
                        .replace(/[\s\u00A0]+/g, ' ')
                        .trim();
                    if (kRaw.length >= 16 && kRaw.length <= 220) {
                        var grpMatches = kRaw.match(/(?:[A-Z2-7]{4}\s+){3,15}[A-Z2-7]{2,8}/g) || [];
                        for (var gm = 0; gm < grpMatches.length; gm++) {
                            considerCandidate(grpMatches[gm], false);
                        }
                        var solidMatches = kRaw.match(/\b[A-Z2-7]{16,64}\b/g) || [];
                        for (var sm = 0; sm < solidMatches.length; sm++) {
                            considerCandidate(solidMatches[sm], false);
                        }
                    }
                }

                var normalizedBody = bodyText.replace(/[\u200B-\u200D\uFEFF]/g, '').replace(/[\s\u00A0]+/g, ' ');
                var upperGroups = normalizedBody.match(/(?:[A-Z2-7]{4}\s+){3,15}[A-Z2-7]{2,8}/g) || [];
                for (var ug = 0; ug < upperGroups.length; ug++) {
                    considerCandidate(upperGroups[ug], false);
                }
                var solidTokens = normalizedBody.match(/\b[A-Za-z2-7]{16,64}\b/g) || [];
                for (var stIdx = 0; stIdx < solidTokens.length; stIdx++) {
                    var tok = solidTokens[stIdx];
                    if (/[2-7]/.test(tok) && /[A-Z]/.test(tok) && !/[a-z]{3,}/.test(tok)) {
                        considerCandidate(tok, false);
                    }
                }

                if (bestKeyRaw) {
                    bridge.reportTwoFactorSecret(bestKeyRaw);
                }

                var effectiveSecret = bestKeyRaw ? normalizeSecretCandidate(bestKeyRaw) : '$safeSecret';
                var hasSecretNow = effectiveSecret.length >= 16;
                var codeWasSubmitted = $codeSubmittedBool;
                var doneWasClicked = $doneClickedBool;
                var isOnBanner = /(two-factor authentication is on|2fa is on|you['’]ve turned on two-factor|authentication app.*is on|recovery codes|backup codes)/i.test(bodyLower);

                // 1. If Done was ALREADY clicked -> wait for Done button to disappear / navigate, then finalize!
                var doneBtn = findButtonByRegex(/^(done|finish|সম্পন্ন)$/i, 30, true) ||
                    (isOnBanner ? findButtonByRegex(/^(ok|got it|close|ঠিক আছে)$/i, 24, true) : null);

                if (doneWasClicked) {
                    if (!doneBtn || ${elapsedSinceDone} >= 1600) {
                        bridge.reportTwoFaStage('twofa_done', '2fa arlady created');
                        return;
                    }
                    if (${elapsedSinceDone} >= 1000 && canAttemptAction('twofa_done_clicked', 1100)) {
                        tapElement('twofa_done_clicked', 'Setting up 2FA...', doneBtn, false);
                    }
                    return;
                }

                // 2. Completion screen after 6-digit code submit -> MUST click Done button before saving key & marking created!
                if (codeWasSubmitted || (hasSecretNow && isOnBanner)) {
                    if (doneBtn && (isOnBanner || ${elapsedSinceCode} >= 500)) {
                        if (canAttemptAction('twofa_done_clicked', 1200)) {
                            tapElement('twofa_done_clicked', 'Setting up 2FA...', doneBtn, false);
                        }
                        return;
                    }
                    if (isOnBanner && !doneBtn) {
                        try { window.scrollBy(0, 360); } catch (e) {}
                        return;
                    }
                }

                // Check if 2FA was ALREADY enabled prior to setup (e.g., landed on settings page with "Turn off" / "Manage" / "Your security methods")
                if (!hasSecretNow && !codeWasSubmitted && isOnBanner) {
                    if (doneBtn) {
                        if (canAttemptAction('twofa_done_clicked', 1200)) {
                            tapElement('twofa_done_clicked', 'Setting up 2FA...', doneBtn, false);
                        }
                        return;
                    }
                    if (/turn off|manage|recovery codes|backup codes|change method|additional methods|your security methods/i.test(bodyLower)) {
                        bridge.reportTwoFaStage('twofa_already_created', '2fa arlady created');
                        return;
                    }
                }

                // 3. Password re-auth prompt
                var passInputs = activeRoot.querySelectorAll('input[type="password"]');
                if (!passInputs || passInputs.length === 0) {
                    passInputs = document.querySelectorAll('input[type="password"]');
                }
                for (var pi = 0; pi < passInputs.length; pi++) {
                    var pIn = passInputs[pi];
                    if (!isDisplayedInDom(pIn)) continue;

                    if (/incorrect password|wrong password|password.*incorrect/i.test(bodyLower)) {
                        bridge.reportTwoFaStage('twofa_not_available', 'this account 2fa not available');
                        return;
                    }

                    ensureInViewportAndCenter(pIn);
                    var accPass = '$safePass';
                    if (accPass && pIn.value !== accPass) {
                        setNativeInputValue(pIn, accPass);
                        window._rcPassFilledAt = nowMs;
                        bridge.reportTwoFaStage('twofa_submit_password', 'Setting up 2FA...');
                        return;
                    }

                    var passBtn = findButtonByRegex(/^(continue|submit|confirm|next|log in|verify|চালিয়ে যান|পরবর্তী|জমা দিন)$/i, 45, true);
                    if (!passBtn) {
                        var form = pIn.closest && pIn.closest('form');
                        if (form) {
                            passBtn = form.querySelector('button[type="submit"], input[type="submit"], button, [role="button"]');
                        }
                    }
                    if (!canAttemptAction('twofa_submit_password', 2200)) {
                        return;
                    }
                    if (passBtn && isEnabled(passBtn)) {
                        tapElement('twofa_submit_password', 'Setting up 2FA...', passBtn, false);
                        if ((window._rcActionCounts['twofa_submit_password'] || 0) >= 2) {
                            try {
                                pIn.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                                pIn.dispatchEvent(new KeyboardEvent('keyup', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                                var pf = pIn.closest && pIn.closest('form');
                                if (pf && pf.requestSubmit) pf.requestSubmit();
                            } catch (e) {}
                        }
                        return;
                    } else {
                        if (accPass) setNativeInputValue(pIn, accPass);
                        try {
                            pIn.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                            var pf2 = pIn.closest && pIn.closest('form');
                            if (pf2 && pf2.requestSubmit) pf2.requestSubmit();
                            window.scrollBy(0, 260);
                        } catch (e) {}
                        return;
                    }
                }

                // 4. 6-digit Confirmation Code input (single input OR 6 single-digit inputs)
                var code6 = '$safeCode';
                var singleDigitBoxes = [];
                var codeTextInput = null;
                var allInputs = activeRoot.querySelectorAll('input');
                for (var ii = 0; ii < allInputs.length; ii++) {
                    var inp = allInputs[ii];
                    if (!isDisplayedInDom(inp)) continue;
                    if (inp.closest && inp.closest('header, nav')) continue;
                    var itype = (inp.getAttribute('type') || 'text').toLowerCase();
                    if (itype === 'password' || itype === 'hidden' || itype === 'radio' || itype === 'checkbox' || itype === 'submit' || itype === 'search') continue;
                    var maxLen = parseInt(inp.getAttribute('maxlength') || '0', 10);
                    if (maxLen === 1) {
                        singleDigitBoxes.push(inp);
                        continue;
                    }
                    var hint = ((inp.getAttribute('placeholder') || '') + ' ' + (inp.getAttribute('aria-label') || '') + ' ' + (inp.getAttribute('name') || '') + ' ' + (inp.getAttribute('inputmode') || '')).toLowerCase();
                    if (/search/.test(hint)) continue;
                    if (/code|otp|digit|confirm|verify|token|auth|numeric|pin/.test(hint) || maxLen === 6 || itype === 'tel' || itype === 'number' ||
                        /enter.*code|type.*code|6-digit|six-digit|confirmation code|login code|verification code|authenticator/i.test(bodyLower)) {
                        codeTextInput = inp;
                        break;
                    }
                }

                if ((codeTextInput || singleDigitBoxes.length >= 6) && code6.length === 6) {
                    var codeRejected = /(code doesn['’]t work|doesn['’]t match|invalid code|incorrect code|try a new one|check that it['’]s correct)/i.test(bodyLower);
                    if (codeRejected && codeWasSubmitted && code6 === '$safeFilledCode') {
                        bridge.reportTwoFaStage('twofa_step', 'Setting up 2FA...');
                        return;
                    }
                    if (${secondsRemaining} <= 3) {
                        bridge.reportTwoFaStage('twofa_step', 'Setting up 2FA...');
                        return;
                    }
                    var changed = false;
                    if (singleDigitBoxes.length >= 6) {
                        for (var d = 0; d < 6; d++) {
                            if (singleDigitBoxes[d].value !== code6.charAt(d)) {
                                ensureInViewportAndCenter(singleDigitBoxes[d]);
                                setNativeInputValue(singleDigitBoxes[d], code6.charAt(d));
                                changed = true;
                            }
                        }
                    } else if (codeTextInput && codeTextInput.value !== code6) {
                        ensureInViewportAndCenter(codeTextInput);
                        setNativeInputValue(codeTextInput, code6);
                        changed = true;
                    }
                    if (changed) {
                        window._rcCodeFilledAt = nowMs;
                        bridge.reportTwoFaStage('code_filled', 'Setting up 2FA...');
                        return;
                    }
                    if (${elapsedSinceFill} < 0 || ${elapsedSinceFill} >= 250) {
                        var verifyBtn = findButtonByRegex(/^(next|continue|submit|confirm|verify|turn on|save|পরবর্তী|জমা দিন)$/i, 45, true);
                        if (verifyBtn && canAttemptAction('code_submitted', 2200)) {
                            tapElement('code_submitted', 'Setting up 2FA...', verifyBtn, false);
                            return;
                        }
                        if (!verifyBtn && codeTextInput && ${elapsedSinceFill} >= 1200) {
                            setNativeInputValue(codeTextInput, code6);
                        }
                    }
                    return;
                }

                // 5. Secret key / QR visible without code input yet (OR post-code intermediate screen) -> click Enter code / Continue / Next FIRST!
                if (hasSecretNow) {
                    var postCodeRegex = codeWasSubmitted
                        ? /^(continue|next|confirm|next step|skip|not now|save|continue »|পরবর্তী|চালিয়ে যান)$/i
                        : /^(enter code|continue|next|confirm|next step|proceed|continue »|কোড দিন|পরবর্তী|চালিয়ে যান)$/i;
                    var nextKeyBtn = findButtonByRegex(postCodeRegex, 60, true);
                    if (nextKeyBtn) {
                        if (canAttemptAction('twofa_next_from_key', 1400)) {
                            tapElement(
                                'twofa_next_from_key',
                                'Setting up 2FA...',
                                nextKeyBtn,
                                false
                            );
                        }
                        return;
                    }
                } else if (/scan.*qr|qr code/i.test(bodyLower)) {
                    var revealKeyBtn = findButtonByRegex(/^(can['’]?t scan|show key|view key|setup key|enter.*key|trouble scanning)/i, 80, true);
                    if (revealKeyBtn && canAttemptAction('twofa_reveal_key', 1500)) {
                        tapElement('twofa_step', 'Setting up 2FA...', revealKeyBtn, false);
                        return;
                    }
                }

                // Check true roadblocks ONLY when we are not on an auth-app / code / secret screen
                var hasAuthAppText = /authentication app|authenticator app|third-party app/i.test(bodyLower);
                if (!hasSecretNow && !hasAuthAppText && !codeTextInput && singleDigitBoxes.length < 6) {
                    if (/daily limit|rate limit|reached.*limit|too many requests|too many attempts|try again later|slow down|লিমিট/i.test(bodyLower) ||
                        /sent.*whatsapp|via whatsapp|whatsapp code|enter.*code.*sent.*sms|confirm your identity|we sent you a code|can't send|unable to send|couldn't send|page isn't available|content isn't available/i.test(bodyLower)) {
                        bridge.reportTwoFaStage('twofa_not_available', 'this account 2fa not available');
                        return;
                    }
                }

                // 6. Select "Authentication app" option ONLY when not already on QR/Secret key screen
                if (!hasSecretNow) {
                    var radios = activeRoot.querySelectorAll('input[type="radio"], [role="radio"]');
                    var radioNeedsClick = null;
                    var radioAlreadyChecked = false;
                    for (var r = 0; r < radios.length; r++) {
                        var rad = radios[r];
                        var rowContainer = (rad.closest && rad.closest('label, li, [role="radio"], [role="button"]')) || null;
                        if (!rowContainer) {
                            var pWalk = rad.parentElement;
                            for (var pw = 0; pw < 6 && pWalk; pw++) {
                                var pTxt = (pWalk.innerText || '').trim();
                                if (pTxt.length >= 6 && pTxt.length <= 280) {
                                    rowContainer = pWalk;
                                    if (/authentication app|authenticator|third-party/i.test(pTxt)) break;
                                }
                                pWalk = pWalk.parentElement;
                            }
                        }
                        var rowText = ((rowContainer && rowContainer.innerText) || getLabel(rad) || '').toLowerCase();
                        if (/authentication app|authenticator|third-party/.test(rowText) && !(/text message|sms/.test(rowText))) {
                            var isChecked = !!rad.checked || (rad.getAttribute && rad.getAttribute('aria-checked') === 'true');
                            if (isChecked) {
                                radioAlreadyChecked = true;
                            } else {
                                var clickEl = isDisplayedInDom(rad) ? rad : (rowContainer && isDisplayedInDom(rowContainer) ? rowContainer : null);
                                if (clickEl) radioNeedsClick = clickEl;
                            }
                            break;
                        }
                    }

                    if (radioNeedsClick) {
                        if (canAttemptAction('twofa_select_auth_app', 1500)) {
                            tapElement('twofa_select_auth_app', 'Setting up 2FA...', radioNeedsClick, true);
                        }
                        return;
                    }

                    if (!radioAlreadyChecked) {
                        var authOptionBtn = findButtonByRegex(/^(use\s+)?(an\s+)?(authentication app|authenticator app|third-party app)/i, 180, true);
                        if (authOptionBtn && canAttemptAction('twofa_select_auth_app', 1500)) {
                            tapElement('twofa_select_auth_app', 'Setting up 2FA...', authOptionBtn, false);
                            return;
                        }
                    }
                }

                // 7. Accounts selection list
                var isAccountsCenterList = (lowerHref.indexOf('${com.example.core.SecurityVault.ACCOUNTS_CENTER_KEYWORD}') !== -1 || lowerHref.indexOf('two_factor') !== -1) &&
                    !hasSecretNow && !hasAuthAppText && !isOnBanner;
                if (isAccountsCenterList || /choose an account|who is this for|select an account|add extra security/i.test(bodyLower)) {
                    var fbAccCandidates = getInteractiveElements(activeRoot);
                    for (var ai = 0; ai < fbAccCandidates.length; ai++) {
                        var accEl = fbAccCandidates[ai];
                        if (!isDisplayedInDom(accEl) || !isEnabled(accEl)) continue;
                        if (accEl.closest && accEl.closest('header, nav')) continue;
                        var accRect = accEl.getBoundingClientRect();
                        if (accRect.width < 120 || accRect.height < 40) continue;
                        var accLbl = getLabel(accEl);
                        if (/facebook/i.test(accLbl) && !/accounts center|meta|privacy|help/i.test(accLbl) && accLbl.length <= 140) {
                            if (canAttemptAction('twofa_select_account', 1500)) {
                                tapElement('twofa_select_account', 'Setting up 2FA...', accEl, false);
                            }
                            return;
                        }
                    }
                    // Fallback if Accounts Center renders the account row as a clickable div without role="button"
                    var accDivs = activeRoot.querySelectorAll('div');
                    for (var ad = 0; ad < accDivs.length; ad++) {
                        var adEl = accDivs[ad];
                        if (!isDisplayedInDom(adEl)) continue;
                        if (adEl.closest && adEl.closest('header, nav')) continue;
                        var adr = adEl.getBoundingClientRect();
                        if (adr.width < 160 || adr.height < 44 || adr.height > 140) continue;
                        var adLbl = getLabel(adEl);
                        if (/\bfacebook\b/i.test(adLbl) && !/accounts center|two-factor|add extra security|privacy|help/i.test(adLbl) && adLbl.length <= 120) {
                            if (canAttemptAction('twofa_select_account', 1500)) {
                                tapElement('twofa_select_account', 'Setting up 2FA...', adEl, false);
                            }
                            return;
                        }
                    }
                }

                // 8. Generic intro / step button (Get started / Turn on / Set up / Next / Continue)
                var stepBtn = findButtonByRegex(/^(get started|turn on|turn on two-factor authentication|set up|next|continue|confirm|next step|continue »|শুরু করুন|পরবর্তী|চালিয়ে যান)$/i, 60, true);
                if (stepBtn) {
                    if (canAttemptAction('twofa_advance', 1500)) {
                        tapElement('twofa_advance', 'Setting up 2FA...', stepBtn, false);
                    }
                    return;
                }

                // 9. Nothing matched yet -> scroll down to reveal buttons below the fold
                try { window.scrollBy(0, 280); } catch (e) {}
            } catch (e) {}
        })();
    """.trimIndent()
}
