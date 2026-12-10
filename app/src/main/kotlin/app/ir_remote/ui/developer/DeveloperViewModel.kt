package app.ir_remote.ui.developer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.BuildConfig
import app.ir_remote.R
import app.ir_remote.core.dev.BuildError
import app.ir_remote.core.dev.BuildResult
import app.ir_remote.core.dev.ProfileBuilder
import app.ir_remote.core.dev.ProfileJson
import app.ir_remote.core.dev.ProtocolTester
import app.ir_remote.core.dev.RawText
import app.ir_remote.core.dev.TestOutcome
import app.ir_remote.core.ir.IrCaptureEvent
import app.ir_remote.core.ir.IrReceiver
import app.ir_remote.core.ir.IrSender
import app.ir_remote.core.ir.SendContext
import app.ir_remote.core.ir.TransmitLogEntry
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.ir.defaultProtocolRegistry
import app.ir_remote.core.learning.CaptureAnalysis
import app.ir_remote.core.learning.CaptureAnalyzer
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.IrSignal
import app.ir_remote.core.model.IrValidationError
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.data.repository.ProfileRepository
import app.ir_remote.hardware.TransmitLogStore
import app.ir_remote.hardware.TransmitterSelector
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DevState(
    // Raw editor
    val frequency: String = "38000",
    val timings: String = "",
    val repeat: String = "",
    val rawNotes: String = "",
    // Protocol editor
    val protocol: String = "nec",
    val address: String = "0",
    val command: String = "0",
    val bitLength: String = "12",
    // Analysis of pasted timings (manual; not a live capture)
    val analyzeFrequency: String = "",
    val analyzeTimings: String = "",
    val analysis: CaptureAnalysis? = null,
    val analyzeError: String? = null,
    // Sending
    val pending: IrSignal? = null,
    val result: TransmitResult? = null,
    // Tests and comparison
    val tests: List<TestOutcome>? = null,
    val compareA: String = "",
    val compareB: String = "",
    val comparison: String? = null,
    // Import / export
    val exportText: String = "",
    val importText: String = "",
    val importMessage: String? = null,
    // Profiles
    val profileId: String? = null,
    val newName: String = "",
    val newManufacturer: String = "",
    val newModel: String = "",
    val newCategory: String = DeviceCategory.TV.id,
    val profileMessage: String? = null,
    val confirmDeleteProfile: Boolean = false,
    val renameCommandId: String? = null,
    val renameText: String = "",
    // "Add to profile" dialog: the signal being added and where it goes
    val addSignal: IrSignal? = null,
    val addProfileId: String? = null,
    val addCommandId: String = "",
    val addName: String = "",
    val addError: String? = null,
    val addCanReplace: Boolean = false,
)

