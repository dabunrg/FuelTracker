package kz.fueltracker

import java.time.LocalDate
import kz.fueltracker.domain.DueState
import kz.fueltracker.domain.MaintenanceEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MaintenanceEvaluatorTest {
    private val changed = LocalDate.of(2026, 1, 10)

    private fun evaluate(currentKm: Int, today: LocalDate = changed.plusMonths(1), km: Int = 10_000, months: Int = 12) =
        MaintenanceEvaluator.evaluate(50_000, changed.toEpochDay(), currentKm, today.toEpochDay(), km, months)

    @Test
    fun `no record means no data`() {
        assertEquals(DueState.NO_DATA, MaintenanceEvaluator.evaluate(null, null, 1, 1, 10_000, 12).state)
        assertEquals(DueState.NO_DATA, evaluate(50_100, km = 0, months = 0).state)
    }

    @Test
    fun `state changes at distance limits`() {
        assertEquals(DueState.OK, evaluate(58_999).state)
        assertEquals(DueState.SOON, evaluate(59_000).state)
        assertEquals(DueState.SOON, evaluate(59_999).state)
        assertEquals(DueState.OVERDUE, evaluate(60_000).state)
        assertEquals(-200, evaluate(60_200).remainingKm)
    }

    @Test
    fun `state changes at time limits even with little mileage`() {
        val due = LocalDate.of(2027, 1, 10)
        assertEquals(DueState.OK, evaluate(50_100, due.minusDays(15)).state)
        assertEquals(DueState.SOON, evaluate(50_100, due.minusDays(14)).state)
        assertEquals(DueState.OVERDUE, evaluate(50_100, due).state)
    }

    @Test
    fun `zero interval switches the condition off`() {
        val timeOnly = evaluate(500_000, km = 0)
        assertEquals(DueState.OK, timeOnly.state)
        assertNull(timeOnly.remainingKm)
        val distanceOnly = evaluate(50_100, changed.plusYears(9), months = 0)
        assertEquals(DueState.OK, distanceOnly.state)
        assertNull(distanceOnly.remainingDays)
    }

    @Test
    fun `used fraction follows the faster limit`() {
        assertEquals(0.8f, evaluate(58_000).usedFraction, 0.001f)
        assertEquals(1f, evaluate(70_000).usedFraction, 0f)
    }
}
