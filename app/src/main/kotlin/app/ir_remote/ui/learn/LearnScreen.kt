package app.ir_remote.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.ui.components.AppPanel

@Composable
fun LearnScreen(onDone: () -> Unit, viewModel: LearnViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsState()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.learn_title))
        Text(s.device?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
        if (!s.receiverAvailable) {
            AppPanel(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.learn_no_receiver_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.learn_no_receiver_detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        s.error?.let { Text(stringResource(R.string.learn_error, it), style = MaterialTheme.typography.bodyMedium) }
        when (s.phase) {
            LearnPhase.IDLE -> {
                Text(stringResource(R.string.learn_instructions), style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = viewModel::startCapture,
                    enabled = s.receiverAvailable,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
                ) { Text(stringResource(R.string.learn_start)) }
            }
            LearnPhase.WAITING -> {
                Text(stringResource(R.string.learn_waiting), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = viewModel::cancel, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            }
            LearnPhase.CAPTURED -> {
                val a = s.analysis
                if (a == null || a.raw == null) {
                    Text(stringResource(R.string.learn_failed), style = MaterialTheme.typography.bodyMedium)
                } else {
                    AppPanel(Modifier.fillMaxWidth()) {
                        Text(
                            if (a.status == DecodingStatus.DECODED) {
                                stringResource(R.string.learn_decoded, a.protocol.orEmpty())
                            } else {
                                stringResource(R.string.learn_unknown)
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.learn_summary, a.raw!!.timingsMicros.size, a.raw!!.frequencyHz / 1000),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (a.carrierAssumed) {
                            Text(stringResource(R.string.learn_carrier_assumed), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = s.name,
                        onValueChange = viewModel::setName,
                        label = { Text(stringResource(R.string.learn_command_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = viewModel::save,
                        enabled = s.name.isNotBlank(),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text(stringResource(R.string.learn_save)) }
                }
                OutlinedButton(onClick = viewModel::another, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.learn_retry))
                }
            }
            LearnPhase.SAVED -> {
                Text(stringResource(R.string.learn_saved), style = MaterialTheme.typography.titleMedium)
                Button(onClick = viewModel::another, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.learn_another))
                }
                OutlinedButton(onClick = onDone, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(stringResource(R.string.learn_done))
                }
            }
        }
    }
}
