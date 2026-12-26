package kz.fueltracker

import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.domain.ConsumptionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConsumptionCalculatorTest {
    private fun entry(id: Long, km: Int, liters: Double, full: Boolean = true, price: Double = 300.0) =
        FuelEntry(id, carId = 1, epochDay = id, odometerKm = km, liters = liters, pricePerLiter = price, fullTank = full)

    @Test
    fun `no entries or a single full tank gives no consumption`() {
        assertNull(ConsumptionCalculator.calculate(emptyList()).averageLitersPer100Km)
        assertNull(ConsumptionCalculator.calculate(listOf(entry(1, 1000, 40.0))).averageLitersPer100Km)
    }

    @Test
    fun `first full tank is only the starting point`() {
        val stats = ConsumptionCalculator.calculate(listOf(entry(1, 1000, 99.0), entry(2, 1500, 40.0)))
        assertEquals(8.0, stats.averageLitersPer100Km!!, 0.001)
        assertEquals(24.0, stats.costPerKm!!, 0.001) // 40 л * 300 / 500 км
    }

    @Test
    fun `partial fills are added to the next full tank`() {
        val stats = ConsumptionCalculator.calculate(
            listOf(entry(1, 1000, 40.0), entry(2, 1200, 10.0, full = false), entry(3, 1500, 30.0)),
        )
        assertEquals(1, stats.segments.size)
        assertEquals(8.0, stats.averageLitersPer100Km!!, 0.001)
    }

    @Test
    fun `trailing partial fill does not change the average`() {
        val stats = ConsumptionCalculator.calculate(
            listOf(entry(1, 1000, 40.0), entry(2, 1500, 40.0), entry(3, 1600, 20.0, full = false)),
        )
        assertEquals(8.0, stats.averageLitersPer100Km!!, 0.001)
    }

    @Test
    fun `average is weighted by distance`() {
        val stats = ConsumptionCalculator.calculate(
            listOf(entry(1, 0, 40.0), entry(2, 100, 10.0), entry(3, 1000, 63.0)),
        )
        // 73 л / 1000 км = 7.3; қарапайым орташа (10 + 7) / 2 = 8.5 болар еді
        assertEquals(7.3, stats.averageLitersPer100Km!!, 0.001)
        assertEquals(7.0, stats.lastLitersPer100Km!!, 0.001)
    }

    @Test
    fun `input order and equal odometer do not break the result`() {
        val stats = ConsumptionCalculator.calculate(
            listOf(entry(3, 1500, 35.0), entry(1, 1000, 40.0), entry(2, 1000, 5.0)),
        )
        assertEquals(8.0, stats.averageLitersPer100Km!!, 0.001)
    }
}
