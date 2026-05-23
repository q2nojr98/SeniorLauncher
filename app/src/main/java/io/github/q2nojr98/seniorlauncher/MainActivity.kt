package io.github.q2nojr98.seniorlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.view.*
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import java.io.InputStream

/**
 * Data class representing a contact with basic information and an optional photo.
 */
data class Contact(val id: String?, val name: String, val phoneNumber: String, val photoUri: String?)

/**
 * Adapter for the contact grid that handles displaying contact info and
 * manages the special 10-second long press to access settings.
 */
class ContactAdapter(context: Context, contacts: List<Contact>) :
    ArrayAdapter<Contact>(context, 0, contacts) {

    private val handler = Handler(Looper.getMainLooper())
    private var longPressRunnable: Runnable? = null
    private var startX = 0f
    private var startY = 0f
    private val touchSlop by lazy { ViewConfiguration.get(context).scaledTouchSlop }

    @SuppressLint("ClickableViewAccessibility")
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_contact, parent, false)
        val contact = getItem(position)

        view.isClickable = true
        view.isLongClickable = true

        val nameTextView = view.findViewById<TextView>(R.id.contact_name)
        val imageView = view.findViewById<ImageView>(R.id.contact_image)
        val progress = view.findViewById<ProgressBar>(R.id.long_press_progress)
        val cogTiny = view.findViewById<ImageView>(R.id.settings_cog_tiny)

        // Disable scrolling on the parent grid to keep layout static
        parent.isVerticalScrollBarEnabled = false
        parent.overScrollMode = View.OVER_SCROLL_NEVER

        // Force item height to fit grid correctly (3 rows per screen)
        val gridHeight = parent.height
        val rows = 3
        if (gridHeight > 0) {
            val itemHeight = gridHeight / rows
            if (view.layoutParams == null) {
                view.layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, itemHeight)
            } else {
                view.layoutParams.height = itemHeight
                view.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            }
        }

        nameTextView.text = contact?.name
        
        // Load contact photo if available
        if (contact?.id != null) {
            val contactUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id.toLong())
            val photoStream: InputStream? = ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, contactUri, true)
            if (photoStream != null) {
                imageView.setImageBitmap(android.graphics.BitmapFactory.decodeStream(photoStream))
            } else {
                imageView.setImageResource(R.drawable.ic_launcher_foreground)
            }
        } else {
            imageView.setImageResource(R.drawable.ic_launcher_foreground)
        }

        // Tap to call
        view.setOnClickListener {
            contact?.let {
                if (it.id != null) {
                    (context as MainActivity).makeCall(it.phoneNumber)
                }
            }
        }

        /**
         * Custom 10-second long press to prevent accidental settings access.
         * Shows a progress bar during the hold.
         */
        view.setOnLongClickListener {
            progress.isVisible = true
            cogTiny.isVisible = true
            
            val runnable = Runnable {
                progress.isVisible = false
                cogTiny.isVisible = false
                val intent = Intent(context, SettingsActivity::class.java)
                context.startActivity(intent)
            }
            longPressRunnable = runnable
            handler.postDelayed(runnable, 10000L)
            true
        }

        // Handle movement and cancellation of long press
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x
                    startY = event.y
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = Math.abs(event.x - startX)
                    val deltaY = Math.abs(event.y - startY)
                    if (deltaX > touchSlop || deltaY > touchSlop) {
                        cancelLongPress(progress, cogTiny)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    cancelLongPress(progress, cogTiny)
                }
            }
            false
        }

        return view
    }

    private fun cancelLongPress(progress: View, cog: View) {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
        progress.isVisible = false
        cog.isVisible = false
    }
}

