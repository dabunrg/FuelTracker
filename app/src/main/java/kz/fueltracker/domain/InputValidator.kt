package kz.fueltracker.domain

import kz.fueltracker.data.local.FuelEntry

enum class InputError { ODOMETER, ODOMETER_ORDER, LITERS, PRICE, COST, FUTURE_DATE, INTERVAL, ENGINE, OIL }

/** Формадағы мәтін күйінде: пайдаланушы әлі толық жазып бітпеген болуы мүмкін. */
data class FuelForm(
    val id: Long = 0,
    val carId: Long = 0,
    val epochDay: Long,
    val odometer: String = "",
    val liters: String = "",
    val price: String = "",
    val total: String = "",
    val fullTank: Boolean = true,
    val station: String = "",
    val errors: Set<InputError> = emptySet(),
)

object InputValidator {
    const val MAX_ODOMETER = 2_000_000

    /** «45,5» пен «45.5» екеуін де қабылдайды. */
    fun parseDecimal(text: String): Double? =
        text.trim().replace(" ", "").replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun parseOdometer(text: String): Int? =
        text.trim().replace(" ", "").toIntOrNull()?.takeIf { it in 0..MAX_ODOMETER }

    fun validateFuel(form: FuelForm, existing: List<FuelEntry>, todayEpochDay: Long): Set<InputError> =
        buildSet {
            val odometer = parseOdometer(form.odometer)
            val liters = parseDecimal(form.liters)
            val price = parseDecimal(form.price)
            if (liters == null || liters <= 0 || liters > 500) add(InputError.LITERS)
            if (price == null || price <= 0 || price > 100_000) add(InputError.PRICE)
            if (form.epochDay > todayEpochDay) add(InputError.FUTURE_DATE)
            if (odometer == null) {
                add(InputError.ODOMETER)
            } else {
                // Одометр кері жүрмейді: ерте күнде үлкен, кеш күнде кіші мән болмауы керек
                val conflict = existing.any {
                    it.id != form.id && (
                        (it.epochDay < form.epochDay && it.odometerKm > odometer) ||
                            (it.epochDay > form.epochDay && it.odometerKm < odometer)
                        )
                }
                if (conflict) add(InputError.ODOMETER_ORDER)
            }
        }

    /** Тек [validateFuel] бос жиын қайтарғаннан кейін шақырылады. */
    fun toEntry(form: FuelForm) = FuelEntry(
        id = form.id,
        carId = form.carId,
        epochDay = form.epochDay,
        odometerKm = requireNotNull(parseOdometer(form.odometer)),
        liters = requireNotNull(parseDecimal(form.liters)),
        pricePerLiter = requireNotNull(parseDecimal(form.price)),
        fullTank = form.fullTank,
        station = form.station.trim(),
    )
}
