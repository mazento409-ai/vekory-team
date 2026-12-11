package com.vekory.team

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

object AppSignature {
    fun isValid(context: Context): Boolean {
        if (BuildConfig.DEBUG) return true   // وقت التطوير التطبيق مش هيقفل
        val pm = context.packageManager
        val certs = if (Build.VERSION.SDK_INT >= 28)
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners
        else @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        val hash = MessageDigest.getInstance("SHA-256").digest(certs?.firstOrNull()?.toByteArray() ?: return false)
            .joinToString("") { "%02X".format(it) }
        return hash == BuildConfig.SIGNATURE_SHA256
    }
}
