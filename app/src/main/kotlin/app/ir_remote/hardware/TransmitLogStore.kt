package app.ir_remote.hardware

import app.ir_remote.core.ir.TransmitLogEntry
import app.ir_remote.core.ir.TransmitLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps the most recent transmissions in memory (newest first). Not persisted yet. */
@Singleton
class TransmitLogStore @Inject constructor() : TransmitLogger {
    private val _entries = MutableStateFlow<List<TransmitLogEntry>>(emptyList())
    val entries: StateFlow<List<TransmitLogEntry>> = _entries.asStateFlow()

    override fun log(entry: TransmitLogEntry) = _entries.update { (listOf(entry) + it).take(CAPACITY) }

    companion object {
        const val CAPACITY = 50
    }
}
