package kz.fueltracker.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Көліктің моторы туралы дерек. Бөлек кестеде: толтыру міндетті емес. */
@Entity(tableName = "car_specs")
data class CarSpec(
    @PrimaryKey val carId: Long,
    /** 0 - белгісіз. */
    val engineLiters: Double = 0.0,
    /** Нұсқаулықтағы май мөлшері. null болса, көлем бойынша шамаланады. */
    val oilLiters: Double? = null,
)

@Dao
interface CarSpecDao {
    @Query("SELECT * FROM car_specs")
    fun observeAll(): Flow<List<CarSpec>>

    @Upsert
    suspend fun upsert(spec: CarSpec)

    @Query("DELETE FROM car_specs WHERE carId = :carId")
    suspend fun delete(carId: Long)
}
