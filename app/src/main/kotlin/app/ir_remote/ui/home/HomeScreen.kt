package app.ir_remote.ui.home

import androidx.compose.material.icons.filled.Add
import app.ir_remote.ui.components.IconTextButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.ir_remote.ui.components.SectionLabel
import app.ir_remote.ui.components.SelectChip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.ir.Availability
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.StatusPill

@Composable
fun HomeScreen(onOpenRemote: (String) -> Unit = {}, onAddRemote: () -> Unit = {}, viewModel: HomeViewModel = hiltViewModel()) {
    val overview by viewModel.overview.collectAsState()
    val status = viewModel.irStatus
    val lastResult by viewModel.lastResult.collectAsState()
    val log by viewModel.log.collectAsState()
    val detail = when (status.availability) {
        Availability.Available ->
            status.frequencies.map { stringResource(R.string.ir_range_khz, it.minHz / 1000, it.maxHz / 1000) }
                .joinToString(" · ").ifEmpty { stringResource(R.string.ir_ready_detail) }
        Availability.NoHardware -> stringResource(R.string.ir_none_detail)
        is Availability.Unavailable -> stringResource(R.string.ir_unavailable_detail)
    }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.nav_home))
        val o = overview
        if (o != null && o.total == 0) {
            Text(stringResource(R.string.remotes_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconTextButton(Icons.Filled.Add, stringResource(R.string.remotes_add), onAddRemote)
        if (o != null) {
            val sections = buildList {
                if (o.favorites.isNotEmpty()) add(stringResource(R.string.favorites_remotes) to o.favorites)
                addAll(o.byRoom)
                if (o.unassigned.isNotEmpty() && (o.byRoom.isNotEmpty() || o.favorites.isNotEmpty())) add(stringResource(R.string.rooms_none) to o.unassigned)
                else if (o.unassigned.isNotEmpty()) add(stringResource(R.string.nav_remotes) to o.unassigned)
            }
            sections.forEach { (title, devices) ->
                SectionLabel(title)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { d -> SelectChip(d.name, false, { onOpenRemote(d.id) }) }
                }
            }
        }
        AppPanel(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ir_builtin_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val ready = status.availability == Availability.Available
                StatusPill(
                    text = stringResource(if (ready) R.string.ir_ready else R.string.ir_not_available),
                    icon = { Icon(if (ready) Icons.Filled.Check else Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(14.dp)) },
                )
            }
        }
        AppPanel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tx_test_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.tx_test_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = viewModel::testTransmit, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.tx_test_action))
                }
                when (val r = lastResult) {
                    null -> Unit
                    TransmitResult.Sent -> Text(stringResource(R.string.tx_result_sent), style = MaterialTheme.typography.bodyMedium)
                    is TransmitResult.Failed ->
                        Text(stringResource(R.string.tx_result_failed, r.reason), style = MaterialTheme.typography.bodyMedium)
                }
                log.take(5).forEach {
                    Text(
                        stringResource(
                            if (it.sent) R.string.tx_log_sent else R.string.tx_log_failed,
                            it.protocol ?: "raw",
                            it.timingCount,
                            it.transmitter,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
