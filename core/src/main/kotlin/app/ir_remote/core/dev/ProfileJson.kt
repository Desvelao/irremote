package app.ir_remote.core.dev

import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.IrSignal
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.RemoteProfile

/** What an import produced: valid profiles, and a message for everything that was rejected. Nothing is executed. */
data class ImportResult(val profiles: List<RemoteProfile>, val errors: List<String>)

/** JSON export and import of profiles and commands, with a schema version (PLAN.md 11.8). */
object ProfileJson {
    const val SCHEMA = 1
    private const val TYPE = "ir_remote_profiles"

    fun export(profiles: List<RemoteProfile>): String = Json.write(
        mapOf("type" to TYPE, "schema" to SCHEMA, "profiles" to profiles.map(::profile)),
    )

    fun exportCommand(command: IrCommand): String = Json.write(mapOf("type" to "ir_remote_command", "schema" to SCHEMA, "command" to command(command)))

    private fun profile(p: RemoteProfile): Map<String, Any?> = linkedMapOf(
        "id" to p.id, "category" to p.category.id, "manufacturer" to p.manufacturer, "model" to p.model,
        "protocol" to p.protocol, "version" to p.version, "source" to p.source.name, "notes" to p.notes,
        "commands" to p.commands.map(::command),
    )

    private fun command(c: IrCommand): Map<String, Any?> = linkedMapOf(
        "id" to c.id, "name" to c.name, "notes" to c.notes, "signal" to signal(c.signal),
    )

    private fun signal(s: IrSignal): Map<String, Any?> = when (s) {
        is RawSignal -> linkedMapOf("type" to "raw", "frequencyHz" to s.frequencyHz, "timings" to s.timingsMicros, "repeat" to s.repeat)
        is ProtocolSignal -> linkedMapOf(
            "type" to "protocol", "protocol" to s.protocol, "address" to s.address, "command" to s.command,
            "bitLength" to s.bitLength, "frequencyHz" to s.frequencyHz,
        )
    }

    /** Imported profiles always get [ProfileSource.IMPORTED]. Signals that fail validation are rejected. */
    fun import(text: String): ImportResult {
        val root = try { Json.parse(text) } catch (e: Json.ParseException) { return ImportResult(emptyList(), listOf("Invalid JSON: ${e.message}")) }
        val map = root as? Map<*, *> ?: return ImportResult(emptyList(), listOf("Expected a JSON object"))
        if (map["type"] != TYPE) return ImportResult(emptyList(), listOf("Not an exported profile file"))
        val schema = (map["schema"] as? Long)?.toInt() ?: return ImportResult(emptyList(), listOf("Missing schema version"))
        if (schema > SCHEMA) return ImportResult(emptyList(), listOf("Schema $schema is newer than this app supports ($SCHEMA)"))
        val errors = mutableListOf<String>()
        val out = mutableListOf<RemoteProfile>()
        (map["profiles"] as? List<*>).orEmpty().forEachIndexed { i, raw ->
            try { out += readProfile(raw) } catch (e: IllegalArgumentException) { errors += "Profile ${i + 1}: ${e.message}" }
        }
        return ImportResult(out, errors)
    }

    private fun readProfile(raw: Any?): RemoteProfile {
        val m = raw as? Map<*, *> ?: throw IllegalArgumentException("not an object")
        val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("missing id")
        val commands = (m["commands"] as? List<*>).orEmpty().mapIndexed { i, c ->
            try { readCommand(c) } catch (e: IllegalArgumentException) { throw IllegalArgumentException("$id command ${i + 1}: ${e.message}") }
        }
        if (commands.map { it.id }.toSet().size != commands.size) throw IllegalArgumentException("$id has duplicate command ids")
        return RemoteProfile(
            id = id,
            category = DeviceCategory((m["category"] as? String) ?: DeviceCategory.GENERIC.id),
            manufacturer = m["manufacturer"] as? String,
            model = m["model"] as? String,
            protocol = m["protocol"] as? String,
            commands = commands,
            version = (m["version"] as? Long)?.toInt() ?: 1,
            source = ProfileSource.IMPORTED,
            notes = m["notes"] as? String,
        )
    }

    fun importCommand(text: String): Pair<IrCommand?, String?> {
        val root = try { Json.parse(text) } catch (e: Json.ParseException) { return null to "Invalid JSON: ${e.message}" }
        val m = root as? Map<*, *> ?: return null to "Expected a JSON object"
        if (m["type"] != "ir_remote_command") return null to "Not an exported command"
        return try { readCommand(m["command"]) to null } catch (e: IllegalArgumentException) { null to e.message }
    }

    private fun readCommand(raw: Any?): IrCommand {
        val m = raw as? Map<*, *> ?: throw IllegalArgumentException("not an object")
        val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("missing id")
        val s = m["signal"] as? Map<*, *> ?: throw IllegalArgumentException("$id has no signal")
        val signal: IrSignal = when (s["type"]) {
            "raw" -> RawSignal(
                frequencyHz = (s["frequencyHz"] as? Long)?.toInt() ?: throw IllegalArgumentException("$id: missing frequencyHz"),
                timingsMicros = ints(s["timings"], id),
                repeat = (s["repeat"] as? List<*>)?.let { ints(it, id) },
            )
            "protocol" -> ProtocolSignal(
                protocol = s["protocol"] as? String ?: "",
                address = s["address"] as? Long,
                command = s["command"] as? Long,
                bitLength = (s["bitLength"] as? Long)?.toInt(),
                frequencyHz = (s["frequencyHz"] as? Long)?.toInt(),
            )
            else -> throw IllegalArgumentException("$id: unknown signal type")
        }
        val errors = signal.validate()
        if (errors.isNotEmpty()) throw IllegalArgumentException("$id: " + errors.joinToString { "${it.code} ${it.detail}".trim() })
        return IrCommand(id, (m["name"] as? String)?.ifBlank { null } ?: id, signal, m["notes"] as? String)
    }

    private fun ints(v: Any?, id: String): List<Int> =
        (v as? List<*>)?.map { (it as? Long)?.toInt() ?: throw IllegalArgumentException("$id: timings must be integers") }
            ?: throw IllegalArgumentException("$id: missing timings")
}
