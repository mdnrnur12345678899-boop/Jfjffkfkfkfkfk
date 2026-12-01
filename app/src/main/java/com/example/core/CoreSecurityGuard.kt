package com.example.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.os.Process
import com.example.BuildConfig
import com.example.R
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.lang.reflect.Proxy
import java.security.MessageDigest
import kotlin.system.exitProcess

internal object CoreSecurityGuard {

    @Volatile
    private var verifiedState = false

    @Volatile
    private var tamperedFlag = false

    @Volatile
    private var lastRuntimeAuditAtMs = 0L

    private val SUSPICIOUS_TOKENS = arrayOf(
        "frida",
        "xposed",
        "lsposed",
        "edxposed",
        "substrate",
        "signaturekiller",
        "bin.mt.signature",
        "bin.mt.plus",
        "npmanager",
        "sandhook",
        "pine",
        "dobby"
    )

    private val HOOK_CLASSES = arrayOf(
        "de.robv.android.xposed.XposedBridge",
        "de.robv.android.xposed.XposedHelpers",
        "bin.mt.signature.KillerApplication",
        "np.manager.SignatureKiller"
    )

    fun isTampered(): Boolean = tamperedFlag

    @Synchronized
    fun verifyIntegrity(context: Context): Boolean {
        if (tamperedFlag) {
            triggerFatalExit()
            return false
        }
        val safeContext = context.applicationContext ?: context
        val expectedPkg = SecurityVault.EXPECTED_PKG
        val expectedAppName = SecurityVault.EXPECTED_APP_NAME
        val expectedAppClass = SecurityVault.EXPECTED_APP_CLASS
        val expectedPmClass = SecurityVault.EXPECTED_PM_CLASS

        // 1. Package Name & ApplicationInfo Package Verification
        if (expectedPkg.isBlank() ||
            safeContext.packageName != expectedPkg ||
            safeContext.applicationInfo.packageName != expectedPkg
        ) {
            triggerFatalExit()
            return false
        }

        // 2. Application Class Integrity (prevents SignatureKiller / NP-Manager wrapper replacement)
        val appClassName = safeContext.applicationInfo.className.orEmpty()
        if (appClassName != expectedAppClass) {
            triggerFatalExit()
            return false
        }

        // 3. App Name Resource & Manifest Label Integrity (prevents renaming APK via MT/NP/APKTool)
        val pm = safeContext.packageManager
        val resAppName = runCatching { safeContext.getString(R.string.app_name) }.getOrNull().orEmpty()
        val labelAppName = runCatching {
            pm.getApplicationInfo(expectedPkg, 0).loadLabel(pm).toString()
        }.getOrNull().orEmpty()
        if (resAppName != expectedAppName || labelAppName != expectedAppName) {
            triggerFatalExit()
            return false
        }

        // 4. Anti-Proxy / PackageManager Hook Detection
        if (Proxy.isProxyClass(pm.javaClass) || pm.javaClass.name != expectedPmClass) {
            triggerFatalExit()
            return false
        }

        // 5. Release Build Debugger & Debuggable Flag Enforcement
        if (!BuildConfig.DEBUG) {
            val isDebuggable = (safeContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (isDebuggable || Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
                triggerFatalExit()
                return false
            }
        }

        // 6. Anti-Hook Framework Check (Stack + Classes + Loaded Native Maps)
        if (!verifyNoHooks()) {
            triggerFatalExit()
            return false
        }

        // 7. Critical URLs, Telegram Channel Link & Handle Digest Integrity
        if (!verifyLinkDigests()) {
            triggerFatalExit()
            return false
        }

        // 8. Cryptographic APK Signature Verification
        val expectedRelease = SecurityVault.releaseKeyString()
        val expectedDebug = if (BuildConfig.DEBUG) SecurityVault.DEBUG_CERT_DIGEST else ""
        val validSig = runCatching {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pi = pm.getPackageInfo(expectedPkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val si = pi.signingInfo
                if (si != null) {
                    if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(expectedPkg, PackageManager.GET_SIGNATURES).signatures
                }
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(expectedPkg, PackageManager.GET_SIGNATURES).signatures
            }
            if (signatures.isNullOrEmpty()) return@runCatching false

            var match = false
            for (sig in signatures) {
                val hex = sha256Hex(sig.toByteArray())
                if (hex.equals(expectedRelease, ignoreCase = true) ||
                    (BuildConfig.DEBUG && expectedDebug.isNotBlank() && hex.equals(expectedDebug, ignoreCase = true))
                ) {
                    match = true
                    break
                }
            }
            match
        }.getOrDefault(false)

        if (!validSig) {
            triggerFatalExit()
            return false
        }

        verifiedState = true
        lastRuntimeAuditAtMs = System.currentTimeMillis()
        return true
    }

    fun verifyRuntime(context: Context? = null): Boolean {
        if (tamperedFlag) {
            triggerFatalExit()
            return false
        }
        if (context != null && !verifiedState) {
            return verifyIntegrity(context)
        }
        val now = System.currentTimeMillis()
        if (!verifiedState || now - lastRuntimeAuditAtMs >= 15_000L) {
            if (context != null) {
                return verifyIntegrity(context)
            }
            if (!verifyNoHooks() || !verifyLinkDigests()) {
                triggerFatalExit()
                return false
            }
            lastRuntimeAuditAtMs = now
        }
        return true
    }

    private fun verifyLinkDigests(): Boolean {
        val tgUrlHash = sha256Hex(SecurityVault.TELEGRAM_URL.toByteArray(Charsets.UTF_8))
        val tgHandleHash = sha256Hex(SecurityVault.TELEGRAM_HANDLE.toByteArray(Charsets.UTF_8))
        val baseUrlHash = sha256Hex(SecurityVault.BASE_URL.toByteArray(Charsets.UTF_8))
        return tgUrlHash.equals(SecurityVault.TG_URL_DIGEST, ignoreCase = true) &&
            tgHandleHash.equals(SecurityVault.TG_HANDLE_DIGEST, ignoreCase = true) &&
            baseUrlHash.equals(SecurityVault.BASE_URL_DIGEST, ignoreCase = true)
    }

    private fun verifyNoHooks(): Boolean {
        val threadStack = Thread.currentThread().stackTrace
        for (el in threadStack) {
            val cls = el.className.lowercase()
            for (token in SUSPICIOUS_TOKENS) {
                if (cls.contains(token)) return false
            }
        }
        for (hookCls in HOOK_CLASSES) {
            val found = runCatching {
                Class.forName(hookCls, false, CoreSecurityGuard::class.java.classLoader)
                true
            }.getOrDefault(false)
            if (found) return false
        }
        val mapsOk = runCatching {
            val mapsFile = File("/proc/self/maps")
            if (!mapsFile.canRead()) return@runCatching true
            BufferedReader(FileReader(mapsFile)).use { reader ->
                var lineCount = 0
                while (lineCount < 2000) {
                    val line = reader.readLine() ?: break
                    lineCount++
                    val lower = line.lowercase()
                    if (lower.contains("frida") ||
                        lower.contains("xposed") ||
                        lower.contains("lsposed") ||
                        lower.contains("edxposed") ||
                        lower.contains("signaturekiller")
                    ) {
                        return@runCatching false
                    }
                }
            }
            true
        }.getOrDefault(true)
        return mapsOk
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            val hex = Integer.toHexString(v)
            if (hex.length == 1) sb.append('0')
            sb.append(hex)
        }
        return sb.toString().uppercase()
    }

    internal fun triggerFatalExit() {
        tamperedFlag = true
        verifiedState = false
        try {
            Process.killProcess(Process.myPid())
        } catch (_: Throwable) {}
        try {
            exitProcess(0)
        } catch (_: Throwable) {}
    }

    fun decryptVault(encryptedB64: String): String {
        if (tamperedFlag) {
            triggerFatalExit()
            return ""
        }
        return runCatching {
            val bytes = android.util.Base64.decode(encryptedB64, android.util.Base64.DEFAULT)
            val keyBytes = SecurityVault.releaseKeyString().toByteArray(Charsets.UTF_8)
            if (keyBytes.isEmpty()) return@runCatching ""
            val out = ByteArray(bytes.size)
            for (i in bytes.indices) {
                out[i] = (bytes[i].toInt() xor keyBytes[i % keyBytes.size].toInt()).toByte()
            }
            String(out, Charsets.UTF_8)
        }.getOrDefault("")
    }
}
