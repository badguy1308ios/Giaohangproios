package com.example.giaohangpro.dialer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager
import com.example.giaohangpro.vtman.VtmanQueueController

internal object AutoExportDialerBridge {
    private const val PACKAGE = "com.viettelpost.vtman"
    private const val USE_GHP_DIALER = "use_ghp_dialer"
    private fun preferences(context: Context) =
        context.getSharedPreferences("export_dialer", Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        preferences(context).getBoolean(USE_GHP_DIALER, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(USE_GHP_DIALER, enabled).apply()
    }

    fun canCapture(context: Context): Boolean =
        isEnabled(context) && context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == context.packageName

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
