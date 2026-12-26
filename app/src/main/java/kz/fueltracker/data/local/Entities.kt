package kz.fueltracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** [apiKey] - OpenVan.camp жауабындағы кілт. */
enum class FuelType(val apiKey: String) {
    AI_92("gasoline_regular"),
    AI_95("gasoline"),
    AI_98("gasoline_premium"),
    DIESEL("diesel"),
    LPG("lpg"),
}

/**
 * ТО түрлері және жалпы қабылданған аралықтар (0 - бақыланбайды).
 * Нақты көліктің аралығын пайдаланушы өз нұсқаулығы бойынша өзгертеді.
 */
enum class ServiceType(val defaultKm: Int, val defaultMonths: Int, val enabledByDefault: Boolean = false) {
    OIL(10_000, 12, enabledByDefault = true),
    FILTERS(15_000, 12, enabledByDefault = true),
    BRAKES(30_000, 24, enabledByDefault = true),
    SPARK_PLUGS(30_000, 36),
    COOLANT(60_000, 36),
    TIRES(10_000, 6),
    BATTERY(0, 48),
    INSPECTION(0, 12),
    OTHER(0, 0),
}

@Entity(tableName = "car")
data class Car(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val fuelType: FuelType = FuelType.AI_95,
    val odometerKm: Int = 0,
    /** Экранда қазір осы көлік көрсетіледі. Бір уақытта біреуі ғана true. */
    val selected: Boolean = false,
)

/** Пайдаланушы өзгерткен ТО жоспары. Кестеде жоқ түр үшін [ServiceType] ішіндегі әдепкі мән алынады. */
@Entity(tableName = "maintenance_plans", primaryKeys = ["carId", "type"])
data class MaintenancePlan(
    val carId: Long,
    val type: ServiceType,
    val enabled: Boolean = type.enabledByDefault,
    val intervalKm: Int = type.defaultKm,
    val intervalMonths: Int = type.defaultMonths,
)

/** Күн epochDay түрінде сақталады: сағаттық белдеу ауысса да күн жылжымайды. */
@Entity(tableName = "fuel_entries")
data class FuelEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val epochDay: Long,
    val odometerKm: Int,
    val liters: Double,
    val pricePerLiter: Double,
    val fullTank: Boolean,
    val station: String = "",
) {
    val totalCost: Double get() = liters * pricePerLiter
}

@Entity(tableName = "service_records")
data class ServiceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val type: ServiceType,
    val epochDay: Long,
    val odometerKm: Int,
    val cost: Double = 0.0,
    val note: String = "",
)

/** Соңғы сәтті жүктелген баға. Интернет жоқ кезде экран осы кестені көрсетеді. */
@Entity(tableName = "fuel_prices")
data class FuelPrice(
    @PrimaryKey val fuelType: FuelType,
    val price: Double,
    val change: Double?,
    val currency: String,
    /** Дереккөз бағаны жинаған уақыт (ISO-8601). */
    val sourceUpdatedAt: String,
    /** Біз жүктеп алған уақыт. */
    val savedAtMillis: Long,
)

/** Күніне бір нүкте: API тарихты бермейді, сондықтан оны өзіміз жинаймыз. */
@Entity(tableName = "price_history", primaryKeys = ["fuelType", "epochDay"])
data class PricePoint(
    val fuelType: FuelType,
    val epochDay: Long,
    val price: Double,
)
