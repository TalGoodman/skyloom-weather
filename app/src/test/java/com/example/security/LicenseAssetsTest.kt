package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every bundled third-party font must ship with its license text inside the APK (SIL OFL 1.1
 * requires the copyright notice and license to accompany redistributed fonts), and the
 * repository itself must carry its Apache-2.0 license.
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
        val license = File(ModuleFiles.moduleDir.parentFile, "LICENSE")
        assertTrue("Missing repository LICENSE at $license", license.isFile)
        val head = license.readText().trimStart().lineSequence().take(3).map(String::trim).toList()
        assertEquals(
            "LICENSE must be the verbatim Apache License 2.0 text",
            listOf("Apache License", "Version 2.0, January 2004", "http://www.apache.org/licenses/"),
            head
        )
    }

    private companion object {
        val FONT_EXTENSIONS = setOf("ttf", "otf", "ttc", "woff", "woff2")

        /** Font resource file -> license asset (verbatim upstream OFL.txt). */
        val FONT_LICENSES = mapOf(
            "jetbrains_mono.ttf" to "JetBrainsMono-OFL.txt",
            "outfit.ttf" to "Outfit-OFL.txt",
            "plus_jakarta_sans.ttf" to "PlusJakartaSans-OFL.txt",
        )

        val COPYRIGHT_LINE = Regex("""(?m)^Copyright \d{4}(-\d{4})? The .+ Project Authors""")
    }
}
