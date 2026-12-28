package com.sonali.aipersonalassistant.data.worker

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun scheduleReminder(
        context: Context,
        title: String,
        delayMillis: Long
    ) {

        val inputData = Data.Builder()
            .putString("title", title)
            .build()

        val reminderWork =
            OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInputData(inputData)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()

        WorkManager.getInstance(context)
            .enqueue(reminderWork)
    }
}
