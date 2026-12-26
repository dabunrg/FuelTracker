package kz.fueltracker.domain

import java.util.Locale

/** Литр, баға және сома бір-бірінен есептеледі: екеуін жазса, үшіншісі өзі толады. */
object FuelFormMath {
    fun withLiters(form: FuelForm, liters: String) = form.copy(liters = liters).recalculateTotal()

    fun withPrice(form: FuelForm, price: String) = form.copy(price = price).recalculateTotal()

    /** «10 000 теңгеге құйдым» деген жағдай. */
    fun withTotal(form: FuelForm, total: String): FuelForm {
        val sum = InputValidator.parseDecimal(total)
        val price = InputValidator.parseDecimal(form.price)
        if (sum == null || price == null || price <= 0) return form.copy(total = total)
        return form.copy(total = total, liters = "%.2f".format(Locale.US, sum / price))
    }

    private fun FuelForm.recalculateTotal(): FuelForm {
        val litersValue = InputValidator.parseDecimal(liters)
        val priceValue = InputValidator.parseDecimal(price)
        val sum = if (litersValue == null || priceValue == null) "" else "%.0f".format(Locale.US, litersValue * priceValue)
        return copy(total = sum)
    }
}
