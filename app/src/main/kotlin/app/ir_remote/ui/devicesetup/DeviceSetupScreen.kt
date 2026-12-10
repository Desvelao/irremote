package app.ir_remote.ui.devicesetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.activity.compose.BackHandler
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SectionLabel

internal fun categoryLabel(c: DeviceCategory): Int = when (c) {
    DeviceCategory.TV -> R.string.category_tv
    DeviceCategory.AIR_CONDITIONER -> R.string.category_ac
    DeviceCategory.AUDIO -> R.string.category_audio
    DeviceCategory.PROJECTOR -> R.string.category_projector
    DeviceCategory.FAN -> R.string.category_fan
    DeviceCategory.SET_TOP_BOX -> R.string.category_set_top_box
    DeviceCategory.MEDIA_PLAYER -> R.string.category_media_player
    else -> R.string.category_generic
}

@Composable
fun DeviceSetupScreen(
    onSaved: (String) -> Unit,
    onExit: () -> Unit,
    viewModel: DeviceSetupViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsState()
    LaunchedEffect(s.savedDeviceId) { s.savedDeviceId?.let(onSaved) }
    BackHandler { if (s.step == SetupStep.CATEGORY) onExit() else viewModel.back() }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.setup_title))
        when (s.step) {
            SetupStep.CATEGORY -> {
                SectionLabel(stringResource(R.string.setup_category))
                viewModel.categories.forEach { c ->
                    WizardButton(stringResource(categoryLabel(c))) { viewModel.chooseCategory(c) }
                }
            }
            SetupStep.MANUFACTURER -> {
                SectionLabel(stringResource(R.string.setup_manufacturer))
                OutlinedTextField(
                    value = s.query,
                    onValueChange = viewModel::setQuery,
                    label = { Text(stringResource(R.string.setup_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val shown = s.manufacturers.filter { it.contains(s.query.trim(), ignoreCase = true) }
                if (s.manufacturers.isEmpty()) {
                    Text(
                        stringResource(R.string.setup_no_profiles),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                shown.forEach { m -> WizardButton(m) { viewModel.chooseManufacturer(m) } }
                WizardButton(stringResource(R.string.setup_unknown), outlined = true) { viewModel.chooseUnknownManufacturer() }
                BackButton(viewModel::back)
            }
            SetupStep.TEST -> TestStep(s, viewModel)
            SetupStep.DETAILS -> {
                SectionLabel(stringResource(R.string.setup_details))
                s.selected?.let {
                    Text(stringResource(R.string.setup_using_profile, it.manufacturer.orEmpty(), it.protocol.orEmpty()))
                } ?: Text(
                    stringResource(R.string.setup_generic_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = s.name,
                    onValueChange = viewModel::setName,
                    label = { Text(stringResource(R.string.setup_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = s.model,
                    onValueChange = viewModel::setModel,
                    label = { Text(stringResource(R.string.setup_model)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = viewModel::save,
                    enabled = s.name.isNotBlank(),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text(stringResource(R.string.setup_save)) }
                BackButton(viewModel::back)
            }
        }
    }
}

@Composable
private fun TestStep(s: SetupState, viewModel: DeviceSetupViewModel) {
    SectionLabel(stringResource(R.string.setup_test))
    val candidate = s.candidate
    if (candidate == null) {
        Text(stringResource(R.string.setup_test_none), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = viewModel::skipTesting, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
            Text(stringResource(R.string.setup_continue_generic))
        }
        BackButton(viewModel::back)
        return
    }
    AppPanel(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.setup_test_candidate, s.position, s.total, candidate.manufacturer.orEmpty(), candidate.protocol.orEmpty()),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.setup_test_instructions),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    Button(onClick = viewModel::sendTest, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp)) {
        Text(stringResource(R.string.setup_test_send))
    }
    when (val r = s.testResult) {
        null -> Unit
        TransmitResult.Sent -> {
            Text(stringResource(R.string.setup_test_question), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = viewModel::testWorked, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.setup_test_yes))
                }
                OutlinedButton(onClick = viewModel::testNext, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.setup_test_no))
                }
            }
        }
        is TransmitResult.Failed -> Text(stringResource(R.string.tx_result_failed, r.reason), style = MaterialTheme.typography.bodyMedium)
    }
    OutlinedButton(onClick = viewModel::testNext, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
        Text(stringResource(R.string.setup_test_skip))
    }
    OutlinedButton(onClick = viewModel::skipTesting, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
        Text(stringResource(R.string.setup_continue_generic))
    }
    BackButton(viewModel::back)
}

@Composable
private fun WizardButton(text: String, outlined: Boolean = false, onClick: () -> Unit) {
    val mod = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
    if (outlined) OutlinedButton(onClick, mod) { Text(text) } else Button(onClick, mod) { Text(text) }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.back)) }
}
