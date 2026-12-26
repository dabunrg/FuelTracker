package kz.fueltracker.domain

import kz.fueltracker.data.local.FuelType

/**
 * Дайын үлгі. [oilLiters] сүзгімен бірге ауыстырғандағы мөлшер.
 * null - сенімді дерек табылмады немесе дереккөздер бір-біріне қайшы: мұндайда [OilVolume] аралығы көрсетіледі.
 */
data class CarModel(
    val brand: String,
    val model: String,
    val engineLiters: Double,
    val oilLiters: Double? = null,
    val fuelType: FuelType = FuelType.AI_95,
) {
    val name: String get() = "$brand $model"
}

/** Қазақстанда көп кездесетін көліктер. Бір модельдің өзінде мотор әртүрлі болуы мүмкін. */
object CarCatalog {
    val models = listOf(
        CarModel("Chevrolet", "Cobalt", 1.5, 3.75, FuelType.AI_92),
        CarModel("Chevrolet", "Nexia", 1.5, 3.75, FuelType.AI_92),
        CarModel("Chevrolet", "Onix", 1.2),
        CarModel("Chevrolet", "Tracker", 1.2),
        CarModel("Hyundai", "Accent", 1.6),
        CarModel("Hyundai", "Elantra", 1.6, 3.6),
        CarModel("Hyundai", "Tucson", 2.0, 4.3),
        CarModel("Hyundai", "Sonata", 2.5, 5.8),
        CarModel("Kia", "Rio", 1.6, 3.6),
        CarModel("Kia", "Cerato", 2.0, 4.0),
        CarModel("Kia", "Sportage", 2.0, 4.3),
        CarModel("Toyota", "Corolla", 1.6),
        CarModel("Toyota", "Camry", 2.5, 4.5),
        CarModel("Toyota", "RAV4", 2.0, 4.3),
        CarModel("Toyota", "Hilux", 2.7, 5.6),
        CarModel("Nissan", "Almera", 1.6),
        CarModel("Nissan", "Qashqai", 2.0, 3.8),
        CarModel("Nissan", "X-Trail", 2.5, 4.6),
        CarModel("Lada", "Granta", 1.6),
        CarModel("Lada", "Vesta", 1.6),
        CarModel("Volkswagen", "Polo", 1.6, 4.0),
        CarModel("Changan", "CS35 Plus", 1.4, 3.9),
        CarModel("Changan", "CS55 Plus", 1.5),
        CarModel("Haval", "Jolion", 1.5),
        CarModel("Chery", "Tiggo 7 Pro", 1.5),
        CarModel("Geely", "Coolray", 1.5),
        CarModel("Geely", "Monjaro", 2.0),
    )

    fun search(query: String): List<CarModel> {
        val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        return models.filter { model -> words.all { it in "${model.name} ${model.engineLiters}".lowercase() } }
    }
}
