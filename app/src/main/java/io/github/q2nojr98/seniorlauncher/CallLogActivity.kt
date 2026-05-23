package io.github.q2nojr98.seniorlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CallLog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

/**
 * Data class for an individual call log entry.
 */
data class CallEntry(
    val name: String?,
    val number: String,
    val type: Int,
    val date: Long,
    val duration: Long
)

/**
 * Adapter for the Call Log RecyclerView.
 */
class CallLogAdapter(private val calls: List<CallEntry>) :
    RecyclerView.Adapter<CallLogAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameNumber: TextView = view.findViewById(R.id.log_name_number)
        val type: TextView = view.findViewById(R.id.log_type)
        val date: TextView = view.findViewById(R.id.log_date)
        val duration: TextView = view.findViewById(R.id.log_duration)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_call_log, parent, false)
        return ViewHolder(view)
    }

    @SuppressLint("SimpleDateFormat")
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val call = calls[position]
        
        if (call.name != null && call.name.isNotEmpty()) {
            holder.nameNumber.text = "${call.name} / ${call.number}"
        } else {
            holder.nameNumber.text = call.number
        }
        
        holder.type.text = when (call.type) {
            CallLog.Calls.INCOMING_TYPE -> holder.itemView.context.getString(R.string.type_incoming)
            CallLog.Calls.OUTGOING_TYPE -> holder.itemView.context.getString(R.string.type_outgoing)
            CallLog.Calls.MISSED_TYPE -> holder.itemView.context.getString(R.string.type_missed)
            CallLog.Calls.REJECTED_TYPE -> holder.itemView.context.getString(R.string.type_rejected)
            CallLog.Calls.BLOCKED_TYPE -> holder.itemView.context.getString(R.string.type_blocked)
            else -> holder.itemView.context.getString(R.string.type_unknown)
        }
        
        holder.type.setTextColor(when (call.type) {
            CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> 
                ContextCompat.getColor(holder.itemView.context, R.color.red)
            CallLog.Calls.INCOMING_TYPE -> 
                ContextCompat.getColor(holder.itemView.context, R.color.green_dark)
            else -> ContextCompat.getColor(holder.itemView.context, R.color.gray_dark)
        })

        val sdf = SimpleDateFormat("MMM dd, hh:mm a")
        holder.date.text = sdf.format(Date(call.date))

        val mins = call.duration / 60
        val secs = call.duration % 60
        holder.duration.text = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }

    override fun getItemCount() = calls.size
}

/**
 * Activity for viewing and managing call logs.
 */
class CallLogActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_call_logs)

        findViewById<Button>(R.id.back_button).setOnClickListener { finish() }

        findViewById<Button>(R.id.clear_all_button).setOnClickListener {
            clearCallLogs()
        }

        val recyclerView = findViewById<RecyclerView>(R.id.call_log_recycler)
        recyclerView.layoutManager = LinearLayoutManager(this)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED) {
            loadCallLogs(recyclerView)
        }
    }

    /**
     * Deletes all call log entries.
     */
    private fun clearCallLogs() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED) {
            try {
                contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null)
                val recyclerView = findViewById<RecyclerView>(R.id.call_log_recycler)
                loadCallLogs(recyclerView)
            } catch (e: Exception) {
                // Ignore errors
            }
        }
    }

    /**
     * Queries the system call log and updates the RecyclerView.
     */
    @SuppressLint("Range")
    private fun loadCallLogs(recyclerView: RecyclerView) {
        val calls = mutableListOf<CallEntry>()
        val cursor = contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            null, null, null,
            CallLog.Calls.DATE + " DESC"
        )

        cursor?.use {
            while (it.moveToNext()) {
                val name = it.getString(it.getColumnIndex(CallLog.Calls.CACHED_NAME))
                var number = it.getString(it.getColumnIndex(CallLog.Calls.NUMBER)) ?: ""
                
                if (number.isEmpty() || number == "-1" || number == "-2") {
                    number = when (number) {
                        "-2" -> "Private"
                        else -> "Unknown"
                    }
                }

                val type = it.getInt(it.getColumnIndex(CallLog.Calls.TYPE))
                val date = it.getLong(it.getColumnIndex(CallLog.Calls.DATE))
                val duration = it.getLong(it.getColumnIndex(CallLog.Calls.DURATION))
                calls.add(CallEntry(name, number, type, date, duration))
            }
        }
        recyclerView.adapter = CallLogAdapter(calls)
    }
}
