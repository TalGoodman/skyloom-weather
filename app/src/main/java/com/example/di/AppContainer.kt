package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.SkyloomDatabase
import com.example.data.location.DeviceLocationProvider
import com.example.data.preferences.UserPreferencesManager
import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.repository.WeatherRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = httpLoggingLevel(BuildConfig.DEBUG)
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private val jsonContentType = "application/json; charset=UTF-8".toMediaType()

    private val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl(OpenMeteoForecastApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonContentType))
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    private val airQualityApi: OpenMeteoAirQualityApi by lazy {
        Retrofit.Builder()
            .baseUrl(OpenMeteoAirQualityApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonContentType))
            .build()
            .create(OpenMeteoAirQualityApi::class.java)
    }

    private val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl(OpenMeteoGeocodingApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonContentType))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    private val database: SkyloomDatabase by lazy {
        SkyloomDatabase.build(appContext)
    }

    val preferencesManager: UserPreferencesManager by lazy {
        UserPreferencesManager(appContext)
    }

    private val deviceLocationProvider: DeviceLocationProvider by lazy {
        DeviceLocationProvider(appContext)
    }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            context = appContext,
            forecastApi = forecastApi,
            airQualityApi = airQualityApi,
            geocodingApi = geocodingApi,
            locationDao = database.savedLocationDao(),
            cacheDao = database.weatherCacheDao(),
            preferencesManager = preferencesManager,
            deviceLocationProvider = deviceLocationProvider,
            json = json
        )
    }
}

/**
 * HTTP logging level for the shared OkHttp client.
 *
 * Request URLs contain the user's latitude/longitude, so release builds must never log them.
 * Debug builds log only the request line ([HttpLoggingInterceptor.Level.BASIC]); headers and
 * bodies are never logged. Covered by unit tests in `com.example.security`.
 */
internal fun httpLoggingLevel(isDebug: Boolean): HttpLoggingInterceptor.Level =
    if (isDebug) {
        HttpLoggingInterceptor.Level.BASIC
    } else {
        HttpLoggingInterceptor.Level.NONE
    }
