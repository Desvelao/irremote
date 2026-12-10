package app.ir_remote.core.advanced

import app.ir_remote.core.dev.Json
import app.ir_remote.core.dev.ProfileJson
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.HomeRoom
import app.ir_remote.core.model.LearnedSignal
import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.RemoteProfile

/** Everything the user created. Bundled profiles are not part of it: they ship with the app. */
data class Backup(
    val rooms: List<HomeRoom> = emptyList(),
    val devices: List<Device> = emptyList(),
    val profiles: List<RemoteProfile> = emptyList(),
    val learned: List<LearnedSignal> = emptyList(),
    val favorites: List<Favorite> = emptyList(),
    val scenes: List<Scene> = emptyList(),
    val buttons: List<CustomButton> = emptyList(),
)

data class BackupResult(val backup: Backup?, val error: String?)

/** Versioned JSON backup (data only, never executed). Restoring merges by id and deletes nothing. */
object BackupJson {
    const val SCHEMA = 1
    private const val TYPE = "ir_remote_backup"

    fun export(b: Backup, exportedAt: Long): String = Json.write(
        linkedMapOf(
            "type" to TYPE, "schema" to SCHEMA, "exportedAt" to exportedAt,
            "rooms" to b.rooms.map { linkedMapOf("id" to it.id, "name" to it.name, "sortOrder" to it.sortOrder) },
            "devices" to b.devices.map {
                linkedMapOf(
                    "id" to it.id, "name" to it.name, "category" to it.category.id, "manufacturer" to it.manufacturer,
                    "model" to it.model, "roomId" to it.roomId, "profileId" to it.profileId, "createdAt" to it.createdAt,
                )
            },
            // Profiles reuse the profile JSON, embedded as parsed data.
            "profiles" to (Json.parse(ProfileJson.export(b.profiles)) as Map<*, *>)["profiles"],
            "learned" to b.learned.map {
                linkedMapOf(
                    "id" to it.id, "deviceId" to it.deviceId, "commandId" to it.commandId, "capturedAt" to it.capturedAt,
                    "frequencyHz" to it.raw.frequencyHz, "timings" to it.raw.timingsMicros, "repeat" to it.raw.repeat,
                    "protocol" to it.protocol, "status" to it.decodingStatus.name, "receiver" to it.receiverInfo,
                )
            },
            "favorites" to b.favorites.map {
                linkedMapOf(
                    "id" to it.id, "kind" to it.kind.name, "deviceId" to it.deviceId, "commandId" to it.commandId,
                    "sceneId" to it.sceneId, "sortOrder" to it.sortOrder,
                )
            },
            "scenes" to b.scenes.map { linkedMapOf("id" to it.id, "name" to it.name, "sortOrder" to it.sortOrder, "steps" to it.steps.map(::step)) },
            "buttons" to b.buttons.map {
                linkedMapOf(
                    "id" to it.id, "deviceId" to it.deviceId, "label" to it.label, "icon" to it.icon, "color" to it.color,
                    "span" to it.span, "sortOrder" to it.sortOrder, "group" to it.group, "steps" to it.steps.map(::step),
                )
            },
        ),
    )

    private fun step(s: MacroStep) = linkedMapOf(
        "id" to s.id, "deviceId" to s.deviceId, "commandId" to s.commandId, "delayMs" to s.delayMs, "repeats" to s.repeats,
    )

    fun import(text: String): BackupResult {
        val root = try { Json.parse(text) } catch (e: Json.ParseException) { return BackupResult(null, "Invalid JSON: ${e.message}") }
        val m = root as? Map<*, *> ?: return BackupResult(null, "Expected a JSON object")
        if (m["type"] != TYPE) return BackupResult(null, "Not a backup file")
        val schema = (m["schema"] as? Long)?.toInt() ?: return BackupResult(null, "Missing schema version")
        if (schema > SCHEMA) return BackupResult(null, "Backup schema $schema is newer than this app supports ($SCHEMA)")
        return try {
            val profiles = ProfileJson.import(Json.write(mapOf("type" to "ir_remote_profiles", "schema" to 1, "profiles" to (m["profiles"] ?: emptyList<Any>()))))
            if (profiles.errors.isNotEmpty()) return BackupResult(null, profiles.errors.joinToString("; "))
            BackupResult(
                Backup(
                    rooms = list(m["rooms"]).map { HomeRoom(str(it, "id"), str(it, "name"), int(it, "sortOrder")) },
                    devices = list(m["devices"]).map {
                        Device(
                            str(it, "id"), str(it, "name"), DeviceCategory(opt(it, "category") ?: DeviceCategory.GENERIC.id),
                            opt(it, "manufacturer"), opt(it, "model"), opt(it, "roomId"), opt(it, "profileId"), long(it, "createdAt"),
                        )
                    },
                    // Restored profiles keep their original ids and are marked as user data again.
                    profiles = profiles.profiles,
                    learned = list(m["learned"]).map {
                        val raw = RawSignal(int(it, "frequencyHz"), ints(it["timings"]), (it["repeat"] as? List<*>)?.let(::ints))
                        val errors = raw.validate()
                        require(errors.isEmpty()) { "learned signal ${it["id"]}: ${errors.first().code}" }
                        LearnedSignal(
                            str(it, "id"), str(it, "deviceId"), str(it, "commandId"), long(it, "capturedAt"), raw,
                            opt(it, "protocol"), DecodingStatus.valueOf(opt(it, "status") ?: "UNKNOWN_PROTOCOL"), opt(it, "receiver"),
                        )
                    },
                    favorites = list(m["favorites"]).map {
                        Favorite(str(it, "id"), FavoriteKind.valueOf(str(it, "kind")), opt(it, "deviceId"), opt(it, "commandId"), opt(it, "sceneId"), int(it, "sortOrder"))
                    },
                    scenes = list(m["scenes"]).map { Scene(str(it, "id"), str(it, "name"), int(it, "sortOrder"), steps(it["steps"])) },
                    buttons = list(m["buttons"]).map {
                        CustomButton(
                            str(it, "id"), str(it, "deviceId"), str(it, "label"), opt(it, "icon"), opt(it, "color"),
                            int(it, "span").coerceIn(1, CustomButton.MAX_SPAN), int(it, "sortOrder"), opt(it, "group"), steps(it["steps"]),
                        )
                    },
                ),
                null,
            )
        } catch (e: IllegalArgumentException) {
            BackupResult(null, e.message ?: "Invalid backup")
        }
    }

    private fun steps(v: Any?): List<MacroStep> = list(v).map {
        MacroStep(str(it, "id"), opt(it, "deviceId"), opt(it, "commandId"), long(it, "delayMs"), int(it, "repeats"))
    }

    private fun list(v: Any?): List<Map<*, *>> = (v as? List<*>).orEmpty().map { it as? Map<*, *> ?: throw IllegalArgumentException("Expected an object in a list") }
    private fun ints(v: Any?): List<Int> = (v as? List<*>)?.map { (it as? Long)?.toInt() ?: throw IllegalArgumentException("Timings must be integers") } ?: throw IllegalArgumentException("Missing timings")
    private fun str(m: Map<*, *>, k: String): String = (m[k] as? String)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("Missing $k")
    private fun opt(m: Map<*, *>, k: String): String? = m[k] as? String
    private fun int(m: Map<*, *>, k: String): Int = (m[k] as? Long)?.toInt() ?: 0
    private fun long(m: Map<*, *>, k: String): Long = m[k] as? Long ?: 0L
}
