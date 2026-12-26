package kz.fueltracker.data.remote

import com.google.gson.JsonObject
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * OpenVan.camp ашық API-і (кілт керек емес, CC BY 4.0).
 * Бүкіл жауап JsonObject күйінде алынады: 170-тен астам елдің ішінен бізге тек KZ керек,
 * басқа елдің дерегіндегі өзгеріс біздің талдауды бұзбауы тиіс.
 */
interface FuelPriceApi {
    @GET("api/fuel/prices")
    suspend fun getPrices(@Query("source") source: String = "fueltracker-student-app"): JsonObject

    companion object {
        private const val BASE_URL = "https://openvan.camp/"

        fun create(): FuelPriceApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FuelPriceApi::class.java)
        }
    }
}
