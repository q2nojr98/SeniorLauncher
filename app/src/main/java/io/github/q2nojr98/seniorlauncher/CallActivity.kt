package io.github.q2nojr98.seniorlauncher

import android.annotation.SuppressLint
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.InputStream

/**
 * Activity that displays the active call interface.
 * Shows caller info, call duration, and provides controls for
 * answering, hanging up, and toggling the speaker.
 */
class CallActivity : AppCompatActivity(), CallService.CallServiceListener {

    private lateinit var callerPhoto: ImageView
    private lateinit var callerName: TextView
    private lateinit var callerNumber: TextView
    private lateinit var callTimer: TextView
    private lateinit var btnAccept: Button
    private lateinit var btnHangup: Button
    private lateinit var btnSpeaker: Button

    private val handler = Handler(Looper.getMainLooper())
    private var durationSeconds = 0
    private val timerRunnable = object : Runnable {
        override fun run() {
            durationSeconds++
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            callTimer.text = String.format("%02d:%02d", minutes, seconds)
            handler.postDelayed(this, 1000)
        }
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            updateUI(call)
            if (state == Call.STATE_DISCONNECTED) {
                stopTimer()
                finish()
            } else if (state == Call.STATE_ACTIVE) {
                startTimer()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Ensure the activity shows up over the lock screen
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        setContentView(R.layout.activity_call)

        callerPhoto = findViewById(R.id.caller_photo)
        callerName = findViewById(R.id.caller_name)
        callerNumber = findViewById(R.id.caller_number)
        callTimer = findViewById(R.id.call_timer)
        btnAccept = findViewById(R.id.button_accept)
        btnHangup = findViewById(R.id.button_hangup)
        btnSpeaker = findViewById(R.id.button_speaker)

        val call = CallService.activeCall
        if (call == null) {
            finish()
            return
        }

        call.registerCallback(callCallback)
        CallService.listener = this
        
        val number = call.details.handle?.schemeSpecificPart ?: ""
        callerNumber.text = number
        fetchContactDetails(number)
        
        updateUI(call)
        if (call.state == Call.STATE_ACTIVE) {
            startTimer()
        }
        
        CallService.instance?.callAudioState?.let { updateSpeakerUI(it) }

        btnAccept.setOnClickListener {
            call.answer(0)
        }

        btnHangup.setOnClickListener {
            if (call.state == Call.STATE_RINGING) {
                call.reject(false, null)
            } else {
                call.disconnect()
            }
        }

        btnSpeaker.setOnClickListener {
            CallService.instance?.toggleSpeaker()
        }
    }

    private fun startTimer() {
        if (callTimer.visibility != View.VISIBLE) {
            callTimer.visibility = View.VISIBLE
            handler.postDelayed(timerRunnable, 1000)
        }
    }

    private fun stopTimer() {
        handler.removeCallbacks(timerRunnable)
    }

    private fun updateUI(call: Call) {
        val isRinging = call.state == Call.STATE_RINGING
        btnAccept.visibility = if (isRinging) View.VISIBLE else View.GONE
        btnHangup.text = if (isRinging) getString(R.string.reject) else getString(R.string.hang_up)
    }

    /**
     * Attempts to find the contact name and high-res photo associated with the phone number.
     */
    @SuppressLint("Range")
    private fun fetchContactDetails(phoneNumber: String) {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
        val projection = arrayOf(
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.CONTACT_ID
        )
        
        val cursor: Cursor? = contentResolver.query(uri, projection, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val name = it.getString(it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME))
                val contactId = it.getString(it.getColumnIndex(ContactsContract.PhoneLookup.CONTACT_ID))
                callerName.text = name
                
                val contactUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId.toLong())
                val photoStream: InputStream? = ContactsContract.Contacts.openContactPhotoInputStream(contentResolver, contactUri, true)
                if (photoStream != null) {
                    callerPhoto.setImageBitmap(android.graphics.BitmapFactory.decodeStream(photoStream))
                }
            }
        }
    }

    override fun onAudioStateChanged(audioState: CallAudioState) {
        updateSpeakerUI(audioState)
    }

    private fun updateSpeakerUI(audioState: CallAudioState) {
        val isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER
        btnSpeaker.text = if (isSpeakerOn) getString(R.string.speaker_on) else getString(R.string.speaker_off)
        btnSpeaker.backgroundTintList = ContextCompat.getColorStateList(this, 
            if (isSpeakerOn) android.R.color.holo_green_dark else android.R.color.darker_gray)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTimer()
        CallService.activeCall?.unregisterCallback(callCallback)
        CallService.listener = null
    }
}
