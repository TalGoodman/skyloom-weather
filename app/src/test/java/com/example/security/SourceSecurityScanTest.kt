package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * A small, deliberately conservative static scan of the app's own sources for patterns that
 * would weaken transport security, expose data to other apps, or leak the user's location into
 * logcat. Each rule is precise enough to have no false positives on the current code base; if a
 * rule fires, either fix the code or (if it is genuinely safe) narrow the rule and explain why.
 */
class SourceSecurityScanTest {

    @Test
    fun `kotlin sources contain no risky patterns`() {
        val files = sourceFiles("src/main/java", "kt") + sourceFiles("src/main/kotlin", "kt")
        assertTrue(
            "Expected to scan the app's Kotlin sources but found only ${files.size} files under " +
                "${ModuleFiles.moduleDir}; is the working directory correct?",
            files.size >= MIN_EXPECTED_KOTLIN_FILES
        )
        assertNoFindings(files.flatMap { scan(it, KOTLIN_RULES, ::kotlinCodeLines) })
    }

    @Test
    fun `manifest and resource xml contain no risky patterns`() {
        val files = listOf(ModuleFiles.file("src/main/AndroidManifest.xml")) +
            sourceFiles("src/main/res", "xml")
        assertTrue("Main manifest missing", files.first().isFile)
        assertNoFindings(files.flatMap { scan(it, XML_RULES, ::xmlCodeLines) })
    }

    // --- Self-tests: prove each rule matches what it should and nothing it shouldn't. ---

    @Test
    fun `kotlin rules flag known-bad snippets`() {
        val bad = mapOf(
            """const val URL = "http://api.open-meteo.com/"""" to "cleartext-url",
            """val web = WebView(context)""" to "webview",
            """settings.setJavaScriptEnabled(true)""" to "webview",
            """settings.javaScriptEnabled = true""" to "webview",
            """web.addJavascriptInterface(bridge, "bridge")""" to "webview",
            """openFileOutput("x", Context.MODE_WORLD_READABLE)""" to "world-accessible-file",
            """getSharedPreferences("x", MODE_WORLD_WRITEABLE)""" to "world-accessible-file",
            """object : X509TrustManager {""" to "custom-tls-trust",
            """val trustAllCerts = arrayOf<TrustManager>()""" to "custom-tls-trust",
            """override fun checkServerTrusted(c: Array<X509Certificate>, a: String) {}""" to
                "custom-tls-trust",
            """builder.sslSocketFactory(factory, tm)""" to "custom-tls-trust",
            """builder.hostnameVerifier { _, _ -> true }""" to "custom-tls-trust",
            """val v = HostnameVerifier { _, _ -> true }""" to "custom-tls-trust",
            """SSLSocketFactory.ALLOW_ALL_HOSTNAME_VERIFIER""" to "custom-tls-trust",
            """Log.d(TAG, "fix at ${'$'}{location.latitude}")""" to "location-in-log",
            """android.util.Log.i("Repo", "lat=${'$'}lat lon=${'$'}lon")""" to "location-in-log",
            """Log.w(TAG, "coords: ${'$'}targetCoords")""" to "location-in-log",
        )
        bad.forEach { (snippet, expectedRule) ->
            val hits = KOTLIN_RULES.filter { it.pattern.containsMatchIn(snippet) }.map { it.id }
            assertTrue("Rule '$expectedRule' should flag: $snippet (got $hits)", expectedRule in hits)
        }
    }

    @Test
    fun `kotlin rules ignore known-safe snippets`() {
        val safe = listOf(
            """const val BASE_URL = "https://api.open-meteo.com/"""",
            """import retrofit2.http.GET""",
            """val relative = location.latitude to location.longitude""",
            """Log.d(TAG, "refresh finished in ${'$'}{elapsed}ms")""",
            """class WebViewModelFactory""",
            """// See http://d.android.com/tools/testing""",
        )
        safe.forEach { snippet ->
            val hits = scanLines(listOf(snippet), KOTLIN_RULES, ::kotlinCodeLines)
            assertTrue("False positive on: $snippet -> ${hits.map { it.rule.id }}", hits.isEmpty())
        }
    }

    @Test
    fun `xml rules flag known-bad snippets and ignore namespaces and comments`() {
        val bad = mapOf(
            """<application android:debuggable="true">""" to "debuggable",
            """<application android:usesCleartextTraffic="true">""" to "cleartext-traffic",
            """<base-config cleartextTrafficPermitted="true" />""" to "cleartext-traffic",
            """<string name="api">http://example.com/</string>""" to "cleartext-url",
        )
        bad.forEach { (snippet, expectedRule) ->
            val hits = scanLines(listOf(snippet), XML_RULES, ::xmlCodeLines).map { it.rule.id }
            assertTrue("Rule '$expectedRule' should flag: $snippet (got $hits)", expectedRule in hits)
        }
        val safe = listOf(
            """<manifest xmlns:android="http://schemas.android.com/apk/res/android"""",
            """    xmlns:tools="http://schemas.android.com/tools">""",
            """<!-- docs: http://developer.android.com/guide -->""",
            """<string name="site">https://open-meteo.com/</string>""",
            """<application android:usesCleartextTraffic="false">""",
        )
        assertEquals(
            emptyList<String>(),
            scanLines(safe, XML_RULES, ::xmlCodeLines).map { "${it.rule.id}: ${it.text}" }
        )
    }

    // --- Scanner ---

    private class Rule(val id: String, val pattern: Regex, val advice: String)

    private class Finding(val location: String, val rule: Rule, val text: String)

