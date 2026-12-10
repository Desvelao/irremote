package app.ir_remote.ui.favorites

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.advanced.Favorite
import app.ir_remote.core.advanced.FavoriteKind
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.MacroExecutor
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SectionLabel
import app.ir_remote.ui.remotes.commandLabel
import app.ir_remote.widget.FavoritesWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoriteItem(val favorite: Favorite, val title: String, val subtitle: String?, val commandId: String? = null)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repo: AdvancedRepository,
    private val executor: MacroExecutor,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val items: StateFlow<List<FavoriteItem>?> = combine(repo.observeFavorites(), repo.observeScenes()) { favs, scenes ->
        val catalog = executor.catalog()
        favs.mapNotNull { f ->
            when (f.kind) {
                FavoriteKind.DEVICE -> catalog.firstOrNull { it.deviceId == f.deviceId }?.let { FavoriteItem(f, it.deviceName, null) }
                FavoriteKind.SCENE -> scenes.firstOrNull { it.id == f.sceneId }?.let { FavoriteItem(f, it.name, null) }
                FavoriteKind.COMMAND -> catalog.firstOrNull { it.deviceId == f.deviceId }?.let { d ->
                    d.commands.firstOrNull { it.first == f.commandId }?.let { FavoriteItem(f, it.second, d.deviceName, it.first) }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun send(f: Favorite) {
        viewModelScope.launch {
            val steps = if (f.kind == FavoriteKind.SCENE) repo.getScene(f.sceneId.orEmpty())?.steps.orEmpty() else listOf(MacroStep("fav", f.deviceId, f.commandId))
            val r = executor.run(steps)
            _message.value = if (r.allSent) null else r.steps.firstOrNull { it.detail != null }?.detail ?: "failed"
        }
    }

    fun remove(f: Favorite) {
        viewModelScope.launch { repo.removeFavorite(f.id); FavoritesWidget.refresh(context) }
    }
}

@Composable
fun FavoritesScreen(onOpenRemote: (String) -> Unit, viewModel: FavoritesViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsState()
    val message by viewModel.message.collectAsState()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.nav_favorites))
        val list = items.orEmpty()
        if (items != null && list.isEmpty()) Text(stringResource(R.string.favorites_empty), style = MaterialTheme.typography.bodyMedium)
        listOf(
            FavoriteKind.DEVICE to R.string.favorites_remotes,
            FavoriteKind.SCENE to R.string.favorites_scenes,
            FavoriteKind.COMMAND to R.string.favorites_commands,
        ).forEach { (kind, label) ->
            val group = list.filter { it.favorite.kind == kind }
            if (group.isNotEmpty()) SectionLabel(stringResource(label))
            group.forEach { item ->
                AppPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(commandLabel(item.commandId.orEmpty())?.let { stringResource(it) } ?: item.title, style = MaterialTheme.typography.titleMedium)
                            item.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        if (kind == FavoriteKind.DEVICE) {
                            IconTextButton(AppIcons.Remote, stringResource(R.string.favorites_open), { onOpenRemote(item.favorite.deviceId.orEmpty()) })
                        } else {
                            IconTextButton(AppIcons.Play, stringResource(if (kind == FavoriteKind.SCENE) R.string.scenes_run else R.string.dev_send), { viewModel.send(item.favorite) })
                        }
                        RowIconButton(Icons.Filled.Star, stringResource(R.string.favorite_remove), { viewModel.remove(item.favorite) })
                    }
                }
            }
        }
        message?.let { Text(stringResource(R.string.tx_result_failed, it), style = MaterialTheme.typography.bodyMedium) }
    }
}
