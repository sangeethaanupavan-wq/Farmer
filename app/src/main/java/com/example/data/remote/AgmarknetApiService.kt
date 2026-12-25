package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AgmarknetResponse(
    val status: String? = null,
    val message: String? = null,
    val total: Int? = null,
    val count: Int? = null,
    val records: List<AgmarknetRecord> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AgmarknetRecord(
    val state: String? = null,
    val district: String? = null,
    val market: String? = null,
    val commodity: String? = null,
    val variety: String? = null,
    @Json(name = "arrival_date") val arrivalDate: String? = null,
    @Json(name = "min_price") val minPrice: String? = null,
    @Json(name = "max_price") val maxPrice: String? = null,
    @Json(name = "modal_price") val modalPrice: String? = null
)

interface AgmarknetApiService {
    // Official India Open Government Data Platform — Current Daily Price of Various Commodities (AGMARKNET)
    @GET("resource/9ef84268-d588-465a-a30c-a8f92545693e")
    suspend fun getDailyPrices(
        @Query("api-key") apiKey: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 50,
        @Query("filters[state]") state: String = "Karnataka"
    ): AgmarknetResponse

    companion object {
        private const val BASE_URL = "https://api.data.gov.in/"

        fun create(): AgmarknetApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(AgmarknetApiService::class.java)
        }
    }
}
