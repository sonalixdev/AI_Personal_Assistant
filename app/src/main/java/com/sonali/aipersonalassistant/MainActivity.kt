package com.sonali.aipersonalassistant

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.sonali.aipersonalassistant.data.local.ChatStore
import com.sonali.aipersonalassistant.data.remote.RetrofitClient
import com.sonali.aipersonalassistant.data.repository.AssistantRepository
import com.sonali.aipersonalassistant.data.worker.ReminderScheduler
import com.sonali.aipersonalassistant.ui.adapter.ChatAdapter
import com.sonali.aipersonalassistant.ui.adapter.HistoryAdapter
import com.sonali.aipersonalassistant.ui.adapter.HistoryItem
import com.sonali.aipersonalassistant.ui.viewmodel.AssistantViewModel
import com.sonali.aipersonalassistant.ui.viewmodel.AssistantViewModelFactory
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: AssistantViewModel

    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button
    private lateinit var btnNewChat: Button
    private lateinit var btnHistory: Button
    private lateinit var tvAssistantStatus: TextView
    private lateinit var rvChat: RecyclerView
    private lateinit var welcomeView: View
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var historyAdapter: HistoryAdapter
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
        initializeHistoryDrawer()
        initializeDateTimePickers()
        initializeViewModel()
        observeViewModel()

        btnSend.setOnClickListener {
            sendMessage()
        }

        btnNewChat.setOnClickListener { viewModel.startNewChat() }
        btnHistory.setOnClickListener { drawerLayout.openDrawer(GravityCompat.START) }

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

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.historyDrawer)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, 0, bars.bottom)
            insets
        }
    }

    private fun initializeHistoryDrawer() {

        drawerLayout = findViewById(R.id.drawerLayout)

        historyAdapter = HistoryAdapter(
            onClick = { chatId ->
                viewModel.openChat(chatId)
                // Let the chat draw behind the drawer first, so the slide stays smooth.
                drawerLayout.postOnAnimation {
                    drawerLayout.post { drawerLayout.closeDrawer(GravityCompat.START) }
                }
            },
            onDelete = ::confirmDelete
        )

        findViewById<RecyclerView>(R.id.rvHistory).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = historyAdapter
            (itemAnimator as? DefaultItemAnimator)?.supportsChangeAnimations = false
        }

        val closeOnBack = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                drawerLayout.closeDrawer(GravityCompat.START)
            }
        }
        onBackPressedDispatcher.addCallback(this, closeOnBack)

        drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {

            override fun onDrawerOpened(drawerView: View) {
                closeOnBack.isEnabled = true
            }

            override fun onDrawerClosed(drawerView: View) {
                closeOnBack.isEnabled = false
            }

            override fun onDrawerStateChanged(newState: Int) {
                if (newState != DrawerLayout.STATE_IDLE) hideKeyboard()
            }
        })

        // The drawer can already be open after a rotation.
        drawerLayout.doOnLayout {
            closeOnBack.isEnabled = drawerLayout.isDrawerOpen(GravityCompat.START)
        }
    }

    private fun confirmDelete(chat: HistoryItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_chat_question)
            .setMessage(getString(R.string.delete_chat_message, chat.title))
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteChat(chat.chatId) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun copyMessage(text: String) {
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text))

        // Android 13 and later show their own confirmation.
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, R.string.message_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun hideKeyboard() {
        etMessage.clearFocus()
        WindowCompat.getInsetsController(window, etMessage)
            .hide(WindowInsetsCompat.Type.ime())
    }

    private fun initializeViews() {

        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        btnNewChat = findViewById(R.id.btnNewChat)
        btnHistory = findViewById(R.id.btnHistory)
        tvAssistantStatus = findViewById(R.id.tvAssistantStatus)
        rvChat = findViewById(R.id.rvChat)
        welcomeView = findViewById(R.id.welcomeView)

        chatAdapter = ChatAdapter(this, mutableListOf(), ::copyMessage)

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

        val factory = AssistantViewModelFactory(
            repository,
            ChatStore(this)
        )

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
        val state = viewModel.uiState.value
        btnSend.isEnabled =
            !state.isReplying && !state.isRestoring && etMessage.text.isNotBlank()
    }

    private fun scrollToLatest() {
        val lastIndex = chatAdapter.itemCount - 1
        if (lastIndex >= 0) rvChat.scrollToPosition(lastIndex)
    }

    private fun observeViewModel() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    combine(viewModel.history, viewModel.uiState) { chats, state ->
                        chats.map { chat ->
                            HistoryItem(
                                chatId = chat.sessionId,
                                title = chat.messages.firstOrNull()?.message.orEmpty()
                                    .replace('\n', ' ')
                                    .take(60),
                                isOpen = chat.sessionId == state.chatId
                            )
                        }
                    }.collect { items ->
                        historyAdapter.submitList(items)
                        findViewById<View>(R.id.tvNoChats).isVisible = items.isEmpty()
                    }
                }

                launch {
                    viewModel.uiState.collect { state ->

                        val isLoading = state.isReplying

                        // Hidden while restoring, so it does not flash before a saved chat.
                        welcomeView.isVisible =
                            state.messages.isEmpty() && !state.isRestoring
                        chatAdapter.show(state.chatId, state.messages, isLoading)
                        scrollToLatest()
                        updateSendButton()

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
