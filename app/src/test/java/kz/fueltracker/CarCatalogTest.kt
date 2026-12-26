package kz.fueltracker

import kz.fueltracker.data.local.FuelType
import kz.fueltracker.domain.CarCatalog
import kz.fueltracker.domain.ConsumptionCalculator
import kz.fueltracker.domain.DemoData
import kz.fueltracker.domain.OilChangeCost
import kz.fueltracker.domain.OilVolume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarCatalogTest {
    @Test
    fun `catalog has at least twenty different cars with known oil amount`() {
        assertTrue(CarCatalog.models.size >= 20)
        assertEquals(CarCatalog.models.size, CarCatalog.models.map { it.name }.toSet().size)
        CarCatalog.models.forEach { assertTrue(it.name, OilVolume.resolve(it.engineLiters, it.oilLiters) != null) }
    }

    @Test
    fun `search ignores case and word order`() {
        assertEquals(listOf("Chevrolet Cobalt"), CarCatalog.search(" cobalt chev ").map { it.name })
        assertEquals(CarCatalog.models.size, CarCatalog.search("").size)
        assertTrue(CarCatalog.search("ferrari").isEmpty())
    }

    @Test
    fun `bigger engine never needs less oil`() {
        val amounts = listOf(1.2, 1.6, 1.8, 2.0, 2.5, 3.0, 5.7).map { OilVolume.byEngine(it)!! }
        assertEquals(amounts.map { it.maxLiters }.sorted(), amounts.map { it.maxLiters })
        assertEquals(4.0, OilVolume.byEngine(1.6)!!.maxLiters, 0.0)
        assertEquals(5.0, OilVolume.byEngine(2.0)!!.maxLiters, 0.0)
        assertNull(OilVolume.byEngine(0.0))
    }

    @Test
    fun `manual amount wins over the estimate`() {
        val amount = OilVolume.resolve(2.5, 4.5)!!
        assertTrue(amount.exact)
        assertEquals(4.5, amount.maxLiters, 0.0)
    }

    @Test
    fun `oil change cost adds filter and work`() {
        assertEquals(29_500.0, OilChangeCost.total(4.0, 5_000.0, 3_500.0, 6_000.0), 0.0)
    }

    @Test
    fun `example of a bigger engine uses more fuel`() {
        fun average(engine: Double) =
            ConsumptionCalculator.calculate(DemoData.fuel(1, 20_000, engine, FuelType.AI_92)).averageLitersPer100Km!!
        assertTrue(average(2.5) > average(1.5))
    }
}
