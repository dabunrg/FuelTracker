package kz.fueltracker

import android.app.Application
import android.content.Context
import androidx.room.Room
import kz.fueltracker.data.local.AppDatabase
import kz.fueltracker.data.local.Migration1To2
import kz.fueltracker.data.local.Migration2To3
import kz.fueltracker.data.remote.FuelPriceApi
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.data.repository.PriceRepository
import kz.fueltracker.work.MaintenanceNotifier
import kz.fueltracker.work.WorkScheduler

class FuelTrackerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.createChannel()
        container.scheduler.schedulePeriodicWork()
    }
}

/** Қолмен жасалған DI: объектілер бір жерде құрылады да, ViewModel мен Worker-ге беріледі. */
class AppContainer(context: Context) {
    private val database = Room.databaseBuilder(context, AppDatabase::class.java, "fueltracker.db")
        .addMigrations(Migration1To2, Migration2To3)
        .build()

    val carRepository = CarRepository(
        database.carDao(),
        database.fuelEntryDao(),
        database.serviceDao(),
    )
    val priceRepository = PriceRepository(database.fuelPriceDao(), FuelPriceApi.create())
    val carSpecDao = database.carSpecDao()
    val notifier = MaintenanceNotifier(context)
    val scheduler = WorkScheduler(context)
}
