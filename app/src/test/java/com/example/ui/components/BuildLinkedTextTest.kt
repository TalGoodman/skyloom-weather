package com.example.ui.components

import androidx.compose.ui.text.LinkAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildLinkedTextTest {

    private val openMeteo = TextLink("Open-Meteo.com", OPEN_METEO_URL)
    private val ccBy = TextLink("CC BY 4.0", CC_BY_4_URL)

    @Test
    fun `placeholders become link spans with the expected urls`() {
        val opened = mutableListOf<String>()
        val text = buildLinkedText(
            template = "Weather data by %1\$s, licensed under %2\$s.",
            links = listOf(openMeteo, ccBy),
            onOpen = { opened += it }
        )

        assertEquals("Weather data by Open-Meteo.com, licensed under CC BY 4.0.", text.text)
        val links = text.getLinkAnnotations(0, text.length)
        assertEquals(2, links.size)
        val urls = links.map { (it.item as LinkAnnotation.Url).url }
        assertEquals(listOf(OPEN_METEO_URL, CC_BY_4_URL), urls)
        assertEquals("Open-Meteo.com", text.text.substring(links[0].start, links[0].end))
        assertEquals("CC BY 4.0", text.text.substring(links[1].start, links[1].end))

        links.forEach { range ->
            val link = range.item as LinkAnnotation.Url
            link.linkInteractionListener!!.onClick(link)
        }
        assertEquals(listOf(OPEN_METEO_URL, CC_BY_4_URL), opened)
    }

    @Test
    fun `placeholders can be reordered by translations`() {
        val text = buildLinkedText("%2\$s / %1\$s", listOf(openMeteo, ccBy), onOpen = {})
        assertEquals("CC BY 4.0 / Open-Meteo.com", text.text)
        val urls = text.getLinkAnnotations(0, text.length).map { (it.item as LinkAnnotation.Url).url }
        assertEquals(listOf(CC_BY_4_URL, OPEN_METEO_URL), urls)
    }

    @Test
    fun `unknown placeholders and plain text are kept as-is`() {
        val text = buildLinkedText("a %3\$s b", listOf(openMeteo), onOpen = {})
        assertEquals("a %3\$s b", text.text)
        assertEquals(0, text.getLinkAnnotations(0, text.length).size)
    }

    @Test
    fun `all attribution links use https`() {
        listOf(OPEN_METEO_URL, CC_BY_4_URL, CAMS_URL, GEONAMES_URL).forEach {
            assertTrue("$it must use https", it.startsWith("https://"))
        }
    }
}
