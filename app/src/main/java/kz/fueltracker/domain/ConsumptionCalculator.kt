package kz.fueltracker.domain

import kz.fueltracker.data.local.FuelEntry

/** Екі толық бак арасындағы аралық. */
data class ConsumptionSegment(
    val endEntryId: Long,
    val endEpochDay: Long,
    val distanceKm: Int,
    val liters: Double,
    val cost: Double,
) {
    val litersPer100Km: Double get() = liters * 100 / distanceKm
}

data class ConsumptionStats(
    val segments: List<ConsumptionSegment> = emptyList(),
    val averageLitersPer100Km: Double? = null,
    val lastLitersPer100Km: Double? = null,
    val costPerKm: Double? = null,
    val trackedDistanceKm: Int = 0,
)

/**
 * «Толық бактан толық бакқа» әдісі.
 *
 * Бірінші толық бак - есептің басы: оның литрі алдыңғы жолға жұмсалған, сондықтан есепке кірмейді.
 * Содан кейінгі барлық құю (жартылай құю да) келесі толық бакқа дейін қосылады.
 * Орташа мән аралықтардың орташасы емес: барлық литр / барлық жол.
 */
object ConsumptionCalculator {

    fun calculate(entries: List<FuelEntry>): ConsumptionStats {
        val segments = mutableListOf<ConsumptionSegment>()
        var startOdometer: Int? = null
        var liters = 0.0
        var cost = 0.0

        for (entry in entries.sortedWith(compareBy({ it.odometerKm }, { it.epochDay }, { it.id }))) {
            val start = startOdometer
            if (start == null) {
                if (entry.fullTank) startOdometer = entry.odometerKm
                continue
            }
            liters += entry.liters
            cost += entry.totalCost
            val distance = entry.odometerKm - start
            if (entry.fullTank && distance > 0) {
                segments += ConsumptionSegment(entry.id, entry.epochDay, distance, liters, cost)
                startOdometer = entry.odometerKm
                liters = 0.0
                cost = 0.0
            }
        }

        if (segments.isEmpty()) return ConsumptionStats()
        val distance = segments.sumOf { it.distanceKm }
        return ConsumptionStats(
            segments = segments,
            averageLitersPer100Km = segments.sumOf { it.liters } * 100 / distance,
            lastLitersPer100Km = segments.last().litersPer100Km,
            costPerKm = segments.sumOf { it.cost } / distance,
            trackedDistanceKm = distance,
        )
    }
}
