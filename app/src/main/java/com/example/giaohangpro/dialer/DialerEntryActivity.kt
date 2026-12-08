package com.example.giaohangpro.dialer

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Keep incoming tel: requests out of the delivery app's task. */
class DialerEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AutoExportDialerBridge.consumeIfNeeded(this, intent, referrer)) {
            if (isTaskRoot) finishAndRemoveTask() else finish()
            return
        }
        startActivity(Intent(this, DialerActivity::class.java)
            .setData(intent?.data)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }
}
