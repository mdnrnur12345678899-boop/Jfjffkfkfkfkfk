package com.example.core

import android.content.Context

internal object AppConfigSync {

    fun stageAttach(context: Context) {
        // Defer full PackageManager checks until Application.onCreate when context resources are bound
    }

    fun stageAppCreate(context: Context) {
        CoreSecurityGuard.verifyIntegrity(context)
    }

    fun stageActivity(context: Context) {
        CoreSecurityGuard.verifyIntegrity(context)
    }

    fun stageViewModel(context: Context): Boolean {
        return CoreSecurityGuard.verifyIntegrity(context)
    }

    fun verifyActiveChain(context: Context? = null): Boolean {
        return CoreSecurityGuard.verifyRuntime(context)
    }

    fun resolveBaseEndpoint(): String {
        CoreSecurityGuard.verifyRuntime(null)
        return SecurityVault.BASE_URL
    }

    fun resolveIdentifyEndpoint(): String {
        CoreSecurityGuard.verifyRuntime(null)
        return SecurityVault.TARGET_IDENTIFY_URL
    }

    fun resolveRegEndpoint(): String {
        CoreSecurityGuard.verifyRuntime(null)
        return SecurityVault.TARGET_FACEBOOK_URL
    }

    fun resolveControlPublicKeyBase64(): String {
        return ""
    }
}
