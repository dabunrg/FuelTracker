package kz.fueltracker

import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kz.fueltracker.data.local.FuelPrice
import kz.fueltracker.data.local.FuelPriceDao
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.PricePoint
import kz.fueltracker.data.remote.FuelPriceApi
import kz.fueltracker.data.repository.PriceRepository
import kz.fueltracker.data.repository.RefreshResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceRepositoryTest {
    private class FakeDao : FuelPriceDao {
        val table = MutableStateFlow<List<FuelPrice>>(emptyList())
        override fun observeAll() = table
        val points = MutableStateFlow<List<PricePoint>>(emptyList())
        override fun observeHistory() = points
        override suspend fun upsertHistory(points: List<PricePoint>) {
            val keys = points.map { it.fuelType to it.epochDay }.toSet()
            this.points.value = this.points.value.filterNot { (it.fuelType to it.epochDay) in keys } + points
        }
        override suspend fun upsertPrices(prices: List<FuelPrice>) {
            val updated = prices.map { it.fuelType }.toSet()
            table.value = table.value.filterNot { it.fuelType in updated } + prices
        }
    }

    private class FakeApi(var answer: () -> JsonObject) : FuelPriceApi {
        override suspend fun getPrices(source: String) = answer()
    }

    private fun json(text: String) = JsonParser.parseString(text).asJsonObject

    private val fullAnswer = """
        {"success":true,"data":{"DE":{"prices":[]},"KZ":{"currency":"KZT","fetched_at":"2026-12-20T19:49:46+03:00",
        "prices":{"gasoline_regular":253.6921,"gasoline":313.2168,"gasoline_premium":354.933,"diesel":352.1759,
        "lpg":104.0859,"e85":null},"price_changes":{"gasoline_regular":-0.4636,"diesel":null}}}}
    """
    private val dao = FakeDao()
    private val api = FakeApi { json(fullAnswer) }
    private var now = 1_000L
    private val repository = PriceRepository(dao, api) { now }

    private fun price(type: FuelType) = dao.table.value.first { it.fuelType == type }

    @Test
    fun `successful answer is saved to the cache`() = runBlocking {
        assertEquals(RefreshResult.SUCCESS, repository.refresh())
        assertEquals(FuelType.entries.toSet(), dao.table.value.map { it.fuelType }.toSet())
        assertEquals(253.6921, price(FuelType.AI_92).price, 0.0)
        assertEquals(-0.4636, price(FuelType.AI_92).change!!, 0.0)
        assertEquals(null, price(FuelType.DIESEL).change)
    }

    @Test
    fun `every failure keeps the cached prices`() = runBlocking {
        repository.refresh()
        val cached = dao.table.value
        val failures = listOf<Pair<RefreshResult, () -> JsonObject>>(
            RefreshResult.NO_INTERNET to { throw UnknownHostException() },
            RefreshResult.TIMEOUT to { throw SocketTimeoutException() },
            RefreshResult.BAD_RESPONSE to { throw JsonParseException("broken") },
            RefreshResult.BAD_RESPONSE to { json("{}") },
            RefreshResult.BAD_RESPONSE to { json("""{"data":[]}""") },
            RefreshResult.BAD_RESPONSE to { json("""{"data":{"KZ":{"prices":{"diesel":null}}}}""") },
        )
        for ((expected, answer) in failures) {
            api.answer = answer
            assertEquals(expected, repository.refresh())
            assertEquals(cached, dao.table.value)
        }
    }

    @Test
    fun `partial answer updates only received fuels`() = runBlocking {
        repository.refresh()
        api.answer = { json("""{"data":{"KZ":{"prices":{"diesel":360,"gasoline":"n/a"}}}}""") }
        assertEquals(RefreshResult.SUCCESS, repository.refresh())
        assertEquals(360.0, price(FuelType.DIESEL).price, 0.0)
        assertEquals(313.2168, price(FuelType.AI_95).price, 0.0)
    }

    @Test
    fun `history keeps one point per day`() = runBlocking {
        repository.refresh()
        repository.refresh()
        assertEquals(FuelType.entries.size, dao.points.value.size)
        now += 24 * 60 * 60 * 1000L
        repository.refresh()
        assertEquals(FuelType.entries.size * 2, dao.points.value.size)
    }

    @Test
    fun `cache becomes stale after six hours`() = runBlocking {
        assertTrue(repository.isStale())
        repository.refresh()
        assertFalse(repository.isStale())
        now += PriceRepository.CACHE_TTL_MILLIS + 1
        assertTrue(repository.isStale())
    }
}
