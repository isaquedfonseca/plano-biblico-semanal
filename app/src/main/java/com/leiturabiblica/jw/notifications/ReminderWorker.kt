package com.leiturabiblica.jw.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.leiturabiblica.jw.BibleApp
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as BibleApp
        val prefs = app.userPreferences.prefsFlow.first()

        val today = LocalDate.now()
        val todayReadings = app.repository.getTodayReadingsForActivePlan(prefs.activePlanId, today)
        val pending = todayReadings.filter { !it.isCompleted }

        if (pending.isNotEmpty()) {
            val passagesText = pending.joinToString(" · ") { it.toPassage().formatPt() }
            NotificationHelper.showReadingReminder(
                context = applicationContext,
                title = "Leitura Bíblica de Hoje",
                body = "$passagesText — Toque para abrir na Bíblia de Estudo do JW Library."
            )
        } else if (todayReadings.isEmpty()) {
            NotificationHelper.showReadingReminder(
                context = applicationContext,
                title = "Plano Bíblico Semanal",
                body = "Verifique o seu plano de leitura para hoje."
            )
        }

        if (prefs.reminderEnabled) {
            ReminderScheduler.scheduleDaily(
                context = applicationContext,
                hour = prefs.reminderHour,
                minute = prefs.reminderMinute
            )
        }
        return Result.success()
    }
}
