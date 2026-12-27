package kz.fueltracker.data.repository

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kz.fueltracker.data.local.Car
import kz.fueltracker.data.local.CarDao
import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.local.FuelEntryDao
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.MaintenancePlan
import kz.fueltracker.data.local.ServiceDao
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.domain.DemoCarPreset
import kz.fueltracker.domain.DemoData
import kz.fueltracker.domain.DueStatus
import kz.fueltracker.domain.MaintenanceEvaluator

/** Бір ТО түрі: жоспары және қазіргі жағдайы. */
data class MaintenanceItem(val plan: MaintenancePlan, val status: DueStatus)

/** Бір көлік туралы экрандарға керектің бәрі. */
data class CarOverview(
    val car: Car = Car(),
    val fuel: List<FuelEntry> = emptyList(),
    val service: List<ServiceRecord> = emptyList(),
    val odometerKm: Int = 0,
    val maintenance: List<MaintenanceItem> = emptyList(),
)

class CarRepository(
    private val carDao: CarDao,
    private val fuelDao: FuelEntryDao,
    private val serviceDao: ServiceDao,
    private val today: () -> Long = { LocalDate.now().toEpochDay() },
) {
    val cars: Flow<List<Car>> = carDao.observeAll()

    /** Барлық көлік. WorkManager осыны тексереді. */
    val overviews: Flow<List<CarOverview>> = combine(
        cars,
        fuelDao.observeAll(),
        serviceDao.observeRecords(),
        serviceDao.observePlans(),
    ) { cars, fuel, service, plans ->
        cars.map { car ->
            buildOverview(
                car,
                fuel.filter { it.carId == car.id },
                service.filter { it.carId == car.id },
                plans.filter { it.carId == car.id },
            )
        }
    }

    /** Таңдалған көлік. Әлі көлік қосылмаса, id = 0 болатын бос көлік. */
    val current: Flow<CarOverview> = overviews.map { all ->
        all.find { it.car.selected } ?: all.firstOrNull() ?: buildOverview(Car(), emptyList(), emptyList(), emptyList())
    }

    private fun buildOverview(
        car: Car,
        fuel: List<FuelEntry>,
        service: List<ServiceRecord>,
        plans: List<MaintenancePlan>,
    ): CarOverview {
        // Ағымдағы жүрілген жол - кез келген жерде енгізілген ең үлкен көрсеткіш
        val odometer = maxOf(
            car.odometerKm,
            fuel.maxOfOrNull { it.odometerKm } ?: 0,
            service.maxOfOrNull { it.odometerKm } ?: 0,
        )
        val items = ServiceType.entries.filter { it != ServiceType.OTHER }.map { type ->
            val plan = plans.find { it.type == type } ?: MaintenancePlan(car.id, type)
            val last = service.filter { it.type == type }.maxByOrNull { it.odometerKm }
            val status = MaintenanceEvaluator.evaluate(
                lastOdometerKm = last?.odometerKm,
                lastEpochDay = last?.epochDay,
                currentOdometerKm = odometer,
                todayEpochDay = today(),
                intervalKm = plan.intervalKm,
                intervalMonths = plan.intervalMonths,
            )
            MaintenanceItem(plan, status)
        }
        return CarOverview(car, fuel, service, odometer, items)
    }

    /** id = 0 болса жаңа көлік қосып, бірден соны таңдайды. */
    suspend fun saveCar(car: Car): Long {
        if (car.id != 0L) {
            carDao.update(car.id, car.name, car.fuelType, car.odometerKm)
            return car.id
        }
        val id = carDao.insert(car)
        carDao.select(id)
        return id
    }

    suspend fun selectCar(id: Long) = carDao.select(id)
    suspend fun deleteCar(id: Long) = carDao.deleteWithRecords(id)

    /** Пайдаланушы көлікті баптамай-ақ бірден құю қоса алады: көлік өзі құрылады. */
    private suspend fun carIdOrCreate(id: Long): Long {
        if (id != 0L) return id
        val existing = current.first().car.id
        return if (existing != 0L) existing else saveCar(Car())
    }

    suspend fun saveFuel(entry: FuelEntry) = fuelDao.upsert(entry.copy(carId = carIdOrCreate(entry.carId)))
    suspend fun deleteFuel(id: Long) = fuelDao.delete(id)

    suspend fun saveService(record: ServiceRecord) =
        serviceDao.upsertRecord(record.copy(carId = carIdOrCreate(record.carId)))

    suspend fun deleteService(id: Long) = serviceDao.deleteRecord(id)
    suspend fun savePlan(plan: MaintenancePlan) = serviceDao.upsertPlan(plan.copy(carId = carIdOrCreate(plan.carId)))

    suspend fun addDemoCar(
        name: String,
        fuelType: FuelType = FuelType.AI_95,
        engineLiters: Double = 1.6,
    ): Long {
        val id = saveCar(Car(name = name, fuelType = fuelType, odometerKm = DemoData.START_ODOMETER))
        fuelDao.insertAll(DemoData.fuel(id, today(), engineLiters, fuelType))
        serviceDao.insertRecords(DemoData.service(id, today()))
        return id
    }

    suspend fun addDemoFleet(): List<Pair<Long, DemoCarPreset>> {
        val t = today()
        val existingNames = cars.first().map { it.name }.toSet()
        return DemoData.fleet.filter { it.name !in existingNames }.map { preset ->
            val fuel = DemoData.fuel(0, t, preset.engineLiters, preset.fuelType, preset.startOdometer, preset.station)
            val maxOdo = fuel.maxOfOrNull { it.odometerKm } ?: preset.startOdometer
            val id = saveCar(Car(name = preset.name, fuelType = preset.fuelType, odometerKm = maxOdo))
            fuelDao.insertAll(fuel.map { it.copy(carId = id) })
            serviceDao.insertRecords(DemoData.service(id, t, maxOdo, preset.oilAgoDays, preset.oilAgoKm))
            id to preset
        }
    }
}
