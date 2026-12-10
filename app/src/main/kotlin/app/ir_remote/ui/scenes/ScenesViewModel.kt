package app.ir_remote.ui.scenes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.core.advanced.FavoriteKind
import app.ir_remote.core.advanced.MacroProgress
import app.ir_remote.core.advanced.MacroReport
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.core.advanced.Scene
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.CatalogEntry
import app.ir_remote.data.repository.MacroExecutor
import app.ir_remote.util.AppEnvironment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScenesViewModel @Inject constructor(
    private val repo: AdvancedRepository,
    private val executor: MacroExecutor,
) : ViewModel() {
    val scenes: StateFlow<List<Scene>?> = repo.observeScenes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val favoriteSceneIds: StateFlow<Set<String>> = repo.observeFavorites()
        .map { l -> l.filter { it.kind == FavoriteKind.SCENE }.mapNotNull { it.sceneId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()
    private val _running = MutableStateFlow<String?>(null)
    val running: StateFlow<String?> = _running.asStateFlow()
    private var job: Job? = null

    private val _progress = MutableStateFlow<MacroProgress?>(null)
    val progress: StateFlow<MacroProgress?> = _progress.asStateFlow()
    private val _report = MutableStateFlow<MacroReport?>(null)
    val report: StateFlow<MacroReport?> = _report.asStateFlow()

    fun run(scene: Scene) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _running.value = scene.id
            _status.value = null
            _report.value = null
            try {
                val r = executor.run(scene.steps) { _progress.value = it }
                _report.value = r
                _status.value = if (r.allSent) "ok" else r.steps.firstOrNull { it.detail != null }?.detail ?: "failed"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _status.value = e.message ?: e::class.simpleName.orEmpty()
            } finally {
                _running.value = null
                _progress.value = null
            }
        }
    }

    fun stop() { job?.cancel(); _running.value = null }

    fun toggleFavorite(scene: Scene) { viewModelScope.launch { repo.toggleFavorite(FavoriteKind.SCENE, sceneId = scene.id) } }

    fun delete(scene: Scene) { viewModelScope.launch { repo.deleteScene(scene.id) } }
}

data class SceneEditState(val loaded: Boolean = false, val name: String = "", val steps: List<MacroStep> = emptyList(), val saved: Boolean = false)

@HiltViewModel
class SceneEditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: AdvancedRepository,
    private val executor: MacroExecutor,
    private val env: AppEnvironment,
) : ViewModel() {
    private val sceneId: String = savedState["sceneId"] ?: "new"
    private val _state = MutableStateFlow(SceneEditState())
    val state: StateFlow<SceneEditState> = _state.asStateFlow()
    private val _catalog = MutableStateFlow<List<CatalogEntry>>(emptyList())
    val catalog: StateFlow<List<CatalogEntry>> = _catalog.asStateFlow()

    init {
        viewModelScope.launch {
            _catalog.value = executor.catalog()
            val scene = if (sceneId == "new") null else repo.getScene(sceneId)
            _state.value = SceneEditState(loaded = true, name = scene?.name.orEmpty(), steps = scene?.steps.orEmpty())
        }
    }

    fun newId() = env.newId()
    fun setName(name: String) = _state.update { it.copy(name = name) }
    fun setSteps(steps: List<MacroStep>) = _state.update { it.copy(steps = steps) }

    fun save() {
        val s = _state.value
        if (s.name.isBlank()) return
        viewModelScope.launch {
            repo.saveScene(Scene(if (sceneId == "new") env.newId() else sceneId, s.name.trim(), 0, s.steps))
            _state.update { it.copy(saved = true) }
        }
    }
}
