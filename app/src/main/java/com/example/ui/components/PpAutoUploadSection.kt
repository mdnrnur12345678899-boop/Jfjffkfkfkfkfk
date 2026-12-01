package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Face3
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.example.core.PpCategory
import com.example.core.PreparedPpPhoto

internal enum class AutoPpPhase {
    LOADING_PHOTO,
    SELECTING_ON_PROFILE,
    UPLOADING_PHOTO,
    DONE,
    ERROR
}

internal data class AutoPpUploadState(
    val category: PpCategory,
    val photo: PreparedPpPhoto? = null,
    val phase: AutoPpPhase = AutoPpPhase.LOADING_PHOTO,
    val statusText: String = "",
    val startedAtMs: Long = System.currentTimeMillis(),
    val fileInjectedAtMs: Long = 0L,
    val saveClickedAtMs: Long = 0L,
    val profileTriggerAttempts: Int = 0,
    val menuOptionClicked: Boolean = false,
    val submissionCount: Int = 0,
    val wizardSkipCount: Int = 0,
    val fallbackProfileTried: Boolean = false,
    val editProfileTried: Boolean = false,
    val editProfileTriedAtMs: Long = 0L,
    val fallbackProfileTriedAtMs: Long = 0L
)

@Composable
internal fun PpAutoCategoryBar(
    uploadState: AutoPpUploadState?,
    onSelectCategory: (PpCategory) -> Unit
) {
    val isBusy = uploadState != null && (
        uploadState.phase == AutoPpPhase.LOADING_PHOTO ||
            uploadState.phase == AutoPpPhase.SELECTING_ON_PROFILE ||
            uploadState.phase == AutoPpPhase.UPLOADING_PHOTO
        )

    var showCategoryPopup by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auto Upload PP (1,000 Photos / Category)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = { showCategoryPopup = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("open_pp_category_popup")
                ) {
                    Text("Select PP Category", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }

            if (showCategoryPopup) {
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { showCategoryPopup = false }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(16.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Choose Profile Picture Category",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PpCategoryButton(
                                    category = PpCategory.MALE,
                                    icon = Icons.Filled.Face,
                                    accentColor = Color(0xFF2563EB),
                                    isSelected = uploadState?.category == PpCategory.MALE,
                                    enabled = true,
                                    testTag = "popup_pp_male",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        showCategoryPopup = false
                                        onSelectCategory(PpCategory.MALE)
                                    }
                                )
                                PpCategoryButton(
                                    category = PpCategory.FEMALE,
                                    icon = Icons.Filled.Face3,
                                    accentColor = Color(0xFFDB2777),
                                    isSelected = uploadState?.category == PpCategory.FEMALE,
                                    enabled = true,
                                    testTag = "popup_pp_female",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        showCategoryPopup = false
                                        onSelectCategory(PpCategory.FEMALE)
                                    }
                                )
                                PpCategoryButton(
                                    category = PpCategory.NATURE,
                                    icon = Icons.Filled.Landscape,
                                    accentColor = Color(0xFF059669),
                                    isSelected = uploadState?.category == PpCategory.NATURE,
                                    enabled = true,
                                    testTag = "popup_pp_nature",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        showCategoryPopup = false
                                        onSelectCategory(PpCategory.NATURE)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (uploadState != null) {
                PpAutoUploadStatusStrip(uploadState = uploadState)
            }
        }
    }
}

@Composable
private fun PpCategoryButton(
    category: PpCategory,
    icon: ImageVector,
    accentColor: Color,
    isSelected: Boolean,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) accentColor else accentColor.copy(alpha = 0.88f),
            contentColor = Color.White,
            disabledContainerColor = accentColor.copy(alpha = if (isSelected) 0.72f else 0.40f),
            disabledContentColor = Color.White.copy(alpha = 0.9f)
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = category.label,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PpAutoUploadStatusStrip(uploadState: AutoPpUploadState) {
    val previewBitmap = remember(uploadState.photo?.file?.absolutePath) {
        uploadState.photo?.file?.let { file ->
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        }
    }

    val containerColor = when (uploadState.phase) {
        AutoPpPhase.DONE -> Color(0xFF10B981).copy(alpha = 0.14f)
        AutoPpPhase.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "${uploadState.category.label} preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                )
            } else {
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                val photoInfo = uploadState.photo
                Text(
                    text = if (photoInfo != null) {
                        "${uploadState.category.label} #${photoInfo.slotNumber}/${photoInfo.totalPoolSize} • ${photoInfo.sourceLabel}"
                    } else {
                        "Preparing ${uploadState.category.label} photo..."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uploadState.statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (uploadState.phase) {
                AutoPpPhase.DONE -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Uploaded",
                    tint = Color(0xFF059669),
                    modifier = Modifier.size(20.dp)
                )
                AutoPpPhase.ERROR -> Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Upload Error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                else -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            }
        }
    }
}

