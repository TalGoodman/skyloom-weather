package com.example.security

import com.example.BuildConfig
import com.example.di.httpLoggingLevel
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Runs only in `testReleaseUnitTest` (source set `testRelease`), i.e. against the release
 * variant's BuildConfig and the real `httpLoggingLevel` wiring.
 */
class ReleaseBuildSecurityTest {

    @Test
    fun `release build is not a debug build`() {
        assertFalse("BuildConfig.DEBUG must be false in release", BuildConfig.DEBUG)
        assertEquals("release", BuildConfig.BUILD_TYPE)
    }

    @Test
    fun `release build never logs HTTP requests (URLs contain coordinates)`() {
        assertEquals(HttpLoggingInterceptor.Level.NONE, httpLoggingLevel(BuildConfig.DEBUG))
    }
}
