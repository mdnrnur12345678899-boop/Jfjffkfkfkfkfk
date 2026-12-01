package com.example.core

internal object SecurityVault {

    private val MASKED_KEY = intArrayOf(
        28, 39, 80, 86, 71, 63, 176, 205, 160, 172, 148, 149, 152, 241, 141, 133,
        137, 233, 156, 236, 164, 221, 183, 191, 50, 59, 83, 47, 93, 96, 105, 10,
        2, 0, 127, 122, 100, 109, 92, 89, 51, 73, 179, 191, 188, 166, 168, 155,
        147, 243, 140, 138, 242, 252, 237, 238, 166, 221, 193, 182, 198, 67, 63, 87
    )

    private fun keyByteAt(idx: Int): Int {
        val mIdx = idx % MASKED_KEY.size
        return (MASKED_KEY[mIdx] xor ((mIdx * 7 + 0x5A) and 0xFF)) and 0xFF
    }

    private fun dec(enc: ByteArray): String {
        if (CoreSecurityGuard.isTampered()) {
            CoreSecurityGuard.triggerFatalExit()
            return ""
        }
        val out = ByteArray(enc.size)
        for (i in enc.indices) {
            val b = enc[i].toInt() and 0xFF
            val k = keyByteAt(i)
            out[i] = (b xor k).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    internal fun releaseKeyString(): String {
        if (CoreSecurityGuard.isTampered()) {
            CoreSecurityGuard.triggerFatalExit()
            return ""
        }
        val out = ByteArray(MASKED_KEY.size)
        for (i in MASKED_KEY.indices) {
            out[i] = keyByteAt(i).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    private val ENC_BASE_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 65, 92, 80, 80, 67, 61, 84, 52, 46, 77, 47, 71, 39, 66, 110, 54, 83, 31, 42, 89, 48, 44, 43, 23, 12, 41, 3, 27, 72, 85, 74, 93, 108, 82, 92, 76, 28, 92, 70, 95, 22, 35, 68, 92, 27, 71, 8)
    private val ENC_API_KEY = byteArrayOf(20, 5, 112, 108, 115, 9, 113, 31, 10, 7, 0, 10, 4, 117, 2)
    private val ENC_TARGET_IDENTIFY_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 94, 92, 89, 91, 66, 33, 85, 104, 37, 89, 39, 86, 32, 95, 44, 47, 30, 81, 44, 85, 108, 41, 42, 94, 81, 47, 24, 92, 86, 85, 86, 70, 40, 86, 74, 23, 13)
    private val ENC_TARGET_FACEBOOK_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 94, 92, 89, 91, 66, 33, 85, 104, 37, 89, 39, 86, 32, 95, 44, 47, 30, 81, 44, 85, 108, 55, 32, 94, 23, 126)
    private val ENC_TARGET_LIVE_CHECK_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 86, 90, 90, 85, 64, 37, 95, 32, 33, 22, 42, 86, 54, 31, 32, 44, 85, 81, 40, 103, 47, 44, 51, 92, 103, 52, 94, 81, 29)
    private val ENC_ACCOUNTS_CENTER_2FA_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 83, 86, 87, 93, 67, 42, 69, 53, 32, 93, 42, 71, 39, 66, 109, 34, 81, 81, 38, 90, 44, 42, 46, 23, 91, 46, 90, 26, 66, 81, 75, 65, 54, 95, 65, 92, 109, 82, 90, 92, 102, 49, 81, 86, 65, 67, 80, 65, 61, 27, 69, 54, 87, 25, 85, 37, 37, 50, 87, 75)
    private val ENC_M_FB_2FA_SETTINGS_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 95, 27, 82, 83, 85, 33, 83, 41, 44, 83, 106, 80, 45, 93, 108, 55, 85, 81, 54, 74, 42, 49, 60, 22, 10, 39, 86, 86, 29, 67, 93, 70, 52, 64, 28, 81, 92, 71, 70, 87, 22)
    private val ENC_M_FB_PROFILE_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 95, 27, 82, 83, 85, 33, 83, 41, 44, 83, 106, 80, 45, 93, 108, 52, 66, 93, 37, 81, 47, 32, 107, 73, 80, 49)
    private val ENC_TELEGRAM_URL = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 70, 27, 89, 87, 25, 54, 82, 47, 34, 75, 45, 93)
    private val ENC_LIMITED_FB_DOMAIN = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 94, 92, 89, 91, 66, 33, 85, 104, 37, 89, 39, 86, 32, 95, 44, 47, 30, 81, 44, 85)
    private val ENC_M_FB_DOMAIN = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 95, 27, 82, 83, 85, 33, 83, 41, 44, 83, 106, 80, 45, 93)
    private val ENC_MBASIC_FB_DOMAIN = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 95, 87, 85, 65, 95, 39, 31, 32, 34, 91, 33, 81, 45, 95, 40, 106, 83, 93, 46)
    private val ENC_WWW_FB_DOMAIN = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 69, 66, 67, 28, 80, 37, 82, 35, 33, 87, 43, 88, 108, 83, 44, 41)
    private val ENC_UPLOAD_FB_DOMAIN = byteArrayOf(46, 50, 76, 73, 66, 120, 27, 105, 71, 69, 88, 93, 87, 32, 31, 32, 34, 91, 33, 81, 45, 95, 40, 106, 83, 93, 46)
    private val ENC_HEADER_MAUTH = byteArrayOf(43, 39, 77, 77, 89, 35, 68, 47)
    private val ENC_HEADER_RCHUB = byteArrayOf(30, 107, 106, 122, 121, 23, 118, 107, 121, 112, 109)
    private val ENC_BYPASS_ZERO_BOT = byteArrayOf(108, 104, 66, 92, 67, 45, 25, 36, 93, 65, 26, 93, 68, 35)
    private val ENC_BYPASS_DONGVAN = byteArrayOf(34, 41, 86, 94, 71, 35, 90, 32, 80, 27, 90, 87, 66)
    private val ENC_BYPASS_LIMITED = byteArrayOf(42, 47, 85, 80, 69, 39, 80, 104, 84, 84, 87, 87, 84, 43, 94, 45, 109, 91, 43, 94)
    private val ENC_PKG_NAME = byteArrayOf(37, 41, 85, 23, 67, 33, 26, 50, 93, 90, 88, 65, 24, 50, 3)
    private val ENC_APP_NAME = byteArrayOf(20, 5, 24, 109, 126, 13, 120, 21, 18, 99, 6)
    private val ENC_APP_CLASS = byteArrayOf(37, 41, 85, 23, 84, 58, 85, 43, 66, 89, 81, 28, 100, 39, 112, 54, 51, 84, 45, 80, 35, 68, 42, 43, 94)
    private val ENC_PM_CLASS = byteArrayOf(39, 40, 92, 75, 94, 43, 80, 104, 83, 69, 68, 28, 119, 52, 65, 42, 42, 91, 37, 71, 43, 95, 45, 20, 81, 81, 40, 89, 36, 32, 8, 88, 86, 32, 80, 80, 64)
    private val ENC_ACCOUNTS_CENTER_KW = byteArrayOf(39, 37, 91, 86, 68, 44, 64, 53, 81, 80, 90, 70, 83, 54)
    private val ENC_TG_HANDLE = byteArrayOf(6, 52, 91, 80, 80, 49, 93, 40)
    private val ENC_DBG_SIG = byteArrayOf(7, 3, 122, 12, 117, 112, 113, 116, 1, 5, 12, 6, 116, 119, 5, 117, 0, 8, 114, 118, 112, 4, 113, 114, 8, 2, 114, 11, 2, 117, 115, 123, 125, 2, 113, 5, 1, 116, 11, 0, 7, 118, 114, 14, 116, 118, 112, 125, 127, 117, 12, 7, 13, 2, 1, 113, 114, 6, 116, 114, 10, 114, 10, 125)
    private val ENC_SIG_TG_URL = byteArrayOf(2, 5, 10, 8, 6, 117, 13, 3, 113, 7, 6, 1, 112, 6, 9, 119, 1, 14, 113, 117, 118, 117, 5, 115, 114, 11, 0, 14, 122, 115, 116, 127, 12, 4, 1, 2, 4, 3, 14, 1, 117, 8, 3, 0, 119, 6, 112, 10, 8, 116, 112, 115, 4, 116, 14, 0, 1, 112, 2, 0, 12, 112, 119, 119)
    private val ENC_SIG_TG_H = byteArrayOf(118, 113, 10, 9, 0, 123, 2, 0, 4, 6, 12, 10, 114, 114, 4, 119, 115, 125, 7, 5, 114, 114, 115, 0, 117, 10, 0, 8, 2, 125, 119, 15, 9, 118, 113, 4, 119, 114, 9, 2, 116, 117, 4, 0, 11, 114, 6, 9, 122, 112, 13, 2, 7, 0, 124, 1, 117, 6, 6, 120, 11, 116, 7, 117)
    private val ENC_SIG_BASE = byteArrayOf(5, 7, 12, 10, 4, 118, 12, 114, 1, 112, 12, 4, 15, 113, 6, 5, 114, 15, 113, 2, 7, 114, 2, 124, 9, 5, 2, 123, 5, 4, 115, 9, 125, 3, 14, 115, 7, 113, 122, 113, 118, 113, 5, 12, 112, 113, 112, 121, 120, 7, 2, 115, 12, 9, 120, 113, 6, 118, 115, 0, 124, 5, 6, 119)

    val BASE_URL: String get() = dec(ENC_BASE_URL)
    val DEFAULT_API_KEY: String get() = dec(ENC_API_KEY)
    val TARGET_IDENTIFY_URL: String get() = dec(ENC_TARGET_IDENTIFY_URL)
    val TARGET_FACEBOOK_URL: String get() = dec(ENC_TARGET_FACEBOOK_URL)
    val TARGET_LIVE_CHECK_URL: String get() = dec(ENC_TARGET_LIVE_CHECK_URL)
    val ACCOUNTS_CENTER_2FA_URL: String get() = dec(ENC_ACCOUNTS_CENTER_2FA_URL)
    val M_FB_2FA_SETTINGS_URL: String get() = dec(ENC_M_FB_2FA_SETTINGS_URL)
    val M_FB_PROFILE_URL: String get() = dec(ENC_M_FB_PROFILE_URL)
    val TELEGRAM_URL: String get() = dec(ENC_TELEGRAM_URL)
    val LIMITED_FB_DOMAIN: String get() = dec(ENC_LIMITED_FB_DOMAIN)
    val HEADER_MAUTH: String get() = dec(ENC_HEADER_MAUTH)
    val HEADER_RCHUB: String get() = dec(ENC_HEADER_RCHUB)
    val BYPASS_ZERO_BOT: String get() = dec(ENC_BYPASS_ZERO_BOT)
    val BYPASS_DONGVAN: String get() = dec(ENC_BYPASS_DONGVAN)
    val BYPASS_LIMITED: String get() = dec(ENC_BYPASS_LIMITED)
    val EXPECTED_PKG: String get() = dec(ENC_PKG_NAME)
    val EXPECTED_APP_NAME: String get() = dec(ENC_APP_NAME)
    val EXPECTED_APP_CLASS: String get() = dec(ENC_APP_CLASS)
    val EXPECTED_PM_CLASS: String get() = dec(ENC_PM_CLASS)
    val ACCOUNTS_CENTER_KEYWORD: String get() = dec(ENC_ACCOUNTS_CENTER_KW)
    val TELEGRAM_HANDLE: String get() = dec(ENC_TG_HANDLE)
    internal val DEBUG_CERT_DIGEST: String get() = dec(ENC_DBG_SIG)
    internal val TG_URL_DIGEST: String get() = dec(ENC_SIG_TG_URL)
    internal val TG_HANDLE_DIGEST: String get() = dec(ENC_SIG_TG_H)
    internal val BASE_URL_DIGEST: String get() = dec(ENC_SIG_BASE)

    val FB_COOKIE_DOMAINS: List<String> get() = listOf(
        dec(ENC_M_FB_DOMAIN),
        dec(ENC_MBASIC_FB_DOMAIN),
        dec(ENC_WWW_FB_DOMAIN),
        dec(ENC_UPLOAD_FB_DOMAIN),
        ACCOUNTS_CENTER_2FA_URL.substringBefore("/password_and_security"),
        LIMITED_FB_DOMAIN
    )
}
