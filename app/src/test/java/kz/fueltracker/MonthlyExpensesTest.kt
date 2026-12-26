package kz.fueltracker

import java.time.LocalDate
import java.time.YearMonth
import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.domain.MonthlyExpenses
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthlyExpensesTest {
    private fun day(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day).toEpochDay()

    @Test
    fun `expenses are grouped by month and empty months stay`() {
        val fuel = listOf(
            FuelEntry(1, 1, day(2026, 1, 31), 100, 10.0, 300.0, true),
            FuelEntry(2, 1, day(2026, 2, 1), 200, 20.0, 300.0, true),
            FuelEntry(3, 1, day(2025, 2, 1), 50, 99.0, 300.0, true), // былтырғы ақпан кірмейді
        )
        val service = listOf(ServiceRecord(1, 1, ServiceType.OIL, day(2026, 2, 10), 200, 5_000.0))
        val result = MonthlyExpenses.calculate(fuel, service, YearMonth.of(2026, 2), count = 3)

        assertEquals(listOf(12, 1, 2), result.map { it.month.monthValue })
        assertEquals(listOf(0.0, 3_000.0, 11_000.0), result.map { it.total })
    }
}
