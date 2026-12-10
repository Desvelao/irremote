package app.ir_remote.hardware

import app.ir_remote.core.ir.SelectedTransmitter
import app.ir_remote.core.ir.TransmitterEntry
import app.ir_remote.data.preferences.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * All transmitters the app knows about (one `@IntoSet` binding per driver) and the user's choice. The engine sends
 * through [transmitter], which follows the choice.
 */
@Singleton
class TransmitterSelector @Inject constructor(
    entries: Set<@JvmSuppressWildcards TransmitterEntry>,
    private val settings: SettingsRepository,
) {
    val entries: List<TransmitterEntry> = entries.sortedBy { it.kind.ordinal }
    val selectedId: Flow<String?> = settings.transmitterId

    @Volatile private var current: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        scope.launch { settings.transmitterId.collect { current = it } }
    }

    val transmitter = SelectedTransmitter({ this.entries }, { current })

    suspend fun select(id: String) {
        current = id
        settings.setTransmitterId(id)
    }
}
