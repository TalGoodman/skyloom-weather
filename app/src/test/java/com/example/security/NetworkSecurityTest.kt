package com.example.security

import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.di.httpLoggingLevel
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSecurityTest {

    private val baseUrls = mapOf(
        "OpenMeteoForecastApi" to OpenMeteoForecastApi.BASE_URL,
        "OpenMeteoAirQualityApi" to OpenMeteoAirQualityApi.BASE_URL,
        "OpenMeteoGeocodingApi" to OpenMeteoGeocodingApi.BASE_URL,
    )

    @Test
    fun `all API base URLs use https`() {
        baseUrls.forEach { (api, url) ->
            assertEquals("$api.BASE_URL must use https: $url", "https", url.toHttpUrl().scheme)
        }
    }

    @Test
    fun `all API base URLs point at open-meteo dot com`() {
        baseUrls.forEach { (api, url) ->
            val host = url.toHttpUrl().host
            assertTrue(
                "$api.BASE_URL host '$host' is not an open-meteo.com host. The user's " +
                    "coordinates are sent to this host; the app only talks to Open-Meteo.",
                host == "open-meteo.com" || host.endsWith(".open-meteo.com")
            )
        }
    }

    @Test
    fun `base URLs carry no credentials, custom port or query`() {
        baseUrls.forEach { (api, url) ->
            val parsed = url.toHttpUrl()
            assertEquals("$api: username", "", parsed.username)
            assertEquals("$api: password", "", parsed.password)
            assertEquals("$api: port", 443, parsed.port)
            assertEquals("$api: query", null, parsed.query)
        }
    }

    @Test
    fun `release builds do not log HTTP traffic`() {
        assertEquals(HttpLoggingInterceptor.Level.NONE, httpLoggingLevel(isDebug = false))
    }

    @Test
    fun `debug builds log only the request line`() {
        assertEquals(HttpLoggingInterceptor.Level.BASIC, httpLoggingLevel(isDebug = true))
    }

    @Test
    fun `headers and bodies are never logged`() {
        listOf(true, false).forEach { isDebug ->
            val level = httpLoggingLevel(isDebug)
            assertTrue(
                "httpLoggingLevel($isDebug) = $level would log headers/bodies",
                level != HttpLoggingInterceptor.Level.HEADERS &&
                    level != HttpLoggingInterceptor.Level.BODY
            )
        }
    }
}
