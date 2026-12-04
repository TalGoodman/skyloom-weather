package com.example.ui.screens

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LicenseEntriesTest {

    @Test
    fun `licenses screen loads every bundled license file in display order`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val entries = loadLicenseEntries(context.assets)

        assertEquals(KNOWN_LICENSE_TITLES.keys.toList(), entries.map { it.fileName })
        entries.forEach { entry ->
            assertNotNull("${entry.fileName} could not be read", entry.text)
            assertTrue("${entry.fileName} has no summary line", !entry.summary.isNullOrBlank())
            val title = knownLicenseTitle(entry.fileName)
            assertNotNull("${entry.fileName} has no title", title)
            assertTrue(context.getString(title!!).isNotBlank())
        }
    }

    @Test
    fun `unknown files sort after known ones and get a readable fallback title`() {
        val sorted = sortLicenseFileNames(listOf("b-extra.txt", "Outfit-OFL.txt", "a_extra.txt",
            "Apache-2.0-libraries.txt"))
        assertEquals(listOf("Apache-2.0-libraries.txt", "Outfit-OFL.txt", "a_extra.txt", "b-extra.txt"), sorted)
        assertEquals("Some Library License", fallbackLicenseTitle("Some-Library_License.txt"))
    }
}
