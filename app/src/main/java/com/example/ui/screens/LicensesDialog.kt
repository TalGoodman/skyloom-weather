package com.example.ui.screens

import android.content.res.AssetManager
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Folder under `app/src/main/assets/` whose files are listed on the licenses screen. */
internal const val LICENSES_ASSET_DIR = "licenses"

/** One license file bundled in `assets/licenses`. [text] is null if the file could not be read. */
internal data class LicenseEntry(
    val fileName: String,
    val text: String?
) {
    /** First non-blank line of the file, normally its copyright notice. */
    val summary: String?
        get() = text?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }
}

/** Friendly titles for the license files we know about; unknown files fall back to their name. */
@StringRes
private fun knownLicenseTitle(fileName: String): Int? = when (fileName) {
    "JetBrainsMono-OFL.txt" -> R.string.license_title_jetbrains_mono
    "Outfit-OFL.txt" -> R.string.license_title_outfit
    "PlusJakartaSans-OFL.txt" -> R.string.license_title_plus_jakarta_sans
    else -> null
}

private fun fallbackLicenseTitle(fileName: String): String =
    fileName.substringBeforeLast('.').replace('-', ' ').replace('_', ' ')

@Composable
private fun licenseTitle(fileName: String): String =
    knownLicenseTitle(fileName)?.let { stringResource(it) } ?: fallbackLicenseTitle(fileName)

/** Reads every file in [LICENSES_ASSET_DIR]. Call off the main thread. */
internal fun loadLicenseEntries(assets: AssetManager): List<LicenseEntry> {
    val names = try {
        assets.list(LICENSES_ASSET_DIR).orEmpty()
    } catch (e: IOException) {
        emptyArray()
    }
    return names.sorted().map { name ->
        val text = try {
            assets.open("$LICENSES_ASSET_DIR/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: IOException) {
            null
        }
        LicenseEntry(fileName = name, text = text)
    }
}

/**
 * Full-screen dialog listing the open-source licenses bundled in `assets/licenses`.
 * Tapping an entry shows its full text; back returns to the list.
 */
@Composable
fun LicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val entries by produceState<List<LicenseEntry>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { loadLicenseEntries(context.applicationContext.assets) }
    }
    var selectedFile by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = selectedFile?.let { name -> entries?.firstOrNull { it.fileName == name } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = selectedFile != null) { selectedFile = null }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("licenses_dialog"),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selected != null) {
                        IconButton(
                            onClick = { selectedFile = null },
                            modifier = Modifier.testTag("licenses_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.nav_back)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("licenses_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.licenses_close)
                            )
                        }
                    }
                    Text(
                        text = selected?.let { licenseTitle(it.fileName) }
                            ?: stringResource(R.string.licenses_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, end = 16.dp)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val loaded = entries
                when {
                    loaded == null -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }

                    selected != null -> LicenseText(selected)

                    else -> LicenseList(
                        entries = loaded,
                        onSelect = { selectedFile = it.fileName }
                    )
                }
            }
        }
    }
}

@Composable
private fun LicenseList(entries: List<LicenseEntry>, onSelect: (LicenseEntry) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("licenses_list")
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.licenses_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.licenses_data_attribution),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (entries.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.licenses_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
        items(entries, key = { it.fileName }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(entry) }
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("license_item_${entry.fileName}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = licenseTitle(entry.fileName),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = entry.summary ?: stringResource(R.string.licenses_read_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun LicenseText(entry: LicenseEntry) {
    SelectionContainer(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("license_text")
    ) {
        Text(
            text = entry.text ?: stringResource(R.string.licenses_read_error),
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        )
    }
}
