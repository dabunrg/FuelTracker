package kz.fueltracker.data.remote

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kz.fueltracker.data.local.FuelPrice
import kz.fueltracker.data.local.FuelType

/** Жауаптан тек керек өрістерді алады. Өріс жоқ, null немесе түрі басқа болса, құламай өткізіп жібереді. */
object FuelPriceParser {
    private const val COUNTRY = "KZ"

    fun parse(response: JsonObject, nowMillis: Long): List<FuelPrice> {
        val country = response.obj("data")?.obj(COUNTRY) ?: return emptyList()
        val prices = country.obj("prices") ?: return emptyList()
        val changes = country.obj("price_changes")
        val currency = country.text("currency") ?: "KZT"
        val updatedAt = country.text("fetched_at").orEmpty()

        return FuelType.entries.mapNotNull { type ->
            val price = prices.number(type.apiKey)?.takeIf { it > 0 } ?: return@mapNotNull null
            FuelPrice(type, price, changes?.number(type.apiKey), currency, updatedAt, nowMillis)
        }
    }

    private fun JsonObject.obj(key: String): JsonObject? =
        get(key)?.takeIf(JsonElement::isJsonObject)?.asJsonObject

    private fun JsonObject.text(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive }?.asString

    private fun JsonObject.number(key: String): Double? =
        text(key)?.toDoubleOrNull()?.takeIf { it.isFinite() }
}
