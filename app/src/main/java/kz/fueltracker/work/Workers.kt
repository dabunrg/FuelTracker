package kz.fueltracker.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kz.fueltracker.FuelTrackerApp
import kz.fueltracker.data.repository.RefreshResult

/** Барлық көліктің ТО мерзімін күн сайын тексереді. Қосымша жабық тұрса да, телефон қайта қосылса да жұмыс істейді. */
class MaintenanceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FuelTrackerApp).container
        container.carRepository.overviews.first().forEach(container.notifier::show)
        return Result.success()
    }
}

/** Бағаны фонда жаңартады. Уақытша қате болса, WorkManager кейінірек қайталайды. */
class PriceSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FuelTrackerApp).container
        return when (container.priceRepository.refresh()) {
            RefreshResult.SUCCESS -> Result.success()
            RefreshResult.BAD_RESPONSE -> Result.failure()
            else -> if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
