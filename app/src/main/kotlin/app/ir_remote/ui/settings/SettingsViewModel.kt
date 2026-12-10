package app.ir_remote.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.data.preferences.SettingsRepository
import app.ir_remote.data.repository.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import app.ir_remote.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val backup: BackupRepository,
) : ViewModel() {
    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage.asStateFlow()

    val themeMode: StateFlow<ThemeMode> =
        repository.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val developerMode: StateFlow<Boolean> =
        repository.developerMode.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setDeveloperMode(on: Boolean) {
        viewModelScope.launch { repository.setDeveloperMode(on) }
    }

    /** Builds the backup text; [write] stores it where the user chose (a file picked with the system picker). */
    fun backUp(write: suspend (String) -> Unit) {
        viewModelScope.launch {
            _backupMessage.value = try { write(backup.export()); "ok" } catch (e: Exception) { "error:" + (e.message ?: e::class.simpleName) }
        }
    }

    fun restore(read: suspend () -> String) {
        viewModelScope.launch {
            _backupMessage.value = try {
                backup.restore(read()).fold({ "restored:$it" }, { "error:" + it.message })
            } catch (e: Exception) { "error:" + (e.message ?: e::class.simpleName) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }
}
