package kz.fueltracker.domain

import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType

/** Қосымшаны бос күйінде емес, толық күйінде көрсетуге арналған ойдан құрылған дерек. */
object DemoData {
    const val START_ODOMETER = 50_000

    /** Мотор үлкен болса, мысалдағы шығын да көбірек. 1.6 литр - негізгі деңгей. */
    fun fuel(
        carId: Long,
        today: Long,
        engineLiters: Double = 1.6,
        fuelType: FuelType = FuelType.AI_95,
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
        var odometer = START_ODOMETER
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
            )
        }
    }

    fun service(carId: Long, today: Long) = listOf(
        ServiceRecord(carId = carId, type = ServiceType.OIL, epochDay = today - 330, odometerKm = 46_000, cost = 24_000.0),
        ServiceRecord(carId = carId, type = ServiceType.FILTERS, epochDay = today - 150, odometerKm = 50_300, cost = 9_500.0),
        ServiceRecord(carId = carId, type = ServiceType.BRAKES, epochDay = today - 60, odometerKm = 53_500, cost = 38_000.0),
    )
}
