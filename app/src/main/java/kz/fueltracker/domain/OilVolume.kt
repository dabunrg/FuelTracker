package kz.fueltracker.domain

/** Қозғалтқышқа құйылатын май. [exact] - нақты модельдің дерегі, әйтпесе көлем бойынша шамамен. */
data class OilAmount(val minLiters: Double, val maxLiters: Double, val exact: Boolean)

/**
 * Мотор көлемі үлкейген сайын май да көбірек кетеді, бірақ байланыс дәл емес:
 * 2.5 литрлік Camry 4,5 л, ал 2.5 литрлік Sonata 5,8 л алады.
 * Сондықтан ереже бір санды емес, аралықты береді, ал дәл мән әрқашан нұсқаулықтан алынады.
 */
object OilVolume {
    fun byEngine(engineLiters: Double): OilAmount? = when {
        engineLiters <= 0 -> null
        engineLiters <= 1.6 -> OilAmount(3.5, 4.0, exact = false)
        engineLiters <= 2.0 -> OilAmount(4.0, 5.0, exact = false)
        engineLiters < 3.0 -> OilAmount(4.5, 6.0, exact = false)
        engineLiters <= 6.0 -> OilAmount(5.5, 8.0, exact = false)
        else -> null
    }

    fun resolve(engineLiters: Double, manualLiters: Double?): OilAmount? =
        if (manualLiters != null) OilAmount(manualLiters, manualLiters, exact = true) else byEngine(engineLiters)
}

/** Май ауыстырудың толық құны. Бағаларды пайдаланушы өзі енгізеді. */
object OilChangeCost {
    fun total(liters: Double, pricePerLiter: Double, filter: Double, work: Double): Double =
        liters * pricePerLiter + filter + work
}
