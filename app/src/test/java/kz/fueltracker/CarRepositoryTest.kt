package kz.fueltracker

import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kz.fueltracker.data.local.Car
import kz.fueltracker.data.local.CarDao
import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.local.FuelEntryDao
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.MaintenancePlan
import kz.fueltracker.data.local.ServiceDao
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.domain.ConsumptionCalculator
import kz.fueltracker.domain.DueState
import kz.fueltracker.work.WorkScheduler
import org.junit.Assert.assertEquals
import org.junit.Test

class CarRepositoryTest {
    private val cars = MutableStateFlow<List<Car>>(emptyList())
    private val fuel = MutableStateFlow<List<FuelEntry>>(emptyList())
    private val records = MutableStateFlow<List<ServiceRecord>>(emptyList())
    private val plans = MutableStateFlow<List<MaintenancePlan>>(emptyList())
    private val today = LocalDate.of(2026, 6, 1).toEpochDay()

    private val carDao = object : CarDao {
        override fun observeAll() = cars
        override suspend fun insert(car: Car): Long {
            val id = (cars.value.maxOfOrNull { it.id } ?: 0) + 1
            cars.value += car.copy(id = id)
            return id
        }
        override suspend fun update(id: Long, name: String, fuelType: FuelType, odometerKm: Int) {
            cars.value = cars.value.map {
                if (it.id == id) it.copy(name = name, fuelType = fuelType, odometerKm = odometerKm) else it
            }
        }
        override suspend fun select(id: Long) { cars.value = cars.value.map { it.copy(selected = it.id == id) } }
        override suspend fun deleteCar(id: Long) { cars.value = cars.value.filterNot { it.id == id } }
        override suspend fun deleteFuelOf(id: Long) { fuel.value = fuel.value.filterNot { it.carId == id } }
        override suspend fun deleteServiceOf(id: Long) { records.value = records.value.filterNot { it.carId == id } }
        override suspend fun deletePlansOf(id: Long) { plans.value = plans.value.filterNot { it.carId == id } }
    }
    private val fuelDao = object : FuelEntryDao {
        override fun observeAll() = fuel
        override suspend fun upsert(entry: FuelEntry) { fuel.value += entry }
        override suspend fun insertAll(entries: List<FuelEntry>) { fuel.value += entries }
        override suspend fun delete(id: Long) { fuel.value = fuel.value.filterNot { it.id == id } }
    }
    private val serviceDao = object : ServiceDao {
        override fun observeRecords() = records
        override suspend fun upsertRecord(record: ServiceRecord) { records.value += record }
        override suspend fun insertRecords(records: List<ServiceRecord>) { this@CarRepositoryTest.records.value += records }
        override suspend fun deleteRecord(id: Long) { records.value = records.value.filterNot { it.id == id } }
        override fun observePlans() = plans
        override suspend fun upsertPlan(plan: MaintenancePlan) { plans.value += plan }
    }
    private val repository = CarRepository(carDao, fuelDao, serviceDao) { today }

    private suspend fun state(type: ServiceType) =
        repository.current.first().maintenance.first { it.plan.type == type }.status.state

    @Test
    fun `first fuel entry creates the car`() = runBlocking {
        assertEquals(0L, repository.current.first().car.id)
        repository.saveFuel(FuelEntry(1, 0, today, 500, 40.0, 313.0, true))
        assertEquals(1, cars.value.size)
        assertEquals(500, repository.current.first().odometerKm)
    }

    @Test
    fun `records of different cars do not mix and are deleted with the car`() = runBlocking {
        val first = repository.saveCar(Car(name = "A"))
        repository.saveFuel(FuelEntry(1, first, today, 500, 40.0, 313.0, true))
        val second = repository.saveCar(Car(name = "B"))
        assertEquals("B", repository.current.first().car.name)
        assertEquals(0, repository.current.first().fuel.size)

        repository.deleteCar(second)
        assertEquals("A", repository.current.first().car.name)
        assertEquals(1, fuel.value.size)
        repository.deleteCar(first)
        assertEquals(0, fuel.value.size)
    }

    @Test
    fun `fuel entry moves the odometer and makes oil overdue until it is changed`() = runBlocking {
        val car = repository.saveCar(Car())
        assertEquals(DueState.NO_DATA, state(ServiceType.OIL))
        repository.saveService(ServiceRecord(1, car, ServiceType.OIL, today - 30, 50_000))
        repository.saveFuel(FuelEntry(1, car, today, 60_500, 40.0, 313.0, true))
        assertEquals(DueState.OVERDUE, state(ServiceType.OIL))

        // Басқа жөндеу май ескертуін өшірмейді
        repository.saveService(ServiceRecord(2, car, ServiceType.BRAKES, today, 60_500))
        assertEquals(DueState.OVERDUE, state(ServiceType.OIL))
        assertEquals(DueState.OK, state(ServiceType.BRAKES))
        repository.saveService(ServiceRecord(3, car, ServiceType.OIL, today, 60_500))
        assertEquals(DueState.OK, state(ServiceType.OIL))
    }

    @Test
    fun `saved plan replaces the default interval`() = runBlocking {
        val car = repository.saveCar(Car(odometerKm = 5_600))
        repository.saveService(ServiceRecord(1, car, ServiceType.OIL, today, 0))
        assertEquals(DueState.OK, state(ServiceType.OIL))
        repository.savePlan(MaintenancePlan(car, ServiceType.OIL, true, 5_000, 6))
        assertEquals(DueState.OVERDUE, state(ServiceType.OIL))
    }

    @Test
    fun `demo car has data for every chart`() = runBlocking {
        repository.addDemoCar("Demo")
        val overview = repository.current.first()
        val average = ConsumptionCalculator.calculate(overview.fuel).averageLitersPer100Km!!
        assertEquals(8.2, average, 0.2)
        assertEquals(DueState.SOON, state(ServiceType.OIL))
        assertEquals(DueState.OK, state(ServiceType.BRAKES))
    }

    @Test
    fun `reminder is scheduled for the next ten o'clock`() {
        assertEquals(60, WorkScheduler.minutesUntil(LocalDateTime.of(2026, 6, 1, 9, 0), 10))
        assertEquals(24 * 60, WorkScheduler.minutesUntil(LocalDateTime.of(2026, 6, 1, 10, 0), 10))
    }
    @Test
    fun `deleting one fuel entry keeps the others`() = runBlocking {
        val car = repository.saveCar(Car())
        repository.saveFuel(FuelEntry(1, car, today, 500, 40.0, 313.0, true))
        repository.saveFuel(FuelEntry(2, car, today, 900, 35.0, 313.0, true))
        repository.deleteFuel(1)
        assertEquals(listOf(2L), repository.current.first().fuel.map { it.id })
    }
}