internal fun buildPpAutoUploadJs(
    photo: PreparedPpPhoto,
    state: AutoPpUploadState,
    nowMs: Long,
    includePhotoPayload: Boolean = true
): String {
    val slotKey = "${photo.category.name}_${photo.slotNumber}"
    val escapedBase64 = if (includePhotoPayload) {
        photo.base64Jpeg
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "")
            .replace("\r", "")
    } else {
        ""
    }
    val elapsedSinceFile = if (state.fileInjectedAtMs > 0L) (nowMs - state.fileInjectedAtMs) else -1L
    val elapsedSinceSave = if (state.saveClickedAtMs > 0L) (nowMs - state.saveClickedAtMs) else -1L
    val elapsedSinceEdit = if (state.editProfileTriedAtMs > 0L) (nowMs - state.editProfileTriedAtMs) else -1L
    val hasFile = state.fileInjectedAtMs > 0L
    val attempts = state.profileTriggerAttempts
    val wizardSkips = state.wizardSkipCount
    val fallbackTried = state.fallbackProfileTried
    val editTried = state.editProfileTried
    val elapsedSinceStart = nowMs - state.startedAtMs

    return """
        (function() {
            try {
                var bridge = window.RchubAccountToolBridge;
                if (!bridge) return;
                if (document.readyState === 'loading') return;

                try {
                    if (!document.getElementById('rc-hide-tap-style') && document.head) {
                        var st = document.createElement('style');
                        st.id = 'rc-hide-tap-style';
                        st.textContent = '*, *::before, *::after { -webkit-tap-highlight-color: transparent !important; outline: none !important; }';
                        document.head.appendChild(st);
                    }
                } catch (e) {}

                ${if (includePhotoPayload) "window._rcPpPhotoB64 = '$escapedBase64'; window._rcPpSlot = '$slotKey';" else ""}

                var href = (window.location && window.location.href) ? window.location.href : '';
                var lowerHref = href.toLowerCase();
                var vw = window.innerWidth || document.documentElement.clientWidth || 360;
                var vh = window.innerHeight || document.documentElement.clientHeight || 640;

                if (lowerHref.indexOf('/checkpoint') !== -1 || lowerHref.indexOf('/login') !== -1) {
                    bridge.reportPpStage('checkpoint_error', 'please menual pp and 2fa this account has problem 🥲');
                    return;
                }

                var isMbasic = lowerHref.indexOf('mbasic.facebook.com') !== -1;
                var isMbasicPpPage = isMbasic && (
                    lowerHref.indexOf('profile_picture') !== -1 ||
                    lowerHref.indexOf('pic_upload') !== -1 ||
                    lowerHref.indexOf('edit_profile_picture') !== -1
                );

                var bodyTextFull = ((document.body && document.body.innerText) || '');
                if (bodyTextFull.replace(/\s+/g, '').length < 4) return;

                if (isMbasic && /browser.*not supported|use.*mobile site|switch to m\.facebook|update your browser/i.test(bodyTextFull)) {
                    bridge.reportPpStage('fallback_mfb_profile', 'Uploading PP...');
                    return;
                }

                if (/enter.*code.*sent|sent via sms|we sent you a code|confirm your identity/i.test(bodyTextFull)) {
                    if (/whatsapp|হোয়াটসঅ্যাপ|limit|লিমিট|unavailable|not available/i.test(bodyTextFull)) {
                        bridge.reportPpStage('pp_not_available', 'this account 2fa not available');
                        return;
                    }
                    bridge.reportPpStage('pp_problem', 'please menual pp and 2fa this account has problem 🥲');
                    return;
                }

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

                function isVisible(el) {
                    if (!el || !el.getBoundingClientRect) return false;
                    if (el.closest && el.closest('[aria-hidden="true"]')) return false;
                    var st = window.getComputedStyle(el);
                    if (!st || st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') <= 0.05) {
                        return false;
                    }
                    if (el.disabled || (el.getAttribute && el.getAttribute('aria-disabled') === 'true')) return false;
                    var rect = el.getBoundingClientRect();
                    if (rect.width < 6 || rect.height < 6) return false;
                    return true;
                }

                function resolveActionTarget(el) {
                    if (!el) return el;
                    try {
                        var closest = el.closest && el.closest('button, [role="button"], a, [role="menuitem"], [role="link"], [tabindex="0"], label');
                        if (closest && isVisible(closest)) return closest;
                    } catch (e) {}
                    return el;
                }

                function getRectCenter(el) {
                    var target = resolveActionTarget(el);
                    try {
                        var r0 = target.getBoundingClientRect();
                        if (r0.top < 12 || r0.bottom > vh - 12 || r0.left < 0 || r0.right > vw) {
                            target.scrollIntoView({ behavior: 'instant', block: 'center', inline: 'center' });
                        }
                    } catch (e) {}
                    var r = target.getBoundingClientRect();
                    var vv = window.visualViewport;
                    var vpW = (vv && vv.width) ? vv.width : vw;
                    var vpH = (vv && vv.height) ? vv.height : vh;
                    var vpOffX = (vv && vv.offsetLeft) ? vv.offsetLeft : 0;
                    var vpOffY = (vv && vv.offsetTop) ? vv.offsetTop : 0;

                    var px = r.left + r.width * 0.5;
                    var py = r.top + r.height * 0.5;
                    try {
                        var hit = document.elementFromPoint(px, py);
                        if (hit && hit !== target && !target.contains(hit) && !(hit.contains && hit.contains(target))) {
                            target.scrollIntoView({ behavior: 'instant', block: 'center', inline: 'center' });
                            r = target.getBoundingClientRect();
                            px = r.left + r.width * 0.5;
                            py = r.top + r.height * 0.5;
                        }
                    } catch (e) {}

                    return {
                        x: Math.max(0.03, Math.min(0.97, (px - vpOffX) / vpW)),
                        y: Math.max(0.03, Math.min(0.97, (py - vpOffY) / vpH)),
                        px: px,
                        py: py,
                        rect: r,
                        target: target
                    };
                }

                function dispatchSyntheticClick(el) {
                    var target = resolveActionTarget(el);
                    try {
                        var r = target.getBoundingClientRect();
                        var cx = r.left + r.width * 0.5;
                        var cy = r.top + r.height * 0.5;
                        if (window.PointerEvent) {
                            target.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                            target.dispatchEvent(new PointerEvent('pointerup', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        }
                        target.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        target.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        if (typeof target.click === 'function') {
                            target.click();
                        } else {
                            target.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true, clientX: cx, clientY: cy }));
                        }
                    } catch (e) {
                        try {
                            if (typeof target.click === 'function') target.click();
                        } catch (e2) {}
                    }
                }

                window._rcPpActionTimes = window._rcPpActionTimes || {};
                window._rcPpActionCounts = window._rcPpActionCounts || {};
                var ppNowMs = Date.now();

                function canAttemptPp(stage, minMs) {
                    var last = window._rcPpActionTimes[stage] || 0;
                    if (ppNowMs - last < minMs) return false;
                    window._rcPpActionTimes[stage] = ppNowMs;
                    window._rcPpActionCounts[stage] = (window._rcPpActionCounts[stage] || 0) + 1;
                    return true;
                }

                function tapPpElement(stage, detail, el) {
                    var sc = getRectCenter(el);
                    var target = sc.target || el;
                    var attempt = window._rcPpActionCounts[stage] || 1;
                    if (attempt >= 2 || stage === 'wizard_step_clicked') {
                        dispatchSyntheticClick(target);
                    }
                    try {
                        var hit = document.elementFromPoint(sc.px, sc.py);
                        if (hit && hit !== target && !target.contains(hit) && !(hit.contains && hit.contains(target))) {
                            dispatchSyntheticClick(target);
                        }
                    } catch (e) {}
                    bridge.requestNativeTap(stage, detail, sc.x, sc.y);
                }

                function getElLabel(el) {
                    return (
                        (el.getAttribute && (el.getAttribute('aria-label') || el.getAttribute('alt') || el.getAttribute('title'))) || ''
                    ) + ' ' + ((el.innerText || el.value || '') + '');
                }

                function getInteractiveElements(root) {
                    var r = root || activeRoot || document;
                    return r.querySelectorAll('button, input[type="submit"], a, [role="button"], [role="menuitem"], [role="link"], [tabindex="0"], [aria-label]');
                }

                function findClickableByRegex(regex, maxLen, excludeNav) {
                    var limit = maxLen || 60;
                    var roots = (activeRoot && activeRoot !== document) ? [activeRoot, document] : [document];
                    for (var ri = 0; ri < roots.length; ri++) {
                        var root = roots[ri];
                        var els = getInteractiveElements(root);
                        var best = null;
                        var bestArea = 999999999;
                        for (var i = 0; i < els.length; i++) {
                            var el = els[i];
                            if (!isVisible(el)) continue;
                            if (excludeNav && el.closest && el.closest('header, nav')) continue;
                            var txt = ((el.innerText || el.value || el.getAttribute('aria-label') || '') + '').replace(/\s+/g, ' ').trim();
                            if (!txt || txt.length > limit) continue;
                            if (regex.test(txt)) {
                                var r = el.getBoundingClientRect();
                                var area = r.width * r.height;
                                if (area < bestArea) {
                                    bestArea = area;
                                    best = el;
                                }
                            }
                        }
                        if (!best) {
                            var divs = root.querySelectorAll('div, span');
                            for (var j = 0; j < divs.length; j++) {
                                var d = divs[j];
                                if (!isVisible(d)) continue;
                                if (excludeNav && d.closest && d.closest('header, nav')) continue;
                                if (d.children && d.children.length > 3) continue;
                                var dt = ((d.innerText || d.getAttribute('aria-label') || '') + '').replace(/\s+/g, ' ').trim();
                                if (!dt || dt.length > limit) continue;
                                if (regex.test(dt)) {
                                    var dr = d.getBoundingClientRect();
                                    var da = dr.width * dr.height;
                                    if (dr.height >= 24 && dr.width >= 40 && da < bestArea) {
                                        bestArea = da;
                                        best = d;
                                    }
                                }
                            }
                        }
                        if (best) return best;
                    }
                    return null;
                }

                function isProfilePictureFileInput(input) {
                    if (!input) return false;
                    var acceptAttr = (input.getAttribute('accept') || '').toLowerCase();
                    if (acceptAttr && acceptAttr.indexOf('image') === -1 && acceptAttr !== '*/*' && acceptAttr.indexOf('jpg') === -1 && acceptAttr.indexOf('png') === -1) {
                        return false;
                    }
                    var formOrBox = (input.closest && input.closest('[role="dialog"], form, [data-pagelet]')) || input.parentElement;
                    var ctxText = ((formOrBox && (formOrBox.innerText || '')) || '').slice(0, 600).toLowerCase();
                    var attrs = (
                        (input.getAttribute('name') || '') + ' ' +
                        (input.getAttribute('id') || '') + ' ' +
                        (input.getAttribute('aria-label') || '') + ' ' +
                        ((formOrBox && formOrBox.getAttribute && (formOrBox.getAttribute('action') || formOrBox.getAttribute('aria-label'))) || '')
                    ).toLowerCase();

                    // Never hijack feed post composer or cover photo upload inputs
                    if (/what['’]s on your mind|create post|write something|photo\/video|cover photo|add cover/i.test(ctxText) &&
                        !/profile picture|profile photo|প্রোফাইল ছবি/i.test(ctxText)) {
                        return false;
                    }
                    if (/composer|status|cover/i.test(attrs) && !/profile|avatar/i.test(attrs)) {
                        return false;
                    }

                    if (isMbasicPpPage) return true;
                    if (lowerHref.indexOf('profile_picture') !== -1 || lowerHref.indexOf('pic_upload') !== -1 || lowerHref.indexOf('/profile/edit') !== -1 || lowerHref.indexOf('nux') !== -1 || lowerHref.indexOf('wizard') !== -1) {
                        return true;
                    }
                    if (activeRoot !== document) {
                        var rootTxt = (activeRoot.innerText || '').toLowerCase();
                        if (!/create post|what['’]s on your mind|cover photo/i.test(rootTxt)) {
                            return true;
                        }
                    }
                    if (/profile|avatar|picture|photo|pp|pic/i.test(attrs + ' ' + ctxText)) {
                        return true;
                    }
                    var pageHead = bodyTextFull.slice(0, 800).toLowerCase();
                    if (/add a profile picture|profile picture|profile photo|set up your profile|keep setting up/i.test(pageHead) &&
                        !/what['’]s on your mind|create post|add a cover photo/i.test(pageHead)) {
                        return true;
                    }
                    return false;
                }

                function makeDataTransfer() {
                    var b64 = window._rcPpPhotoB64 || '$escapedBase64';
                    if (!b64) return null;
                    var bin = atob(b64);
                    var len = bin.length;
                    var bytes = new Uint8Array(len);
                    for (var i = 0; i < len; i++) bytes[i] = bin.charCodeAt(i);
                    var file = new File([bytes], 'profile_pic.jpg', { type: 'image/jpeg' });
                    var dt = new DataTransfer();
                    dt.items.add(file);
                    return dt;
                }

                // 0. If mbasic redirected back to profile after submitting, mark done
                if (${if (hasFile) "true" else "false"} && isMbasic && !isMbasicPpPage && lowerHref.indexOf('profile.php') !== -1) {
                    bridge.reportPpStage('upload_done', 'Profile Uploaded');
                    return;
                }

                // 1. After photo is selected, look for Save / Use / Done / Set as profile picture button
                if (${if (hasFile) "true" else "false"}) {
                    var bodyLower = bodyTextFull.toLowerCase();
                    var inPpUploadContext = (activeRoot !== document) ||
                        /profile picture|profile photo|crop|reposition|preview|set as profile|make profile/i.test(bodyLower) ||
                        lowerHref.indexOf('profile_picture') !== -1 ||
                        lowerHref.indexOf('/profile/edit') !== -1;

                    if (${elapsedSinceSave} >= 900 && /(add a cover photo|where do you live|current city|hometown|add.*bio|you're all set|view profile|updated.*profile picture|profile picture.*updated|friends may know|people you may know)/i.test(bodyLower)) {
                        bridge.reportPpStage('upload_done', 'Profile Uploaded');
                        return;
                    }

                    // Search body first, then ALSO search header/nav because mobile FB places Save/Use/Done in the top header bar!
                    var strictSaveRegex = /^(save|save changes|save & continue|save and continue|use|use photo|use this photo|set as profile picture|make profile picture|done|update|upload|confirm|apply|next|continue|keep|submit|finish|সংরক্ষণ|সংরক্ষণ করুন|সেভ করুন|আপলোড)$/i;
                    var saveTarget = findClickableByRegex(strictSaveRegex, 45, true) || findClickableByRegex(strictSaveRegex, 45, false);
                    if (!saveTarget && inPpUploadContext) {
                        var postSaveRegex = /^(post|save photo|save picture)$/i;
                        saveTarget = findClickableByRegex(postSaveRegex, 45, true) || findClickableByRegex(postSaveRegex, 45, false);
                    }
                    if (saveTarget) {
                        var stTxt = ((saveTarget.innerText || saveTarget.value || saveTarget.getAttribute('aria-label') || '') + '').trim();
                        if (!/cancel|discard|close|back|saved|skip|get started/i.test(stTxt)) {
                            if (canAttemptPp('save_clicked', 850)) {
                                tapPpElement('save_clicked', 'Uploading PP...', saveTarget);
                            }
                            return;
                        }
                    }

                    var stillUploading = /uploading|saving|processing|please wait/.test(bodyLower);
                    var hasVisibleInput = false;
                    var fileInputsNow = document.querySelectorAll('input[type="file"]');
                    var matchingInputNow = null;
                    for (var fi = 0; fi < fileInputsNow.length; fi++) {
                        if (isProfilePictureFileInput(fileInputsNow[fi])) {
                            matchingInputNow = fileInputsNow[fi];
                            if (isVisible(fileInputsNow[fi])) {
                                hasVisibleInput = true;
                            }
                        }
                    }

                    // If Save never appeared after 2.2s and upload button / file input is still sitting here,
                    // trigger native WebChromeClient.onShowFileChooser by tapping the upload button or file input!
                    if (${elapsedSinceSave} < 0 && ${elapsedSinceFile} >= 2200 && !stillUploading) {
                        var retryUploadBtn = findClickableByRegex(/^(upload photo|upload a photo|choose photo|select photo|add photo|add picture|add a photo|choose from library|upload)$/i, 45, true);
                        if (retryUploadBtn && canAttemptPp('reopen_file_chooser', 1400)) {
                            for (var rfi = 0; rfi < fileInputsNow.length; rfi++) {
                                delete fileInputsNow[rfi].dataset.rcSlot;
                            }
                            tapPpElement('reopen_file_chooser', 'Uploading PP...', retryUploadBtn);
                            return;
                        }
                        if (matchingInputNow && isVisible(matchingInputNow) && canAttemptPp('reopen_file_chooser', 1400)) {
                            delete matchingInputNow.dataset.rcSlot;
                            tapPpElement('reopen_file_chooser', 'Uploading PP...', matchingInputNow);
                            return;
                        }
                    }

                    // Complete ONLY after Save was clicked and dialog/spinner cleared
                    if (${elapsedSinceSave} >= 1400 && !stillUploading && !hasVisibleInput) {
                        bridge.reportPpStage('upload_done', 'Profile Uploaded');
                        return;
                    }
                    return;
                }

                // 1.5 Dismiss non-PP interstitials (Save login / App upsell / Cookie banner) when blocking the main screen
                if (activeRoot !== document) {
                    var dlgTxt = (activeRoot.innerText || '').toLowerCase();
                    if (/save your login|turn on notifications|open.*app|get the facebook app|cookies/i.test(dlgTxt) &&
                        !/profile picture|profile photo|upload|choose photo/i.test(dlgTxt)) {
                        var dismissBtn = findClickableByRegex(/^(not now|maybe later|continue in browser|decline optional cookies|only allow essential cookies|close)$/i, 45, false);
                        if (dismissBtn && canAttemptPp('dismiss_interstitial', 1300)) {
                            tapPpElement('profile_trigger_clicked', 'Uploading PP...', dismissBtn);
                            return;
                        }
                    }
                } else if (/save your login info|get the facebook app|use the app/i.test(bodyTextFull.slice(0, 400))) {
                    var inlineDismiss = findClickableByRegex(/^(not now|maybe later|continue in browser|continue on mobile)$/i, 45, true);
                    if (inlineDismiss && canAttemptPp('dismiss_interstitial', 1300)) {
                        tapPpElement('profile_trigger_clicked', 'Uploading PP...', inlineDismiss);
                        return;
                    }
                }

                // 2. Inject image file directly whenever a Profile Picture image file input exists in DOM
                var fileInputs = document.querySelectorAll('input[type="file"]');
                for (var fIdx = 0; fIdx < fileInputs.length; fIdx++) {
                    var input = fileInputs[fIdx];
                    if (!isProfilePictureFileInput(input)) continue;
                    if (input.dataset.rcSlot !== '$slotKey') {
                        var dt = makeDataTransfer();
                        if (!dt) {
                            bridge.reportPpStage('need_photo_payload', 'Uploading PP...');
                            return;
                        }
                        try {
                            input.files = dt.files;
                        } catch (e) {}
                        input.dataset.rcSlot = '$slotKey';
                        try {
                            if (input._valueTracker && typeof input._valueTracker.setValue === 'function') {
                                input._valueTracker.setValue('');
                            }
                        } catch (e) {}
                        try {
                            input.dispatchEvent(new Event('input', { bubbles: true }));
                            input.dispatchEvent(new Event('change', { bubbles: true }));
                        } catch (e) {}
                        bridge.reportPpStage('file_injected', 'Uploading PP...');
                        var form = input.form || (input.closest && input.closest('form'));
                        if (form && isMbasic) {
                            var sub = form.querySelector('input[type="submit"], button[type="submit"]');
                            if (sub && isVisible(sub)) {
                                tapPpElement('save_clicked', 'Uploading PP...', sub);
                            } else {
                                setTimeout(function() { try { form.submit(); } catch (e) {} }, 250);
                                bridge.reportPpStage('save_clicked', 'Uploading PP...');
                            }
                        }
                        return;
                    }
                }

                // 3. Look for Profile Picture sheet/menu/wizard upload option (NEVER cover/story/avatar)
                var menuRegex = /(select profile picture|choose profile picture|choose new profile picture|update profile picture|upload.*photo|upload.*picture|upload a photo|upload a picture|add profile picture|add a profile picture|add picture|add a picture|add a photo|add photo|choose from library|choose from gallery|photo library|gallery|choose photo|choose picture|select photo|select picture|take or select photo|take or upload|change profile picture|new profile picture|প্রোফাইল ছবি|ছবি আপলোড)/i;
                var menuReject = /(view profile|see profile|guard|create avatar|add frame|cover|story|skip)/i;
                var rootsForMenu = (activeRoot && activeRoot !== document) ? [activeRoot, document] : [document];
                var bestMenuEl = null;
                var bestMenuArea = 999999999;

                for (var rm = 0; rm < rootsForMenu.length && !bestMenuEl; rm++) {
                    var menuEls = getInteractiveElements(rootsForMenu[rm]);
                    for (var m = 0; m < menuEls.length; m++) {
                        var mel = menuEls[m];
                        if (!isVisible(mel)) continue;
                        if (mel.closest && mel.closest('header, nav')) continue;
                        var mText = getElLabel(mel).trim();
                        if (!mText || mText.length > 75) continue;
                        if (menuReject.test(mText)) continue;
                        if (menuRegex.test(mText)) {
                            var mr = mel.getBoundingClientRect();
                            var area = mr.width * mr.height;
                            if (area < bestMenuArea && area > 220) {
                                bestMenuArea = area;
                                bestMenuEl = mel;
                            }
                        }
                    }
                    if (!bestMenuEl) {
                        var menuDivs = rootsForMenu[rm].querySelectorAll('div, span, label');
                        for (var md = 0; md < menuDivs.length; md++) {
                            var mdEl = menuDivs[md];
                            if (!isVisible(mdEl)) continue;
                            if (mdEl.closest && mdEl.closest('header, nav')) continue;
                            if (mdEl.children && mdEl.children.length > 3) continue;
                            var mdTxt = getElLabel(mdEl).trim();
                            if (!mdTxt || mdTxt.length > 70) continue;
                            if (menuReject.test(mdTxt)) continue;
                            if (menuRegex.test(mdTxt)) {
                                var mdr = mdEl.getBoundingClientRect();
                                var mda = mdr.width * mdr.height;
                                if (mdr.height >= 24 && mdr.width >= 50 && mda < bestMenuArea) {
                                    bestMenuArea = mda;
                                    bestMenuEl = mdEl;
                                }
                            }
                        }
                    }
                }
                if (bestMenuEl) {
                    if (canAttemptPp('menu_option_clicked', 800)) {
                        tapPpElement('menu_option_clicked', 'Uploading PP...', bestMenuEl);
                    }
                    return;
                }

                // 3.1 Immediate "Get started" onboarding button detection (runs BEFORE profile/avatar guessing!)
                var getStartedBtn = findClickableByRegex(/^(get started|শুরু করুন)$/i, 35, true) ||
                    findClickableByRegex(/^(get started|শুরু করুন)$/i, 35, false);
                if (getStartedBtn && ${wizardSkips} < 6) {
                    if (canAttemptPp('wizard_step_clicked', 800)) {
                        tapPpElement('wizard_step_clicked', 'Uploading PP...', getStartedBtn);
                    }
                    return;
                }

                // 3.2 Edit Profile page OR "Add a profile picture" card: pick the Edit/Add/Upload button NEAREST vertically to "Profile picture" heading!
                var bodyTxt = bodyTextFull;
                var allEls = getInteractiveElements(activeRoot);
                if (/profile picture|profile photo/i.test(bodyTxt)) {
                    var headings = activeRoot.querySelectorAll('h1, h2, h3, [role="heading"], span, div');
                    var ppHeadingRect = null;
                    for (var h = 0; h < headings.length; h++) {
                        var hel = headings[h];
                        if (!isVisible(hel)) continue;
                        var ht = (hel.innerText || '').trim();
                        if (/^(profile picture|add a profile picture|add your profile picture|profile photo|choose a profile picture)$/i.test(ht)) {
                            ppHeadingRect = hel.getBoundingClientRect();
                            break;
                        }
                    }
                    if (ppHeadingRect) {
                        var nearestBtn = null;
                        var nearestDist = 300;
                        var searchPools = [allEls, activeRoot.querySelectorAll('div, span, label')];
                        for (var sp = 0; sp < searchPools.length && !nearestBtn; sp++) {
                            var pool = searchPools[sp];
                            for (var b = 0; b < pool.length; b++) {
                                var bel = pool[b];
                                if (!isVisible(bel)) continue;
                                if (bel.closest && bel.closest('header, nav')) continue;
                                if (sp === 1 && bel.children && bel.children.length > 4) continue;
                                var bt = ((bel.innerText || bel.getAttribute('aria-label') || '') + '').trim();
                                if (/^(add|edit|change|upload|update|select|choose photo|add photo|add picture|get started)$/i.test(bt)) {
                                    var br = bel.getBoundingClientRect();
                                    var dy = Math.abs(br.top - ppHeadingRect.top);
                                    if (dy < nearestDist) {
                                        nearestDist = dy;
                                        nearestBtn = bel;
                                    }
                                }
                            }
                        }
                        if (nearestBtn) {
                            if (canAttemptPp('menu_option_clicked', 800)) {
                                tapPpElement('menu_option_clicked', 'Uploading PP...', nearestBtn);
                            }
                            return;
                        }
                    }
                }

                // 3.5 If on profile.php and scrolled down away from the avatar header, jump cleanly back to top!
                var isOnMainProfileUrl = lowerHref.indexOf('profile.php') !== -1 && lowerHref.indexOf('/edit') === -1;
                if (isOnMainProfileUrl && activeRoot === document && (window.scrollY || window.pageYOffset || 0) > 60) {
                    try { window.scrollTo(0, 0); } catch (e) {}
                }

                // 4. Find Edit profile button + Profile Picture trigger on main profile page BEFORE checking wizard Skip buttons
                var hasEditProfileBtn = false;
                var editProfileBtn = null;
                for (var e = 0; e < allEls.length; e++) {
                    var eel = allEls[e];
                    if (!isVisible(eel)) continue;
                    var et = ((eel.innerText || eel.getAttribute('aria-label') || '') + '').trim();
                    if (/^edit profile$/i.test(et)) {
                        hasEditProfileBtn = true;
                        editProfileBtn = eel;
                        break;
                    }
                }
                if (!editProfileBtn) {
                    editProfileBtn = findClickableByRegex(/^edit profile$/i, 30, true);
                    if (editProfileBtn) hasEditProfileBtn = true;
                }

                var profileTrigger = null;
                // Direct profile_picture / pic_upload links
                var directLinks = activeRoot.querySelectorAll('a[href*="profile_picture"], a[href*="pic_upload"], a[href*="edit_profile_picture"]');
                for (var dl = 0; dl < directLinks.length; dl++) {
                    if (isVisible(directLinks[dl])) {
                        profileTrigger = directLinks[dl];
                        break;
                    }
                }

                if (!profileTrigger) {
                    var ppLabelRegex = /(profile\s*pic|profile\s*photo|change\s*profile|add\s*profile|edit\s*profile\s*pic|update\s*profile|your\s*profile|প্রোফাইল)/i;
                    var ppLabelReject = /(cover|story|edit profile$|guard|menu|search|back|setup|setting up|^view profile picture$|^see profile picture$)/i;
                    for (var p = 0; p < allEls.length; p++) {
                        var pel = allEls[p];
                        if (!isVisible(pel)) continue;
                        var plabel = getElLabel(pel).trim();
                        if (!plabel || plabel.length > 65) continue;
                        if (ppLabelReject.test(plabel)) continue;
                        if (ppLabelRegex.test(plabel)) {
                            var pr = pel.getBoundingClientRect();
                            var pcx = pr.left + pr.width * 0.5;
                            if (pr.top >= 40 && pr.bottom <= vh * 0.80 && pcx >= vw * 0.05 && pcx <= vw * 0.90) {
                                profileTrigger = pel;
                                break;
                            }
                        }
                    }
                }

                if (!profileTrigger && (hasEditProfileBtn || isOnMainProfileUrl)) {
                    var headerBottomY = editProfileBtn ? editProfileBtn.getBoundingClientRect().top : (vh * 0.78);
                    var cameraBadge = null;
                    var avatarCircle = null;
                    var scanList = document.querySelectorAll('[role="button"], button, a, [tabindex="0"], [aria-label]');
                    for (var s = 0; s < scanList.length; s++) {
                        var sel = scanList[s];
                        if (!isVisible(sel)) continue;
                        if (sel.closest && sel.closest('header, nav')) continue;
                        var sr = sel.getBoundingClientRect();
                        if (sr.top < 46 || sr.bottom > headerBottomY + 24) continue;
                        var scx = sr.left + sr.width * 0.5;
                        var slabel = getElLabel(sel);
                        if (/cover/i.test(slabel)) continue;

                        if (sr.width >= 22 && sr.width <= 76 && sr.height >= 22 && sr.height <= 76 &&
                            Math.abs(sr.width - sr.height) <= 24 && scx >= vw * 0.06 && scx <= vw * 0.86) {
                            if (sel.querySelector('svg, img, i') || (sel.getAttribute && sel.getAttribute('aria-label'))) {
                                cameraBadge = sel;
                            }
                        }

                        if (sr.width >= 76 && sr.width <= 240 && sr.height >= 76 && sr.height <= 240 &&
                            Math.abs(sr.width - sr.height) <= 32 && scx >= vw * 0.05 && scx <= vw * 0.85) {
                            avatarCircle = sel;
                        }
                    }

                    if (${attempts} === 0 && cameraBadge) {
                        profileTrigger = cameraBadge;
                    } else if (${attempts} === 1 && avatarCircle) {
                        profileTrigger = avatarCircle;
                    } else if (${attempts} >= 2 && editProfileBtn) {
                        profileTrigger = editProfileBtn;
                    } else {
                        profileTrigger = cameraBadge || avatarCircle || editProfileBtn;
                    }
                }

                // If 2 attempts on profile.php didn't open menu/input yet, go directly to Edit Profile!
                if (${attempts} >= 2 && !${if (editTried) "true" else "false"} && lowerHref.indexOf('/edit') === -1) {
                    if (editProfileBtn) {
                        if (canAttemptPp('profile_trigger_clicked', 850)) {
                            tapPpElement('profile_trigger_clicked', 'Uploading PP...', editProfileBtn);
                        }
                    } else {
                        bridge.reportPpStage('fallback_profile_edit', 'Uploading PP...');
                    }
                    return;
                }

                if (profileTrigger && (hasEditProfileBtn || isOnMainProfileUrl)) {
                    if (canAttemptPp('profile_trigger_clicked', 850)) {
                        tapPpElement('profile_trigger_clicked', 'Uploading PP...', profileTrigger);
                    }
                    return;
                }

                // 5. Full-screen Setup Wizard ("Get started") & fast fallback progression
                var headSnippet = bodyTxt.slice(0, 420).toLowerCase();
                var isPpWizardStep = /(profile picture|profile photo|add a photo|প্রোফাইল ছবি)/i.test(headSnippet) && !/cover photo/i.test(headSnippet);
                var isWizardScreen = (!hasEditProfileBtn || activeRoot !== document || lowerHref.indexOf('wizard') !== -1 || lowerHref.indexOf('nux') !== -1) &&
                    /keep setting up your profile|set up your profile|finish setting up|get started|add a profile picture|add a cover photo|where do you live|current city|hometown|workplace|add.*bio|find friends|people you may know/i.test(bodyTxt);

                if (isWizardScreen && ${wizardSkips} < 6) {
                    if (isPpWizardStep) {
                        // Look for central circular/card photo upload trigger or <label> when no text upload button was matched above
                        var wizPpLabels = activeRoot.querySelectorAll('label, [role="button"], button, [tabindex="0"]');
                        for (var wpi = 0; wpi < wizPpLabels.length; wpi++) {
                            var wpel = wizPpLabels[wpi];
                            if (!isVisible(wpel)) continue;
                            if (wpel.closest && wpel.closest('header, nav')) continue;
                            var wpt = ((wpel.innerText || wpel.getAttribute('aria-label') || '') + '').trim();
                            if (/^(skip|skip step|not now|maybe later|next|continue|back|close)$/i.test(wpt)) continue;
                            var wpr = wpel.getBoundingClientRect();
                            if (wpr.top >= 80 && wpr.bottom <= vh * 0.80 && wpr.width >= 48 && wpr.height >= 40 &&
                                (wpel.tagName === 'LABEL' || wpel.querySelector('svg, img, i') || /photo|picture|add|upload|camera/i.test(wpt))) {
                                if (canAttemptPp('menu_option_clicked', 800)) {
                                    tapPpElement('menu_option_clicked', 'Uploading PP...', wpel);
                                }
                                return;
                            }
                        }
                    } else {
                        var startWizBtn = findClickableByRegex(/^(get started|continue|next|start|শুরু করুন)$/i, 35, true);
                        if (startWizBtn) {
                            if (canAttemptPp('wizard_step_clicked', 800)) {
                                tapPpElement('wizard_step_clicked', 'Uploading PP...', startWizBtn);
                            }
                            return;
                        }
                        var skipBtn = findClickableByRegex(/^(skip|skip step|not now|maybe later)$/i, 30, true);
                        if (skipBtn) {
                            if (canAttemptPp('wizard_step_clicked', 800)) {
                                tapPpElement('wizard_step_clicked', 'Uploading PP...', skipBtn);
                            }
                            return;
                        }
                    }
                }

                if (${elapsedSinceStart} >= 5500 || ${wizardSkips} >= 6) {
                    if (!${if (editTried) "true" else "false"} && (${wizardSkips} >= 6 || ${elapsedSinceStart} >= 5500)) {
                        bridge.reportPpStage('fallback_profile_edit', 'Uploading PP...');
                        return;
                    }

                    // Give /profile/edit/ 4.5 seconds to load & find its Upload/Edit button before mbasic fallback
                    if (${if (editTried) "true" else "false"} && !${if (fallbackTried) "true" else "false"} && ${elapsedSinceEdit} >= 4500) {
                        bridge.reportPpStage('fallback_profile_pp', 'Uploading PP...');
                        return;
                    }

                    if (${if (editTried && fallbackTried) "true" else "false"} && lowerHref.indexOf('/edit') === -1 && canAttemptPp('retry_edit_nav', 4500)) {
                        bridge.reportPpStage('retry_profile_edit', 'Uploading PP...');
                        return;
                    }
                }

                // 6. If on another modal (e.g. photo viewer modal with no Upload option), close it to return to profile
                var backBtn = findClickableByRegex(/^(close|back)$/i, 20, false);
                if (activeRoot !== document && backBtn && canAttemptPp('profile_trigger_clicked', 1500)) {
                    tapPpElement('profile_trigger_clicked', 'Uploading PP...', backBtn);
                    return;
                }
            } catch (e) {}
        })();
    """.trimIndent()
}
