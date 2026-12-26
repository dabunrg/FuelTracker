package kz.fueltracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {
    @Query("SELECT * FROM car ORDER BY name")
    fun observeAll(): Flow<List<Car>>

    @Insert
    suspend fun insert(car: Car): Long

    @Query("UPDATE car SET name = :name, fuelType = :fuelType, odometerKm = :odometerKm WHERE id = :id")
    suspend fun update(id: Long, name: String, fuelType: FuelType, odometerKm: Int)

    /** Бір сұраумен бәрін жаңартады, сондықтан екі көлік қатар таңдалып қалмайды. */
    @Query("UPDATE car SET selected = (id = :id)")
    suspend fun select(id: Long)

    @Query("DELETE FROM car WHERE id = :id")
    suspend fun deleteCar(id: Long)

    @Query("DELETE FROM fuel_entries WHERE carId = :id")
    suspend fun deleteFuelOf(id: Long)

    @Query("DELETE FROM service_records WHERE carId = :id")
    suspend fun deleteServiceOf(id: Long)

    @Query("DELETE FROM maintenance_plans WHERE carId = :id")
    suspend fun deletePlansOf(id: Long)

    /** Транзакция: не бәрі өшеді, не ештеңе өшпейді. */
    @Transaction
    suspend fun deleteWithRecords(id: Long) {
        deleteFuelOf(id)
        deleteServiceOf(id)
        deletePlansOf(id)
        deleteCar(id)
    }
}

@Dao
interface FuelEntryDao {
    @Query("SELECT * FROM fuel_entries ORDER BY epochDay DESC, odometerKm DESC, id DESC")
    fun observeAll(): Flow<List<FuelEntry>>

    @Upsert
    suspend fun upsert(entry: FuelEntry)

    @Insert
    suspend fun insertAll(entries: List<FuelEntry>)

    @Query("DELETE FROM fuel_entries WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM service_records ORDER BY epochDay DESC, odometerKm DESC, id DESC")
    fun observeRecords(): Flow<List<ServiceRecord>>

    @Upsert
    suspend fun upsertRecord(record: ServiceRecord)

    @Insert
    suspend fun insertRecords(records: List<ServiceRecord>)

    @Query("DELETE FROM service_records WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("SELECT * FROM maintenance_plans")
    fun observePlans(): Flow<List<MaintenancePlan>>

    @Upsert
    suspend fun upsertPlan(plan: MaintenancePlan)
}

@Dao
interface FuelPriceDao {
    @Query("SELECT * FROM fuel_prices")
    fun observeAll(): Flow<List<FuelPrice>>

    @Query("SELECT * FROM price_history ORDER BY epochDay")
    fun observeHistory(): Flow<List<PricePoint>>

    @Upsert
    suspend fun upsertPrices(prices: List<FuelPrice>)

    @Upsert
    suspend fun upsertHistory(points: List<PricePoint>)

    @Transaction
    suspend fun save(prices: List<FuelPrice>, points: List<PricePoint>) {
        upsertPrices(prices)
        upsertHistory(points)
    }
}
