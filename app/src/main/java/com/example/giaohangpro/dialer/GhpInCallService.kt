package com.example.giaohangpro.dialer

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

class GhpInCallService : InCallService() {
    companion object {
        @Volatile var currentCall: Call? = null
            private set
        private var service: GhpInCallService? = null

        val muted: Boolean get() = service?.callAudioState?.isMuted == true
        val speaker: Boolean get() = service?.callAudioState?.route == CallAudioState.ROUTE_SPEAKER

        fun toggleMute() { service?.setMuted(!muted) }

        fun toggleSpeaker() {
            val current = service ?: return
            val state = current.callAudioState ?: return
            val route = if (speaker) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER
            if (state.supportedRouteMask and route != 0) current.setAudioRoute(route)
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        service = this
        currentCall = call
        showCall()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        if (currentCall !== call) return
        currentCall = calls.lastOrNull { it !== call && it.state != Call.STATE_DISCONNECTED }
        if (currentCall != null) showCall()
    }

    private fun showCall() {
        startActivity(Intent(this, InCallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    override fun onDestroy() {
        if (service === this) {
            currentCall = null
            service = null
        }
        super.onDestroy()
    }
}
