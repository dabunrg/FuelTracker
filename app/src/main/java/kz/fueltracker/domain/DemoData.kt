package kz.fueltracker.domain

import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType

data class DemoCarPreset(
    val name: String,
    val fuelType: FuelType,
    val startOdometer: Int,
    val engineLiters: Double,
    val oilLiters: Double?,
    val oilAgoDays: Long,
    val oilAgoKm: Int,
    val station: String,
)

/** Қосымшаны бос күйінде емес, толық күйінде көрсетуге арналған ойдан құрылған дерек. */
object DemoData {
    const val START_ODOMETER = 50_000

    val fleet = listOf(
        DemoCarPreset("Toyota Camry 70", FuelType.AI_95, 76_000, 2.5, 4.5, 95, 3_800, "Helios"),
        DemoCarPreset("Hyundai Tucson", FuelType.AI_95, 58_500, 2.0, 4.3, 140, 5_200, "Qazaq Oil"),
        DemoCarPreset("Kia Sportage", FuelType.AI_95, 52_000, 2.0, 4.3, 60, 2_100, "Sinooil"),
        DemoCarPreset("Chevrolet Cobalt", FuelType.AI_92, 35_000, 1.5, 3.75, 210, 7_400, "Gasprom"),
        DemoCarPreset("Lada Vesta", FuelType.AI_95, 31_000, 1.6, 4.2, 180, 6_500, "Royal Petrol"),
        DemoCarPreset("Toyota Hilux", FuelType.DIESEL, 89_000, 2.7, 5.6, 45, 1_900, "Qazaq Oil"),
    )

    /** Мотор үлкен болса, мысалдағы шығын да көбірек. 1.6 литр - негізгі деңгей. */
    fun fuel(
        carId: Long,
        today: Long,
        engineLiters: Double = 1.6,
        fuelType: FuelType = FuelType.AI_95,
        startOdometer: Int = START_ODOMETER,
        station: String = "",
    ): List<FuelEntry> {
        val scale = 0.6 + 0.25 * engineLiters
        val firstPrice = when (fuelType) {
            FuelType.AI_92 -> 238.0
            FuelType.AI_95 -> 298.0
            FuelType.AI_98 -> 340.0
            FuelType.DIESEL -> 337.0
            FuelType.LPG -> 89.0
        }
        val distances = listOf(0, 520, 490, 560, 470, 530, 500, 545, 480, 515, 505, 540)
        val per100 = listOf(8.0, 7.9, 8.3, 7.6, 8.8, 8.1, 7.8, 8.4, 9.0, 8.6, 8.2, 7.9)
        var odometer = startOdometer
        return distances.indices.map { index ->
            odometer += distances[index]
            val liters = if (index == 0) 40.0 else distances[index] * per100[index] * scale / 100
            FuelEntry(
                carId = carId,
                epochDay = today - (distances.lastIndex - index) * 14L - 2,
                odometerKm = odometer,
                liters = Math.round(liters * 10) / 10.0,
                pricePerLiter = firstPrice + index * 1.4,
                fullTank = true,
                station = station,
            )
        }
    }

    fun service(
        carId: Long,
        today: Long,
        currentOdometer: Int = START_ODOMETER + 5_655,
        oilAgoDays: Long = 330,
        oilAgoKm: Int = 9_655,
    ) = listOf(
        ServiceRecord(
            carId = carId,
            type = ServiceType.OIL,
            epochDay = today - oilAgoDays,
            odometerKm = (currentOdometer - oilAgoKm).coerceAtLeast(1_000),
            cost = 24_000.0,
            note = "5W-30",
        ),
        ServiceRecord(
            carId = carId,
            type = ServiceType.FILTERS,
            epochDay = today - 150,
            odometerKm = (currentOdometer - 4_800).coerceAtLeast(1_000),
            cost = 9_500.0,
        ),
        ServiceRecord(
            carId = carId,
            type = ServiceType.BRAKES,
            epochDay = today - 60,
            odometerKm = (currentOdometer - 1_900).coerceAtLeast(1_000),
            cost = 38_000.0,
        ),
    )
}