    private class CodeLine(val number: Int, val text: String)

    private fun sourceFiles(dir: String, extension: String): List<File> =
        ModuleFiles.file(dir).walkTopDown()
            .filter { it.isFile && it.extension == extension }
            .sortedBy { it.path }
            .toList()

    private fun scan(
        file: File,
        rules: List<Rule>,
        codeLines: (List<String>) -> List<CodeLine>,
    ): List<Finding> =
        scanLines(file.readLines(), rules, codeLines, ModuleFiles.relative(file))

    private fun scanLines(
        lines: List<String>,
        rules: List<Rule>,
        codeLines: (List<String>) -> List<CodeLine>,
        fileName: String = "<snippet>",
    ): List<Finding> =
        codeLines(lines).flatMap { line ->
            rules.filter { it.pattern.containsMatchIn(line.text) }
                .map { Finding("$fileName:${line.number}", it, line.text.trim()) }
        }

    private fun assertNoFindings(findings: List<Finding>) {
        if (findings.isEmpty()) return
        fail(
            "Security scan found ${findings.size} issue(s):\n" +
                findings.joinToString("\n") {
                    "  app/${it.location}: [${it.rule.id}] ${it.rule.advice}\n      > ${it.text}"
                }
        )
    }

    private companion object {
        const val MIN_EXPECTED_KOTLIN_FILES = 10

        /** Namespace URIs are identifiers, not network endpoints. */
        const val NOT_A_NAMESPACE_URI = """(?!schemas\.android\.com/)"""

        val KOTLIN_RULES = listOf(
            Rule(
                "cleartext-url",
                Regex("""http://$NOT_A_NAMESPACE_URI"""),
                "Use https:// - cleartext HTTP is blocked on API 28+ and exposes user data.",
            ),
            Rule(
                "webview",
                Regex(
                    """\bWebView\b|setJavaScriptEnabled\s*\(\s*true|""" +
                        """javaScriptEnabled\s*=\s*true|addJavascriptInterface"""
                ),
                "WebView/JavaScript bridges widen the attack surface; open links in a browser " +
                    "or Custom Tab instead.",
            ),
            Rule(
                "world-accessible-file",
                Regex("""MODE_WORLD_(READABLE|WRITEABLE)"""),
                "Never make files world-accessible; use MODE_PRIVATE.",
            ),
            Rule(
                "custom-tls-trust",
                Regex(
                    """\bX509(Extended)?TrustManager\b|\bHostnameVerifier\b|""" +
                        """\.hostnameVerifier\b|\.sslSocketFactory\b|""" +
                        """ALLOW_ALL_HOSTNAME_VERIFIER|AllowAllHostnameVerifier|""" +
                        """(?i:trustAll)|\bcheckServerTrusted\b"""
                ),
                "Do not override TLS certificate/hostname validation; rely on the platform " +
                    "defaults (use OkHttp CertificatePinner if pinning is ever needed).",
            ),
            Rule(
                "location-in-log",
                Regex(
                    """\bLog\.(v|d|i|w|e|wtf)\s*\(.*""" +
                        """(?i:latitude|longitude|\blat\b|\blon\b|\blng\b|location|coord)"""
                ),
                "Do not write the user's location to logcat (readable via adb / bug reports).",
            ),
        )

        val XML_RULES = listOf(
            Rule(
                "cleartext-url",
                Regex("""http://$NOT_A_NAMESPACE_URI"""),
                "Use https:// for any URL shipped in resources.",
            ),
            Rule(
                "debuggable",
                Regex("""android:debuggable\s*=\s*"true""""),
                "Never hard-code android:debuggable; the build type controls it.",
            ),
            Rule(
                "cleartext-traffic",
                Regex("""usesCleartextTraffic\s*=\s*"true"|cleartextTrafficPermitted\s*=\s*"true""""),
                "Cleartext HTTP must stay disabled; all endpoints are HTTPS.",
            ),
        )

        /** Kotlin lines without full-line comments / KDoc (URLs in docs are not endpoints). */
        fun kotlinCodeLines(lines: List<String>): List<CodeLine> {
            var inBlockComment = false
            return lines.mapIndexedNotNull { index, raw ->
                val trimmed = raw.trim()
                when {
                    inBlockComment -> {
                        if (trimmed.contains("*/")) inBlockComment = false
                        null
                    }
                    trimmed.startsWith("/*") -> {
                        if (!trimmed.contains("*/")) inBlockComment = true
                        null
                    }
                    trimmed.startsWith("//") -> null
                    else -> CodeLine(index + 1, raw)
                }
            }
        }

        /** XML lines with comments and xmlns declarations blanked out. */
        fun xmlCodeLines(lines: List<String>): List<CodeLine> {
            var inComment = false
            val xmlns = Regex("""xmlns(:\w+)?\s*=\s*"[^"]*"""")
            return lines.mapIndexed { index, raw ->
                val out = StringBuilder()
                var i = 0
                while (i < raw.length) {
                    if (inComment) {
                        val end = raw.indexOf("-->", i)
                        if (end < 0) {
                            i = raw.length
                        } else {
                            inComment = false
                            i = end + 3
                        }
                    } else {
                        val start = raw.indexOf("<!--", i)
                        if (start < 0) {
                            out.append(raw, i, raw.length)
                            i = raw.length
                        } else {
                            out.append(raw, i, start)
                            inComment = true
                            i = start + 4
                        }
                    }
                }
                CodeLine(index + 1, out.toString().replace(xmlns, ""))
            }
        }
    }
}