/**
 * Main Activity acting as the launcher home screen.
 * Displays a grid of favorite contacts and a large dial pad.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var contactGrid: GridView
    private lateinit var dialPadContainer: View
    private lateinit var dialNumberDisplay: TextView
    private var dialString = ""
    private var currentToast: Toast? = null
    private var toneGenerator: ToneGenerator? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_CONTACTS] == true) {
            loadContacts()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        contactGrid = findViewById(R.id.contact_grid)
        dialPadContainer = findViewById(R.id.dial_pad_container)
        dialNumberDisplay = findViewById(R.id.dial_number_display)
        
        contactGrid.isVerticalScrollBarEnabled = false
        contactGrid.overScrollMode = View.OVER_SCROLL_NEVER
        contactGrid.isVerticalFadingEdgeEnabled = false
        contactGrid.setOnTouchListener(null)

        checkDefaultDialer()

        // Initialize Tone Generator for DTMF sounds
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 80)
        } catch (e: Exception) {
            toneGenerator = null
        }

        findViewById<ImageButton>(R.id.dialer_toggle).setOnClickListener {
            dialPadContainer.isVisible = true
        }

        findViewById<Button>(R.id.dial_back_button).setOnClickListener {
            dialPadContainer.isVisible = false
            dialString = ""
            updateDialDisplay()
        }

        findViewById<ImageButton>(R.id.dial_call_button).setOnClickListener {
            // Simplified dialer: requires 8 digits (common in some regions)
            if (dialString.length == 8) {
                makeCall("+65$dialString")
            } else {
                showToast(getString(R.string.must_be_8_digits))
            }
        }

        findViewById<ImageButton>(R.id.dial_delete_button).setOnClickListener {
            if (dialString.isNotEmpty()) {
                dialString = dialString.substring(0, dialString.length - 1)
                updateDialDisplay()
            }
        }

        setupDialPadButtons()
        checkPermissions()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (dialPadContainer.isVisible) {
                    dialPadContainer.isVisible = false
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        loadContacts()
    }

    /**
     * Prompts the user to set SeniorLauncher as the default dialer.
     * Required for the custom in-call UI to work.
     */
    private fun checkDefaultDialer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                    startActivity(intent)
                }
            }
        } else {
            val telecomManager = getSystemService(TelecomManager::class.java)
            if (telecomManager != null && packageName != telecomManager.defaultDialerPackage) {
                val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                startActivity(intent)
            }
        }
    }

    private fun setupDialPadButtons() {
        val gridLayout = findViewById<GridLayout>(R.id.dial_grid)
        for (i in 0 until gridLayout.childCount) {
            val child = gridLayout.getChildAt(i)
            if (child is Button) {
                child.setOnClickListener {
                    if (dialString.length < 8) {
                        val digit = child.text.toString()
                        dialString += digit
                        updateDialDisplay()
                        playTone(digit)
                    }
                }
            }
        }
    }

    /**
     * Plays DTMF tones for dial pad feedback.
     */
    private fun playTone(digit: String) {
        val tone = when (digit) {
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "0" -> ToneGenerator.TONE_DTMF_0
            else -> -1
        }
        if (tone != -1) {
            toneGenerator?.startTone(tone, 150)
        }
    }

    private fun updateDialDisplay() {
        dialNumberDisplay.text = dialString
    }

    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE))
        } else {
            loadContacts()
        }
    }

    /**
     * Loads saved favorite contacts from SharedPreferences.
     */
    private fun loadContacts() {
        val sharedPrefs = getSharedPreferences("SeniorLauncherPrefs", Context.MODE_PRIVATE)
        val contacts = mutableListOf<Contact>()
        
        for (i in 0 until 6) {
            val id = sharedPrefs.getString("slot_${i}_id", null)
            val name = sharedPrefs.getString("slot_${i}_name", getString(R.string.hold_to_set)) ?: getString(R.string.hold_to_set)
            val number = sharedPrefs.getString("slot_${i}_number", "") ?: ""
            val photo = sharedPrefs.getString("slot_${i}_photo", null)

            contacts.add(Contact(id, name, number, photo))
        }

        contactGrid.adapter = ContactAdapter(this, contacts)
    }

    /**
     * Initiates a phone call.
     */
    fun makeCall(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_CALL)
        intent.data = Uri.parse("tel:$phoneNumber")
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            startActivity(intent)
        } else {
            showToast(getString(R.string.phone_permission_required))
        }
    }

    fun showToast(message: String) {
        currentToast?.cancel()
        currentToast = Toast.makeText(this, message, Toast.LENGTH_SHORT)
        currentToast?.show()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        toneGenerator?.release()
    }
}
