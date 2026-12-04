package com.example.security

import com.example.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Checks the merged manifest that is actually packaged into the APK of the build type under test
 * (`testDebugUnitTest` -> debug, `testReleaseUnitTest` -> release), parsed straight from the
 * Android Gradle Plugin's intermediates. Unlike [ManifestSecurityTest] it contains no test-only
 * components, so the expectations are strict.
 */
class MergedManifestSecurityTest {

    private val buildType = BuildConfig.BUILD_TYPE
    private val isDebug = BuildConfig.DEBUG

    private val manifests: List<File> by lazy {
        val variant = buildType.replaceFirstChar { it.uppercase() }
        val candidates = listOf(
            "build/intermediates/merged_manifests/$buildType/process${variant}Manifest/AndroidManifest.xml",
            "build/intermediates/merged_manifest/$buildType/process${variant}MainManifest/AndroidManifest.xml",
        ).map(ModuleFiles::file)
        candidates.filter(File::isFile).ifEmpty {
            fail(
                "No merged manifest found for build type '$buildType'. Looked in:\n" +
                    candidates.joinToString("\n") { "  $it" } +
                    "\nThe Android Gradle Plugin may have moved its intermediates; update " +
                    "MergedManifestSecurityTest with the new location."
            )
            emptyList()
        }
    }

    private fun forEachManifest(block: (file: File, manifest: Element) -> Unit) {
        manifests.forEach { file ->
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                // Hardening: never resolve DTDs/external entities while parsing.
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            val document = factory.newDocumentBuilder().parse(file)
            block(file, document.documentElement)
        }
    }

    @Test
    fun `cleartext traffic is not enabled`() = forEachManifest { file, manifest ->
        val application = manifest.single("application")
        assertTrue(
            "$file: android:usesCleartextTraffic must not be true",
            application.androidAttr("usesCleartextTraffic") != "true"
        )
        assertNull(
            "$file: a networkSecurityConfig was added. Make sure its base-config sets " +
                "cleartextTrafficPermitted=\"false\" and extend this test to verify it.",
            application.androidAttr("networkSecurityConfig")
        )
    }

    @Test
    fun `debuggable only in debug builds`() = forEachManifest { file, manifest ->
        val debuggable = manifest.single("application").androidAttr("debuggable") == "true"
        if (!isDebug) {
            assertTrue("$file: release build must not be debuggable", !debuggable)
        }
        assertTrue(
            "$file: android:testOnly must not be set",
            manifest.single("application").androidAttr("testOnly") != "true"
        )
    }

    @Test
    fun `exported activities are exactly the expected set`() = forEachManifest { file, manifest ->
        val exported = manifest.components("activity", "activity-alias")
            .filter { it.isExported() }
            .map { it.androidAttr("name") }
            .toSet()
        assertEquals(
            "$file: exported activities changed. Set android:exported=\"false\" or, if " +
                "intentional, update ExpectedManifest.",
            ExpectedManifest.expectedExportedActivities(isDebug).sorted(),
            exported.filterNotNull().sorted()
        )
    }

    @Test
    fun `debug-only tooling activities are absent from release`() {
        if (isDebug) return
        forEachManifest { file, manifest ->
            val names = manifest.components("activity").map { it.androidAttr("name") }.toSet()
            val leaked = names intersect ExpectedManifest.DEBUG_ONLY_EXPORTED_ACTIVITIES
            assertTrue("$file: debug-only activities in release: $leaked", leaked.isEmpty())
        }
    }

    @Test
    fun `no exported services or providers`() = forEachManifest { file, manifest ->
        val exported = manifest.components("service", "provider")
            .filter { it.isExported() }
            .map { it.androidAttr("name") }
        assertTrue("$file: exported services/providers: $exported", exported.isEmpty())
    }

    @Test
    fun `exported receivers are guarded by the expected permission`() =
        forEachManifest { file, manifest ->
            val exported = manifest.components("receiver")
                .filter { it.isExported() }
                .associate { it.androidAttr("name") to it.androidAttr("permission") }
            assertEquals("$file: exported receivers", ExpectedManifest.EXPORTED_RECEIVERS, exported)
        }

    @Test
    fun `requested permissions are exactly the expected set`() = forEachManifest { file, manifest ->
        val requested = manifest.children("uses-permission", "uses-permission-sdk-23")
            .mapNotNull { it.androidAttr("name") }
            .toSet()
        val forbidden = requested intersect ExpectedManifest.FORBIDDEN_PERMISSIONS
        assertTrue("$file: forbidden location permissions: $forbidden", forbidden.isEmpty())
        assertEquals(
            "$file: requested permissions changed",
            ExpectedManifest.ALL_PERMISSIONS.sorted(),
            requested.sorted()
        )
    }

    @Test
    fun `declared permissions are signature-protected`() = forEachManifest { file, manifest ->
        manifest.children("permission").forEach {
            assertEquals(
                "$file: ${it.androidAttr("name")} must be protectionLevel=signature",
                "signature",
                it.androidAttr("protectionLevel")
            )
        }
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

        fun Element.androidAttr(name: String): String? =
            if (hasAttributeNS(ANDROID_NS, name)) getAttributeNS(ANDROID_NS, name) else null

        fun Element.children(vararg tags: String): List<Element> {
            val nodes = childNodes
            return (0 until nodes.length).map(nodes::item)
                .filterIsInstance<Element>()
                .filter { it.tagName in tags }
        }

        fun Element.single(tag: String): Element = children(tag).single()

        fun Element.components(vararg tags: String): List<Element> =
            single("application").children(*tags)

        /**
         * Effective exported state: explicit attribute wins; otherwise components with an
         * intent-filter are exported (providers default to not exported since API 17).
         */
        fun Element.isExported(): Boolean {
            if (androidAttr("enabled") == "false") return false
            androidAttr("exported")?.let { return it == "true" }
            return tagName != "provider" && children("intent-filter").isNotEmpty()
        }
    }
}
