package com.example.giaohangpro.dialer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager
import com.example.giaohangpro.vtman.VtmanQueueController

internal object AutoExportDialerBridge {
    private const val PACKAGE = "com.viettelpost.vtman"
    private const val KEY = "hidden_capture_enabled"
    private fun prefs(context: Context) = context.getSharedPreferences("dialer_capture_test", Context.MODE_PRIVATE)

    fun enabled(context: Context) = prefs(context).getBoolean(KEY, false)
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY, enabled).apply()
    }

    fun canCapture(context: Context): Boolean = enabled(context) &&
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == context.packageName

    fun consumeIfNeeded(activity: Activity, intent: Intent?, referrer: Uri?): Boolean {
        if (!canCapture(activity) || intent == null) return false
        if (intent.action != Intent.ACTION_DIAL && intent.action != Intent.ACTION_VIEW) return false
        if (intent.data?.scheme != "tel") return false
        // The launch referrer is a compatibility signal, not authenticated caller identity.
        // When VTMan does not appear as the referrer, leave the regular dial pad alone.
        if (referrer?.scheme != "android-app" || referrer.host != PACKAGE) return false
        val raw = intent.data?.schemeSpecificPart ?: return false
        if (!raw.matches(Regex("[+0-9(). -]+"))) return false
        val phone = DialerCustomerLookup.normalize(raw)
        if (phone.length !in 9..15) return false
        return VtmanQueueController.service?.receiveHiddenPhone(phone) == true
    }
}
