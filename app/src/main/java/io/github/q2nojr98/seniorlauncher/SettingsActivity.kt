package io.github.q2nojr98.seniorlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

/**
 * Activity for managing the favorite contacts slots.
 * Allows users to assign or clear contacts from the 6 available slots.
 */
class SettingsActivity : AppCompatActivity() {

    private val sharedPrefs by lazy { getSharedPreferences("SeniorLauncherPrefs", Context.MODE_PRIVATE) }
    private var activeSlot = -1

    private val pickContactLauncher = registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        uri?.let { handleContactPicked(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        setupSlots()

        findViewById<Button>(R.id.open_contacts_app_button).setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
            startActivity(intent)
        }

        findViewById<Button>(R.id.save_exit_button).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.btn_view_call_history).setOnClickListener {
            startActivity(Intent(this, CallLogActivity::class.java))
        }

        setupHiddenCallLog()
    }

    /**
     * Long press on the title as a shortcut to call logs.
     */
    private fun setupHiddenCallLog() {
        findViewById<TextView>(R.id.settings_title).setOnLongClickListener {
            startActivity(Intent(this, CallLogActivity::class.java))
            true
        }
    }

    /**
     * Initializes the 6 contact slots and their button listeners.
     */
    private fun setupSlots() {
        for (i in 0 until 6) {
            val slotId = resources.getIdentifier("slot_$i", "id", packageName)
            val slotView = findViewById<View>(slotId)
            
            updateSlotUI(i, slotView)

            slotView.findViewById<Button>(R.id.change_button).setOnClickListener {
                activeSlot = i
                pickContactLauncher.launch(null)
            }

            slotView.findViewById<Button>(R.id.clear_button).setOnClickListener {
                clearSlot(i)
                updateSlotUI(i, slotView)
            }
        }
    }

    private fun updateSlotUI(index: Int, view: View) {
        val name = sharedPrefs.getString("slot_${index}_name", getString(R.string.empty_slot))
        view.findViewById<TextView>(R.id.slot_label).text = getString(R.string.slot_label, index + 1, name)
    }

    /**
     * Processes the picked contact and saves its details to SharedPreferences.
     */
    private fun handleContactPicked(contactUri: Uri) {
        if (activeSlot == -1) return

        val cursor = contentResolver.query(contactUri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val id = it.getString(it.getColumnIndex(ContactsContract.Contacts._ID))
                val name = it.getString(it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME))
                
                // Fetch the primary phone number for the contact
                val phoneCursor = contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    null,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                    arrayOf(id),
                    null
                )
                
                var phoneNumber = ""
                phoneCursor?.use { pc ->
                    if (pc.moveToFirst()) {
                        phoneNumber = pc.getString(pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER))
                    }
                }

                val photoUri = it.getString(it.getColumnIndex(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI))

                sharedPrefs.edit().apply {
                    putString("slot_${activeSlot}_id", id)
                    putString("slot_${activeSlot}_name", name)
                    putString("slot_${activeSlot}_number", phoneNumber)
                    putString("slot_${activeSlot}_photo", photoUri)
                    apply()
                }

                val slotId = resources.getIdentifier("slot_$activeSlot", "id", packageName)
                updateSlotUI(activeSlot, findViewById(slotId))
            }
        }
    }

    private fun clearSlot(index: Int) {
        sharedPrefs.edit().apply {
            remove("slot_${index}_id")
            remove("slot_${index}_name")
            remove("slot_${index}_number")
            remove("slot_${index}_photo")
            apply()
        }
    }
}
