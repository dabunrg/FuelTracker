package kz.fueltracker.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class WorkScheduler(private val context: Context) {

    /** KEEP: қосымша әр ашылғанда кесте қайта басталмайды. */
    fun schedulePeriodicWork() {
        val reminderWork = PeriodicWorkRequestBuilder<MaintenanceWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(minutesUntil(LocalDateTime.now(), REMINDER_HOUR), TimeUnit.MINUTES)
            .build()
        val priceWork = PeriodicWorkRequestBuilder<PriceSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()

        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork("oil_reminder") // 1-нұсқадан қалған жұмыс
        workManager.enqueueUniquePeriodicWork("maintenance", ExistingPeriodicWorkPolicy.KEEP, reminderWork)
        workManager.enqueueUniquePeriodicWork("price_sync", ExistingPeriodicWorkPolicy.KEEP, priceWork)
    }

    /** Жаңа жазбадан кейін келесі күнді күтпей тексеру. Қорғауда көрсетуге де ыңғайлы. */
    fun checkNow() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "maintenance_now",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<MaintenanceWorker>().build(),
        )
    }

    companion object {
        const val REMINDER_HOUR = 10

        /** Келесі [hour]:00-ге дейінгі минут. */
        fun minutesUntil(now: LocalDateTime, hour: Int): Long {
            val todayAt = now.toLocalDate().atTime(hour, 0)
            val next = if (now.isBefore(todayAt)) todayAt else todayAt.plusDays(1)
            return Duration.between(now, next).toMinutes()
        }
    }
}
