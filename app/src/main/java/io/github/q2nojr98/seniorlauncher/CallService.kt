package io.github.q2nojr98.seniorlauncher

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.content.Context

/**
 * Service that provides the custom in-call UI.
 * This service is bound by the system when a call is active, provided
 * the app is set as the default dialer.
 */
class CallService : InCallService() {

    /**
     * Interface to listen for audio state changes (e.g., speaker toggle).
     */
    interface CallServiceListener {
        fun onAudioStateChanged(audioState: CallAudioState)
    }

    companion object {
        var activeCall: Call? = null
        var instance: CallService? = null
        var listener: CallServiceListener? = null
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        listener?.onAudioStateChanged(audioState)
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (state == Call.STATE_DISCONNECTED) {
                activeCall = null
            }
        }
    }

    /**
     * Called when a new call is added. Launches the [CallActivity] to show the UI.
     */
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        
        activeCall = call
        call.registerCallback(callCallback)
        
        val intent = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        activeCall = null
    }

    /**
     * Toggles between speaker and earpiece.
     */
    fun toggleSpeaker() {
        val currentState = callAudioState ?: return
        if (currentState.route == CallAudioState.ROUTE_SPEAKER) {
            setAudioRoute(CallAudioState.ROUTE_EARPIECE)
        } else {
            setAudioRoute(CallAudioState.ROUTE_SPEAKER)
        }
    }
}
