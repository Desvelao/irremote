package app.ir_remote.ui.scenes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import app.ir_remote.ui.components.IconTextButton
import app.ir_remote.ui.components.RowIconButton
import app.ir_remote.ui.components.AppIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.advanced.Scene
import app.ir_remote.core.advanced.StepStatus
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.macro.StepsEditor

@Composable
fun ScenesScreen(onEdit: (String) -> Unit, viewModel: ScenesViewModel = hiltViewModel()) {
    val scenes by viewModel.scenes.collectAsState()
    val running by viewModel.running.collectAsState()
    val status by viewModel.status.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val report by viewModel.report.collectAsState()
    val favorites by viewModel.favoriteSceneIds.collectAsState()
    var toDelete by remember { mutableStateOf<Scene?>(null) }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.nav_scenes))
        Text(stringResource(R.string.scenes_one_way), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconTextButton(Icons.Filled.Add, stringResource(R.string.scenes_add), { onEdit("new") })
        if (scenes?.isEmpty() == true) Text(stringResource(R.string.scenes_empty), style = MaterialTheme.typography.bodyMedium)
        scenes.orEmpty().forEach { scene ->
            AppPanel(Modifier.fillMaxWidth()) {
                Text(scene.name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.scenes_steps, scene.steps.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (running == scene.id) {
                        IconTextButton(AppIcons.Stop, stringResource(R.string.scenes_stop), viewModel::stop, tonal = true)
                    } else {
                        IconTextButton(AppIcons.Play, stringResource(R.string.scenes_run), { viewModel.run(scene) }, enabled = running == null && scene.steps.isNotEmpty())
                    }
                    RowIconButton(Icons.Filled.Edit, stringResource(R.string.scenes_edit), { onEdit(scene.id) })
                    val fav = scene.id in favorites
                    RowIconButton(
                        if (fav) Icons.Filled.Star else Icons.Outlined.Star,
                        stringResource(if (fav) R.string.favorite_remove else R.string.favorite_add),
                        { viewModel.toggleFavorite(scene) },
                    )
                    RowIconButton(Icons.Filled.Delete, stringResource(R.string.remotes_delete), { toDelete = scene })
                }
            }
        }
        progress?.let { p ->
            Text(
                if (p.waitMs > 0) stringResource(R.string.scenes_progress_wait, p.index + 1, p.total, p.waitMs) else stringResource(R.string.scenes_progress, p.index + 1, p.total),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        report?.steps?.forEachIndexed { i, r ->
            val text = when (r.status) {
                StepStatus.SENT -> stringResource(R.string.scenes_step_sent, i + 1)
                StepStatus.WAITED -> stringResource(R.string.scenes_step_waited, i + 1, r.step.delayMs)
                StepStatus.FAILED, StepStatus.SKIPPED -> stringResource(R.string.scenes_step_failed, i + 1, r.detail.orEmpty())
            }
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
        status?.let { Text(if (it == "ok") stringResource(R.string.scenes_done) else stringResource(R.string.scenes_problem, it), style = MaterialTheme.typography.bodyMedium) }
    }
    toDelete?.let { s ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.remotes_delete_title, s.name)) },
            confirmButton = { TextButton(onClick = { viewModel.delete(s); toDelete = null }) { Text(stringResource(R.string.remotes_delete)) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun SceneEditScreen(onDone: () -> Unit, viewModel: SceneEditViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onDone() }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.scenes_edit_title))
        OutlinedTextField(value = s.name, onValueChange = viewModel::setName, label = { Text(stringResource(R.string.setup_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.scenes_one_way), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StepsEditor(s.steps, catalog, viewModel::newId, viewModel::setSteps)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconTextButton(AppIcons.Save, stringResource(R.string.scenes_save), viewModel::save, enabled = s.name.isNotBlank())
            OutlinedButton(onClick = onDone, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.cancel)) }
        }
    }
}