@HiltViewModel
class DeveloperViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sender: IrSender,
    private val selector: TransmitterSelector,
    private val receiver: IrReceiver,
    private val profiles: ProfileRepository,
    log: TransmitLogStore,
) : ViewModel() {
    private val registry = defaultProtocolRegistry()
    private val analyzer = CaptureAnalyzer(registry)
    private val _state = MutableStateFlow(DevState())
    val state: StateFlow<DevState> = _state.asStateFlow()
    val log: StateFlow<List<TransmitLogEntry>> = log.entries

    val protocols: List<String> = registry.all().map { it.id }
    val engineVersion: String = BuildConfig.VERSION_NAME
    /** The transmitter the engine is using right now. */
    val transmitter get() = selector.transmitter
    val receiverAvailable get() = receiver.isAvailable()

    fun update(block: DevState.() -> DevState) = _state.update(block)

    /** Every profile, bundled ones included (they can be duplicated, not edited). */
    val profileList: StateFlow<List<RemoteProfile>> = flow {
        profiles.ensureSeeded()
        emitAll(profiles.observeAll())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun profile(id: String?): RemoteProfile? = profileList.value.firstOrNull { it.id == id }

    private fun errorText(r: BuildResult.Failed): String = when (r.error) {
        BuildError.BLANK_NAME -> context.getString(R.string.dev_err_blank_name)
        BuildError.BLANK_ID -> context.getString(R.string.dev_err_blank_id)
        BuildError.DUPLICATE_ID -> context.getString(R.string.dev_err_duplicate)
        BuildError.INVALID_SIGNAL -> context.getString(R.string.dev_err_invalid_signal, r.details.joinToString { describe(it) })
        BuildError.NOT_EDITABLE -> context.getString(R.string.dev_err_not_editable)
        BuildError.UNKNOWN_COMMAND -> context.getString(R.string.dev_err_unknown_command)
    }

    fun selectProfile(id: String) = _state.update { it.copy(profileId = id, profileMessage = null, confirmDeleteProfile = false) }

    fun createProfile() {
        val s = _state.value
        val r = ProfileBuilder.newProfile(
            s.newName, profileList.value.map { it.id }.toSet(), DeviceCategory(s.newCategory), s.newManufacturer, s.newModel,
        )
        when (r) {
            is BuildResult.Failed -> _state.update { it.copy(profileMessage = errorText(r)) }
            is BuildResult.Ok -> viewModelScope.launch {
                profiles.save(r.profile)
                _state.update {
                    it.copy(
                        profileId = r.profile.id, newName = "", newManufacturer = "", newModel = "",
                        profileMessage = context.getString(R.string.dev_msg_created, r.profile.manufacturer ?: r.profile.id),
                    )
                }
            }
        }
    }

    fun duplicateProfile(id: String) {
        val p = profile(id) ?: return
        val copy = ProfileBuilder.duplicate(p, profileList.value.map { it.id }.toSet())
        viewModelScope.launch {
            profiles.save(copy)
            _state.update { it.copy(profileId = copy.id, profileMessage = context.getString(R.string.dev_msg_created, copy.manufacturer ?: copy.id)) }
        }
    }

    fun askDeleteProfile(ask: Boolean) = _state.update { it.copy(confirmDeleteProfile = ask) }

    fun deleteProfile() {
        val p = profile(_state.value.profileId)?.takeIf(ProfileBuilder::isEditable) ?: return
        viewModelScope.launch {
            profiles.delete(p.id)
            _state.update { it.copy(profileId = null, confirmDeleteProfile = false, profileMessage = null) }
        }
    }

    /** Applies an edit of the selected profile and stores the result, or shows why it was refused. */
    private fun edit(profileId: String?, change: (RemoteProfile) -> BuildResult, onDone: (RemoteProfile) -> Unit = {}, onFail: (BuildResult.Failed) -> Unit = {}) {
        val p = profile(profileId) ?: return
        when (val r = change(p)) {
            is BuildResult.Failed -> { _state.update { it.copy(profileMessage = errorText(r)) }; onFail(r) }
            is BuildResult.Ok -> viewModelScope.launch { profiles.save(r.profile); onDone(r.profile) }
        }
    }

    fun deleteCommand(id: String) = edit(_state.value.profileId, { ProfileBuilder.withoutCommand(it, id) })

    fun moveCommand(id: String, delta: Int) = edit(_state.value.profileId, { ProfileBuilder.moveCommand(it, id, delta) })

    fun askRename(id: String?, current: String = "") = _state.update { it.copy(renameCommandId = id, renameText = current) }

    fun confirmRename() {
        val s = _state.value
        val id = s.renameCommandId ?: return
        edit(s.profileId, { ProfileBuilder.renameCommand(it, id, s.renameText) }, onDone = { askRename(null) })
    }

    /** Sends one command of a profile. It asks for confirmation like every hand-made signal. */
    fun requestSendCommand(command: IrCommand) = requestSend(command.signal)

    /** Opens the "Add to profile" dialog for [signal], defaulting to the selected profile if it is editable. */
    fun startAdd(signal: IrSignal?) {
        if (signal == null) return
        val selected = profile(_state.value.profileId)?.takeIf(ProfileBuilder::isEditable)
            ?: profileList.value.firstOrNull(ProfileBuilder::isEditable)
        _state.update {
            it.copy(addSignal = signal, addProfileId = selected?.id, addCommandId = "", addName = "", addError = null, addCanReplace = false)
        }
    }

    fun cancelAdd() = _state.update { it.copy(addSignal = null, addError = null, addCanReplace = false) }

    fun confirmAdd(replace: Boolean = false) {
        val s = _state.value
        val signal = s.addSignal ?: return
        if (profile(s.addProfileId) == null) {
            _state.update { it.copy(addError = context.getString(R.string.dev_add_no_profile)) }
            return
        }
        edit(
            s.addProfileId,
            { ProfileBuilder.withCommand(it, s.addCommandId, s.addName, signal, replace = replace) },
            onDone = { p ->
                _state.update {
                    it.copy(
                        addSignal = null, addError = null, addCanReplace = false, profileId = p.id,
                        profileMessage = context.getString(R.string.dev_msg_added, ProfileBuilder.slug(s.addCommandId), p.manufacturer ?: p.id),
                    )
                }
            },
            onFail = { f -> _state.update { it.copy(addError = errorText(f), addCanReplace = f.error == BuildError.DUPLICATE_ID) } },
        )
    }

    /** Signal described by the raw editor, or the problems with it. */
    fun rawSignal(s: DevState = _state.value): Pair<RawSignal?, List<String>> {
        val freq = s.frequency.trim().toIntOrNull() ?: return null to listOf(context.getString(R.string.dev_err_frequency))
        val (t, e) = RawText.parse(s.timings)
        if (t == null) return null to listOf(e.orEmpty())
        val (r, re) = if (s.repeat.isBlank()) null to null else RawText.parse(s.repeat)
        if (re != null) return null to listOf(context.getString(R.string.dev_err_repeat, re))
        val signal = RawSignal(freq, t, r)
        return signal to signal.validate().map(::describe)
    }

    /** Signal described by the protocol editor and the raw timings it produces, or the problem. */
    fun protocolSignal(s: DevState = _state.value): Pair<ProtocolSignal?, RawSignal?> {
        val sig = ProtocolSignal(
            s.protocol, s.address.trim().toLongOrNull(), s.command.trim().toLongOrNull(),
            if (s.protocol == "sony") s.bitLength.trim().toIntOrNull() else null,
        )
        return sig to registry.find(s.protocol)?.encode(sig)
    }

    private fun describe(e: IrValidationError) = "${e.code.name.lowercase().replace('_', ' ')} ${e.detail}".trim()

    /** Asks for confirmation; the signal is only sent from [confirmSend] (PLAN.md 11.9). */
    fun requestSend(signal: IrSignal?) = _state.update { it.copy(pending = signal, result = null) }

    fun cancelSend() = _state.update { it.copy(pending = null) }

    fun confirmSend(label: String) {
        val signal = _state.value.pending ?: return
        _state.update { it.copy(pending = null) }
        viewModelScope.launch {
            val r = sender.send(signal, SendContext(device = "Developer", command = label))
            _state.update { it.copy(result = r) }
        }
    }

    fun exportRawCommand(): String? {
        val raw = rawSignal().first ?: return null
        val s = _state.value
        return ProfileJson.exportCommand(IrCommand("dev_raw", "Developer raw command", raw, s.rawNotes.ifBlank { null }))
    }

    fun analyze() {
        val s = _state.value
        val (t, e) = RawText.parse(s.analyzeTimings)
        if (t == null) { _state.update { it.copy(analysis = null, analyzeError = e) }; return }
        val carrier = s.analyzeFrequency.trim().takeIf { it.isNotEmpty() }?.let { it.toIntOrNull() ?: return _state.update { st -> st.copy(analysis = null, analyzeError = context.getString(R.string.dev_err_carrier)) } }
        _state.update { it.copy(analysis = analyzer.analyze(IrCaptureEvent.Captured(t, carrier, 0L, "manual entry")), analyzeError = null) }
    }

    fun runTests() = _state.update {
        it.copy(tests = ProtocolTester.run(registry, listOf(ProtocolSignal("rc5", 5, 35), ProtocolSignal("samsung", 7, 2), ProtocolSignal("sony", 0x1A, 0x7F, 15))))
    }

    fun compare() {
        val s = _state.value
        val a = RawText.parse(s.compareA).first
        val b = RawText.parse(s.compareB).first
        val msg = if (a == null || b == null || a.size < 2 || b.size < 2) {
            context.getString(R.string.dev_err_compare)
        } else {
            val c = ProtocolTester.compare(RawSignal(38_000, a), RawSignal(38_000, b))
            context.getString(
                R.string.dev_compare_result,
                context.getString(if (c.matches) R.string.dev_compare_match else R.string.dev_compare_different),
                a.size, b.size, (c.maxDeviation * 100).toInt(), (c.meanDeviation * 100).toInt(),
            )
        }
        _state.update { it.copy(comparison = msg) }
    }

    fun buildExport() {
        viewModelScope.launch {
            profiles.ensureSeeded()
            val all = profiles.observeAll().first()
            _state.update { it.copy(exportText = ProfileJson.export(all)) }
        }
    }

    /** Imported profiles are stored as separate copies (`imported_<id>`) so they never replace bundled ones. */
    fun import() {
        val r = ProfileJson.import(_state.value.importText)
        viewModelScope.launch {
            r.profiles.forEach { p ->
                val id = if (p.id.startsWith("imported_")) p.id else "imported_${p.id}"
                profiles.save(p.copy(id = id, source = ProfileSource.IMPORTED))
            }
            val msg = context.getString(R.string.dev_import_result, r.profiles.size) + if (r.errors.isEmpty()) "" else ". " + r.errors.joinToString("; ")
            _state.update { it.copy(importMessage = msg) }
        }
    }
}
