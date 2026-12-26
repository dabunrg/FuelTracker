package kz.fueltracker.data.repository

import com.google.gson.JsonParseException
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kz.fueltracker.data.local.FuelPrice
import kz.fueltracker.data.local.FuelPriceDao
import kz.fueltracker.data.local.PricePoint
import kz.fueltracker.data.remote.FuelPriceApi
import kz.fueltracker.data.remote.FuelPriceParser
import retrofit2.HttpException

enum class RefreshResult { SUCCESS, NO_INTERNET, TIMEOUT, SERVER_ERROR, BAD_RESPONSE }

/**
 * Offline-first: экран әрқашан Room-ды бақылайды ([prices]), желі тек Room-ды жаңартады.
 * Қате болса кэш өзгермейді.
 */
class PriceRepository(
    private val dao: FuelPriceDao,
    private val api: FuelPriceApi,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val prices: Flow<List<FuelPrice>> = dao.observeAll()
    val history: Flow<List<PricePoint>> = dao.observeHistory()

    suspend fun refresh(): RefreshResult = try {
        val time = now()
        val fresh = FuelPriceParser.parse(api.getPrices(), time)
        if (fresh.isEmpty()) {
            RefreshResult.BAD_RESPONSE
        } else {
            val today = TimeUnit.MILLISECONDS.toDays(time)
            dao.save(fresh, fresh.map { PricePoint(it.fuelType, today, it.price) })
            RefreshResult.SUCCESS
        }
    } catch (e: InterruptedIOException) { // SocketTimeoutException осының мұрагері
        RefreshResult.TIMEOUT
    } catch (e: IOException) {
        RefreshResult.NO_INTERNET
    } catch (e: HttpException) {
        RefreshResult.SERVER_ERROR
    } catch (e: JsonParseException) {
        RefreshResult.BAD_RESPONSE
    }

    /** Дереккөз 6 сағат сайын жаңарады, одан жиі сұраудың мәні жоқ. */
    suspend fun isStale(): Boolean {
        val newest = prices.first().maxOfOrNull { it.savedAtMillis } ?: return true
        return now() - newest > CACHE_TTL_MILLIS
    }

    companion object {
        const val CACHE_TTL_MILLIS = 6 * 60 * 60 * 1000L
    }
}
