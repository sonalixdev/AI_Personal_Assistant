package com.sonali.aipersonalassistant

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sonali.aipersonalassistant.data.remote.RetrofitClient
import com.sonali.aipersonalassistant.data.repository.AssistantRepository
import com.sonali.aipersonalassistant.data.worker.ReminderScheduler
import com.sonali.aipersonalassistant.ui.adapter.ChatAdapter
import com.sonali.aipersonalassistant.ui.viewmodel.AssistantViewModel
import com.sonali.aipersonalassistant.ui.viewmodel.AssistantViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: AssistantViewModel

    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button
    private lateinit var tvAssistantStatus: TextView
    private lateinit var rvChat: RecyclerView
    private lateinit var welcomeView: View
    private lateinit var chatAdapter: ChatAdapter
    private val calendar = Calendar.getInstance()
    private var selectedDate = ""
    private var selectedTime = ""
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            Toast.makeText(
                this,
                if (granted) "Notifications enabled" else "Notification permission denied",
                Toast.LENGTH_SHORT
            ).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        applyWindowInsets()
        initializeViews()
        initializeDateTimePickers()
        initializeViewModel()
        observeViewModel()

        btnSend.setOnClickListener {
            sendMessage()
        }

        etMessage.doAfterTextChanged { updateSendButton() }

        listOf(
            R.id.btnSuggestionPlan,
            R.id.btnSuggestionEmail,
            R.id.btnSuggestionDinner
        ).forEach { id ->
            val suggestion = findViewById<Button>(id)
            suggestion.setOnClickListener {
                viewModel.sendMessage(suggestion.text.toString())
            }
        }

        val etReminderTitle = findViewById<EditText>(R.id.etReminderTitle)

        findViewById<Button>(R.id.btnSetReminder).setOnClickListener {
            scheduleSelectedReminder(etReminderTitle.text.toString().trim())
        }

        requestNotificationPermissionIfNeeded()
    }

    private fun requestNotificationPermissionIfNeeded() {

        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    private fun scheduleSelectedReminder(title: String) {

        if (title.isBlank() || selectedDate.isBlank() || selectedTime.isBlank()) {
            Toast.makeText(
                this,
                "Please enter a title, date and time",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val reminderCalendar = Calendar.getInstance()

        val dateFormat = SimpleDateFormat(
            "dd MMM yyyy hh:mm a",
            Locale.getDefault()
        )

        val reminderDateTime = dateFormat.parse(
            "$selectedDate $selectedTime"
        ) ?: return

        reminderCalendar.time = reminderDateTime

        val delay = reminderCalendar.timeInMillis -
                System.currentTimeMillis()

        if (delay <= 0) {
            Toast.makeText(
                this,
                "Please select a future date and time",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        ReminderScheduler.scheduleReminder(
            this,
            title,
            delay
        )

        Toast.makeText(
            this,
            "Reminder scheduled successfully!",
            Toast.LENGTH_LONG
        ).show()
    }

    // Keeps content clear of the system bars and the on-screen keyboard.
    private fun applyWindowInsets() {

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun initializeViews() {

        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        tvAssistantStatus = findViewById(R.id.tvAssistantStatus)
        rvChat = findViewById(R.id.rvChat)
        welcomeView = findViewById(R.id.welcomeView)

        chatAdapter = ChatAdapter(mutableListOf())

        // Anchors to the newest message, including when the keyboard opens.
        rvChat.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }

        rvChat.adapter = chatAdapter
    }

    private fun initializeDateTimePickers() {

        val btnSelectDate = findViewById<Button>(R.id.btnSelectDate)
        val btnSelectTime = findViewById<Button>(R.id.btnSelectTime)

        val tvSelectedDate = findViewById<TextView>(R.id.tvSelectedDate)
        val tvSelectedTime = findViewById<TextView>(R.id.tvSelectedTime)

        btnSelectDate.setOnClickListener {

            val datePicker = DatePickerDialog(
                this,
                { _, year, month, day ->

                    calendar.set(year, month, day)

                    selectedDate = SimpleDateFormat(
                        "dd MMM yyyy",
                        Locale.getDefault()
                    ).format(calendar.time)

                    tvSelectedDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            datePicker.datePicker.minDate = System.currentTimeMillis()
            datePicker.show()
        }

        btnSelectTime.setOnClickListener {

            val timePicker = TimePickerDialog(
                this,
                { _, hour, minute ->

                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                    calendar.set(Calendar.MINUTE, minute)

                    selectedTime = SimpleDateFormat(
                        "hh:mm a",
                        Locale.getDefault()
                    ).format(calendar.time)

                    tvSelectedTime.text = selectedTime
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false
            )

            timePicker.show()
        }
    }

    private fun initializeViewModel() {

        val repository = AssistantRepository(RetrofitClient.api)

        val factory = AssistantViewModelFactory(repository)

        viewModel = ViewModelProvider(
            this,
            factory
        )[AssistantViewModel::class.java]
    }

    private fun sendMessage() {

        val message = etMessage.text.toString().trim()

        if (message.isEmpty()) {
            Toast.makeText(
                this,
                "Please enter a message",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        viewModel.sendMessage(message)

        etMessage.text.clear()
    }

    private fun updateSendButton() {
        btnSend.isEnabled =
            !viewModel.loading.value && etMessage.text.isNotBlank()
    }

    private fun scrollToLatest() {
        val lastIndex = chatAdapter.itemCount - 1
        if (lastIndex >= 0) rvChat.scrollToPosition(lastIndex)
    }

    private fun observeViewModel() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.messages.collect { messages ->

                        welcomeView.isVisible = messages.isEmpty()
                        chatAdapter.updateMessages(messages)
                        scrollToLatest()
                    }
                }

                launch {
                    viewModel.loading.collect { isLoading ->

                        updateSendButton()
                        chatAdapter.setTyping(isLoading)
                        if (isLoading) scrollToLatest()

                        tvAssistantStatus.setText(
                            if (isLoading) R.string.status_thinking else R.string.status_ready
                        )
                        tvAssistantStatus.setTextColor(
                            ContextCompat.getColor(
                                this@MainActivity,
                                if (isLoading) R.color.primary else R.color.status_ready
                            )
                        )
                    }
                }
            }
        }
    }
}
