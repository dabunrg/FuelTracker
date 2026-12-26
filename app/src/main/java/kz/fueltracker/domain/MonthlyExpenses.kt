package kz.fueltracker.domain

import java.time.LocalDate
import java.time.YearMonth
import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.local.ServiceRecord

data class MonthExpense(val month: YearMonth, val fuel: Double, val service: Double) {
    val total: Double get() = fuel + service
}

object MonthlyExpenses {
    /** Соңғы [count] ай, ескісінен жаңасына қарай. Шығынсыз ай да 0 болып қалады. */
    fun calculate(
        fuel: List<FuelEntry>,
        service: List<ServiceRecord>,
        current: YearMonth,
        count: Int = 6,
    ): List<MonthExpense> {
        val fuelByMonth = fuel.groupBy { monthOf(it.epochDay) }
        val serviceByMonth = service.groupBy { monthOf(it.epochDay) }
        return (count - 1 downTo 0).map { back ->
            val month = current.minusMonths(back.toLong())
            MonthExpense(
                month = month,
                fuel = fuelByMonth[month].orEmpty().sumOf { it.totalCost },
                service = serviceByMonth[month].orEmpty().sumOf { it.cost },
            )
        }
    }

    private fun monthOf(epochDay: Long): YearMonth = YearMonth.from(LocalDate.ofEpochDay(epochDay))
}
