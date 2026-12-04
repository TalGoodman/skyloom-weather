package com.example.security

import com.example.ui.screens.KNOWN_LICENSE_TITLES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every bundled third-party font must ship with its license text inside the APK (SIL OFL 1.1
 * requires the copyright notice and license to accompany redistributed fonts), the libraries
 * packaged into the APK must ship their license texts and notices (Apache License 2.0 and the
 * other notices), and the repository itself must carry its Apache-2.0 license.
 */
class LicenseAssetsTest {

    private val fontDir = ModuleFiles.file("src/main/res/font")
    private val licenseDir = ModuleFiles.file("src/main/assets/licenses")

    @Test
    fun `every bundled font has a license mapping`() {
        val fonts = fontDir.listFiles().orEmpty()
            .filter { it.isFile && it.extension.lowercase() in FONT_EXTENSIONS }
            .map(File::getName)
            .toSet()
        assertTrue("No fonts found in $fontDir; is the working directory correct?", fonts.isNotEmpty())
        val unmapped = fonts - FONT_LICENSES.keys
        assertTrue(
            "Font(s) $unmapped have no license. Add the upstream OFL.txt (or other license) to " +
                "app/src/main/assets/licenses/ and map it in LicenseAssetsTest.FONT_LICENSES.",
            unmapped.isEmpty()
        )
        val stale = FONT_LICENSES.keys - fonts
        assertTrue(
            "LicenseAssetsTest.FONT_LICENSES maps font(s) that no longer exist: $stale",
            stale.isEmpty()
        )
    }

    @Test
    fun `every mapped font license is a complete SIL OFL 1_1 text`() {
        FONT_LICENSES.forEach { (font, licenseName) ->
            val license = File(licenseDir, licenseName)
            assertTrue("$font: missing license file app/src/main/assets/licenses/$licenseName", license.isFile)
            val text = license.readText()
            assertTrue(
                "$licenseName must contain the full SIL Open Font License 1.1 text",
                text.contains("SIL OPEN FONT LICENSE Version 1.1") &&
                    text.contains("PERMISSION & CONDITIONS") &&
                    text.contains("DISCLAIMER")
            )
            assertTrue(
                "$licenseName must start with the font's copyright notice",
                COPYRIGHT_LINE.containsMatchIn(text)
            )
        }
    }

    @Test
    fun `repository root carries the Apache 2_0 license`() {
        val head = repoLicense().trimStart().lineSequence().take(3).map(String::trim).toList()
        assertEquals(
            "LICENSE must be the verbatim Apache License 2.0 text",
            APACHE_HEADER,
            head
        )
    }

    @Test
    fun `library license file lists the libraries and carries the full Apache 2_0 text`() {
        val file = File(licenseDir, APACHE_LIBRARIES_FILE)
        assertTrue("Missing app/src/main/assets/licenses/$APACHE_LIBRARIES_FILE", file.isFile)
        val text = file.readText()
        assertTrue(
            "$APACHE_LIBRARIES_FILE must start with the list of Apache-2.0 libraries",
            text.trimStart().startsWith(
                "The following open-source libraries bundled in Skyloom are licensed under " +
                    "the Apache License, Version 2.0:"
            )
        )
        val headerIndex = text.lineSequence().map(String::trim).windowed(3)
            .indexOfFirst { it == APACHE_HEADER }
        assertTrue("$APACHE_LIBRARIES_FILE must contain the Apache License 2.0 header", headerIndex >= 0)
        assertTrue(
            "$APACHE_LIBRARIES_FILE must contain the verbatim Apache License 2.0 text " +
                "(identical to the repository LICENSE)",
            text.contains(repoLicense().trim())
        )
        LIBRARY_NAMES.forEach { name ->
            assertTrue("$APACHE_LIBRARIES_FILE should name $name", text.contains(name))
        }
    }

    @Test
    fun `non-Apache notices name their licenses and sources`() {
        OTHER_LICENSE_FILES.forEach { (fileName, required) ->
            val file = File(licenseDir, fileName)
            assertTrue("Missing app/src/main/assets/licenses/$fileName", file.isFile)
            val text = file.readText()
            required.forEach { snippet ->
                assertTrue("$fileName must mention: $snippet", text.contains(snippet))
            }
        }
    }

    @Test
    fun `licenses folder contains only expected files`() {
        val actual = licenseDir.listFiles().orEmpty().map(File::getName).toSet()
        val expected = FONT_LICENSES.values.toSet() + OTHER_LICENSE_FILES.keys
        assertEquals(
            "app/src/main/assets/licenses must hold exactly the mapped font licenses and the " +
                "files in LicenseAssetsTest.OTHER_LICENSE_FILES. Map new files there (and give " +
                "them a title in LicensesDialog.KNOWN_LICENSE_TITLES), or delete stray files.",
            expected.sorted(),
            actual.sorted()
        )
    }

    @Test
    fun `every license file has a friendly title on the licenses screen`() {
        val actual = licenseDir.listFiles().orEmpty().map(File::getName).toSet()
        assertEquals(
            "LicensesDialog.KNOWN_LICENSE_TITLES must have exactly one title per license asset",
            actual.sorted(),
            KNOWN_LICENSE_TITLES.keys.sorted()
        )
    }

    private fun repoLicense(): String {
        val license = File(ModuleFiles.moduleDir.parentFile, "LICENSE")
        assertTrue("Missing repository LICENSE at $license", license.isFile)
        return license.readText()
    }

    private companion object {
        val FONT_EXTENSIONS = setOf("ttf", "otf", "ttc", "woff", "woff2")

        /** Font resource file -> license asset (verbatim upstream OFL.txt). */
        val FONT_LICENSES = mapOf(
            "jetbrains_mono.ttf" to "JetBrainsMono-OFL.txt",
            "outfit.ttf" to "Outfit-OFL.txt",
            "plus_jakarta_sans.ttf" to "PlusJakartaSans-OFL.txt",
        )

        val APACHE_HEADER =
            listOf("Apache License", "Version 2.0, January 2004", "http://www.apache.org/licenses/")

        /** Apache-2.0 libraries packaged into the release APK (releaseRuntimeClasspath). */
        const val APACHE_LIBRARIES_FILE = "Apache-2.0-libraries.txt"

        /** Library groups that must be named in [APACHE_LIBRARIES_FILE]. */
        val LIBRARY_NAMES = listOf(
            "Jetpack Compose", "Room", "DataStore", "Navigation", "Lifecycle",
            "Kotlin", "kotlinx.coroutines", "kotlinx.serialization",
            "OkHttp", "Okio", "Retrofit",
        )

        /** License assets other than the font licenses -> text each must contain. */
        val OTHER_LICENSE_FILES = mapOf(
            APACHE_LIBRARIES_FILE to listOf("Apache License"),
            "Google-Play-services.txt" to listOf(
                "Android Software Development Kit License",
                "https://developer.android.com/studio/terms",
                "play-services-location",
            ),
            "Other-notices.txt" to listOf(
                "Public Suffix List",
                "Mozilla Public License",
                "https://mozilla.org/MPL/2.0/",
                "https://publicsuffix.org/",
                "Protocol Buffers",
                "Copyright 2008 Google Inc.",
            ),
        )

        val COPYRIGHT_LINE = Regex("""(?m)^Copyright \d{4}(-\d{4})? The .+ Project Authors""")
    }
}
