package app.ir_remote.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ir_remote.BuildConfig
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.ui.components.SectionLabel
import app.ir_remote.ui.theme.ThemeMode

@Composable
fun SettingsScreen(onOpenDeveloper: () -> Unit = {}, onOpenHardware: () -> Unit = {}, viewModel: SettingsViewModel = hiltViewModel()) {
    val mode by viewModel.themeMode.collectAsStateWithLifecycle()
    val developer by viewModel.developerMode.collectAsStateWithLifecycle()
    var showAbout by remember { mutableStateOf(false) }
    val appName = stringResource(R.string.app_name)

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.settings_title))
        var showTheme by remember { mutableStateOf(false) }
        ChoiceRow(stringResource(R.string.settings_section_theme), stringResource(mode.labelRes()), onClick = { showTheme = true })
        if (showTheme) {
            RadioChoiceDialog(
                title = stringResource(R.string.settings_section_theme),
                options = ThemeMode.entries,
                selected = mode,
                label = { stringResource(it.labelRes()) },
                onSelect = viewModel::setThemeMode,
                onDismiss = { showTheme = false },
            )
        }
        var language by remember { mutableStateOf(AppLanguage.fromTags(AppCompatDelegate.getApplicationLocales().toLanguageTags())) }
        var showLanguage by remember { mutableStateOf(false) }
        ChoiceRow(stringResource(R.string.settings_section_language), language.nativeName ?: stringResource(R.string.language_system), onClick = { showLanguage = true })
        if (showLanguage) {
            RadioChoiceDialog(
                title = stringResource(R.string.settings_section_language),
                options = AppLanguage.entries,
                selected = language,
                label = { it.nativeName ?: stringResource(R.string.language_system) },
                onSelect = { option ->
                    language = option
                    AppCompatDelegate.setApplicationLocales(
                        if (option == AppLanguage.SYSTEM) LocaleListCompat.getEmptyLocaleList()
                        else LocaleListCompat.forLanguageTags(option.tag),
                    )
                },
                onDismiss = { showLanguage = false },
            )
        }
        SectionLabel(stringResource(R.string.settings_section_hardware))
        TextButton(onClick = onOpenHardware, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)) {
            Text(stringResource(R.string.settings_open_hardware), modifier = Modifier.fillMaxWidth())
        }
        SectionLabel(stringResource(R.string.settings_section_backup))
        val context = LocalContext.current
        val backupMessage by viewModel.backupMessage.collectAsStateWithLifecycle()
        val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) viewModel.backUp { text -> withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) } } }
        }
        val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.restore { withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)!!.use { String(it.readBytes()) } } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { saveLauncher.launch("backup.json") }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.backup_save)) }
            TextButton(onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.backup_restore)) }
        }
        backupMessage?.let {
            Text(
                when {
                    it == "ok" -> stringResource(R.string.backup_done)
                    it.startsWith("restored:") -> stringResource(R.string.backup_restored, it.removePrefix("restored:"))
                    else -> stringResource(R.string.backup_failed, it.removePrefix("error:"))
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(stringResource(R.string.backup_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionLabel(stringResource(R.string.settings_section_developer))
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).toggleable(
                value = developer, role = Role.Switch, onValueChange = viewModel::setDeveloperMode,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_developer_mode), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.settings_developer_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = developer, onCheckedChange = null)
        }
        if (developer) {
            TextButton(onClick = onOpenDeveloper, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)) {
                Text(stringResource(R.string.settings_open_developer))
            }
        }
        TextButton(
            onClick = { showAbout = true },
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Text(
                stringResource(R.string.settings_version, appName, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (showAbout) AboutDialog(appName) { showAbout = false }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** One-line setting row: name on the left, current value and a chevron on the right; tapping opens a choice dialog. */
@Composable
private fun ChoiceRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Modal with one radio row per option; one tap applies the choice and closes. */
@Composable
private fun <T> RadioChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup().fillMaxWidth()) {
                options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).selectable(
                            selected = option == selected, role = Role.RadioButton,
                            onClick = { onSelect(option); onDismiss() },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label(option), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        RadioButton(selected = option == selected, onClick = null)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
private fun AboutDialog(appName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val url = BuildConfig.APP_URL
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(appName, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
                if (url.isNotBlank()) {
                    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
                    Text(
                        buildAnnotatedString {
                            withLink(LinkAnnotation.Clickable("url", linkStyle) { openLink(context, url) }) { append(url) }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.about_no_browser, Toast.LENGTH_SHORT).show()
    }
}
