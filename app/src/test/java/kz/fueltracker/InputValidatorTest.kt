package kz.fueltracker

import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.domain.FuelForm
import kz.fueltracker.domain.FuelFormMath
import kz.fueltracker.domain.InputError
import kz.fueltracker.domain.InputValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputValidatorTest {
    private val today = 100L
    private val valid = FuelForm(epochDay = 50, odometer = "1500", liters = "40,5", price = "313.2")
    private val existing = listOf(
        FuelEntry(1, 1, 40, 1000, 40.0, 300.0, true),
        FuelEntry(2, 1, 60, 2000, 40.0, 300.0, true),
    )

    @Test
    fun `comma and dot are both accepted`() {
        assertEquals(45.5, InputValidator.parseDecimal("45,5")!!, 0.0)
        assertEquals(45.5, InputValidator.parseDecimal(" 45.5 ")!!, 0.0)
        assertNull(InputValidator.parseDecimal("NaN"))
        assertNull(InputValidator.parseDecimal("abc"))
    }

    @Test
    fun `valid form becomes an entry`() {
        assertEquals(emptySet<InputError>(), InputValidator.validateFuel(valid, existing, today))
        assertEquals(40.5, InputValidator.toEntry(valid).liters, 0.0)
    }

    @Test
    fun `empty form reports every field`() {
        val errors = InputValidator.validateFuel(FuelForm(epochDay = 101), existing, today)
        assertEquals(
            setOf(InputError.ODOMETER, InputError.LITERS, InputError.PRICE, InputError.FUTURE_DATE),
            errors,
        )
    }

    @Test
    fun `odometer must fit between neighbouring dates`() {
        val expected = setOf(InputError.ODOMETER_ORDER)
        assertEquals(expected, InputValidator.validateFuel(valid.copy(odometer = "900"), existing, today))
        assertEquals(expected, InputValidator.validateFuel(valid.copy(odometer = "2100"), existing, today))
    }

    @Test
    fun `total and liters are calculated from each other`() {
        val withLiters = FuelFormMath.withLiters(FuelForm(epochDay = 1, price = "300"), "40")
        assertEquals("12000", withLiters.total)
        assertEquals("33.33", FuelFormMath.withTotal(withLiters, "10000").liters)
        assertEquals("", FuelFormMath.withPrice(withLiters, "").total)
        assertEquals("", FuelFormMath.withTotal(FuelForm(epochDay = 1), "10000").liters)
    }

    @Test
    fun `edited entry is not compared with itself`() {
        val form = valid.copy(id = 2, epochDay = 70, odometer = "1900")
        assertEquals(emptySet<InputError>(), InputValidator.validateFuel(form, existing, today))
    }
}
