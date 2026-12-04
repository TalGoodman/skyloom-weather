package com.example.ui.components

import android.content.ActivityNotFoundException
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.example.R

/** Open-Meteo home page; its CC BY 4.0 terms ask for a link here next to the displayed data. */
const val OPEN_METEO_URL = "https://open-meteo.com/"

/** Creative Commons Attribution 4.0 International (Open-Meteo data, GeoNames data). */
const val CC_BY_4_URL = "https://creativecommons.org/licenses/by/4.0/"

/** Copernicus Atmosphere Monitoring Service, source of the air quality data. */
const val CAMS_URL = "https://atmosphere.copernicus.eu/"

/** GeoNames, source of the place-search (geocoding) data. */
const val GEONAMES_URL = "https://www.geonames.org/"

/** Test tag of the dashboard's Open-Meteo attribution footer. */
const val OPEN_METEO_ATTRIBUTION_TAG = "open_meteo_attribution"

/**
 * Opens [url] in the user's browser. Does nothing if no app can handle it (e.g. no browser
 * installed), instead of crashing.
 */
fun UriHandler.openUriSafely(url: String) {
    try {
        openUri(url)
    } catch (e: IllegalArgumentException) {
        // AndroidUriHandler reports "no activity can open this URI" as IllegalArgumentException.
    } catch (e: ActivityNotFoundException) {
        // Older Compose versions let the platform exception through.
    }
}

/** One clickable span: [text] replaces a `%N$s` placeholder and opens [url]. */
data class TextLink(val text: String, val url: String)

/**
 * Builds an [AnnotatedString] from [template], replacing each positional placeholder `%1$s`,
 * `%2$s`, ... with the matching entry of [links] as a tappable link. Placeholders without a
 * matching link are kept as-is, so a translation with a wrong placeholder never crashes.
 */
fun buildLinkedText(
    template: String,
    links: List<TextLink>,
    linkStyles: TextLinkStyles? = null,
    onOpen: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in PLACEHOLDER.findAll(template)) {
        append(template.substring(cursor, match.range.first))
        val link = match.groupValues[1].toIntOrNull()?.let { links.getOrNull(it - 1) }
        if (link == null) {
            append(match.value)
        } else {
            withLink(LinkAnnotation.Url(link.url, linkStyles) { onOpen(link.url) }) {
                append(link.text)
            }
        }
        cursor = match.range.last + 1
    }
    append(template.substring(cursor))
}

private val PLACEHOLDER = Regex("%(\\d+)\\\$s")

/** Link style used for inline links: primary colour, underlined. */
@Composable
fun inlineLinkStyles(): TextLinkStyles = TextLinkStyles(
    style = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline
    )
)

/**
 * Small "Weather data by Open-Meteo.com" credit shown under the weather data. Open-Meteo's
 * CC BY 4.0 licence asks for a link to open-meteo.com next to where the data is displayed.
 */
@Composable
fun OpenMeteoAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = stringResource(R.string.data_attribution_open_meteo),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        textDecoration = TextDecoration.Underline,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = stringResource(R.string.action_open_website)) {
                uriHandler.openUriSafely(OPEN_METEO_URL)
            }
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(OPEN_METEO_ATTRIBUTION_TAG)
    )
}
