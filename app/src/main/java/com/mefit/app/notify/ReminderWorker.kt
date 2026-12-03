package com.mefit.app.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mefit.app.data.LocalStore
import com.mefit.app.domain.Reminders
import java.time.LocalDate
import java.time.LocalDateTime

/** Runs about once an hour: works out which reminders are due and shows each one once. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val store = LocalStore(ctx)
        val settings = store.loadSettings()
        if (!settings.notificationsEnabled) return Result.success()
        val sent = ctx.getSharedPreferences("mefit_notify", Context.MODE_PRIVATE)
        Notifier.createChannel(ctx)

        val notices = Reminders.due(
            now = LocalDateTime.now(),
            settings = settings,
            plans = store.loadPlans(),
            logs = store.loadLogs(),
            weights = store.loadWeights(),
            alreadySent = { key -> sent.contains(key) },
        )
        if (notices.isNotEmpty()) {
            val edit = sent.edit()
            notices.forEach { Notifier.show(ctx, it); edit.putLong(it.key, System.currentTimeMillis()) }
            // Forget keys older than 60 days so the file stays small.
            val cutoff = System.currentTimeMillis() - 60L * 24 * 3600 * 1000
            sent.all.forEach { (k, v) -> if (v is Long && v < cutoff) edit.remove(k) }
            edit.apply()
        }
        return Result.success()
    }
}
