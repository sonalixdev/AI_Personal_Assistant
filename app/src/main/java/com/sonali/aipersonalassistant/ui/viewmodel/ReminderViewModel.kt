package com.sonali.aipersonalassistant.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.sonali.aipersonalassistant.data.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

enum class ReminderResult { SCHEDULED, MISSING_DETAILS, NOT_IN_FUTURE }

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val scheduler: ReminderScheduler
) : ViewModel() {

    // The date and time are in the formats shown on screen: "dd MMM yyyy" and "hh:mm a".
    fun schedule(title: String, date: String, time: String): ReminderResult {

        if (title.isBlank() || date.isBlank() || time.isBlank()) {
            return ReminderResult.MISSING_DETAILS
        }

        val dueAt = SimpleDateFormat("dd MMM yyyy hh:mm a", Locale.getDefault())
            .parse("$date $time")
            ?: return ReminderResult.MISSING_DETAILS

        val delay = dueAt.time - System.currentTimeMillis()
        if (delay <= 0) return ReminderResult.NOT_IN_FUTURE

        scheduler.scheduleReminder(title, delay)
        return ReminderResult.SCHEDULED
    }
}
