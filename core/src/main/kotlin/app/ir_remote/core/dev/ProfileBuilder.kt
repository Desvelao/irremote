package app.ir_remote.core.dev

import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.IrSignal
import app.ir_remote.core.model.IrValidationError
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.core.profiles.CommandIds

/** Why a profile edit was refused. Stable codes so the UI can map them to string resources. */
enum class BuildError { BLANK_NAME, BLANK_ID, DUPLICATE_ID, INVALID_SIGNAL, NOT_EDITABLE, UNKNOWN_COMMAND }

/** Outcome of an edit: the new profile, or the reason nothing changed. [details] lists signal problems. */
sealed interface BuildResult {
    data class Ok(val profile: RemoteProfile) : BuildResult
    data class Failed(val error: BuildError, val details: List<IrValidationError> = emptyList()) : BuildResult
}

/**
 * Pure edits of user profiles, so the advanced tools can create a profile and add signals to it. Every function
 * returns a new profile and never changes its input. Bundled and learned profiles are never edited in place:
 * [duplicate] makes an editable copy.
 */
object ProfileBuilder {
    /** Profiles the user may edit directly. */
    fun isEditable(profile: RemoteProfile): Boolean =
        profile.source == ProfileSource.USER_CREATED || profile.source == ProfileSource.IMPORTED

    /** Lower-case ASCII id made of letters, digits and underscores. Blank when [text] has none. */
    fun slug(text: String): String =
        text.lowercase().map { if (it in 'a'..'z' || it in '0'..'9') it else '_' }.joinToString("")
            .replace(Regex("_+"), "_").trim('_')

    /** `user_<slug>`, made unique against [existingIds] with a numeric suffix. */
    fun uniqueId(name: String, existingIds: Set<String>): String {
        val base = "user_" + slug(name).ifEmpty { "profile" }
        if (base !in existingIds) return base
        var n = 2
        while ("${base}_$n" in existingIds) n++
        return "${base}_$n"
    }

    fun newProfile(
        name: String,
        existingIds: Set<String>,
        category: DeviceCategory = DeviceCategory.GENERIC,
        manufacturer: String? = null,
        model: String? = null,
        notes: String? = null,
    ): BuildResult {
        if (name.isBlank()) return BuildResult.Failed(BuildError.BLANK_NAME)
        return BuildResult.Ok(
            RemoteProfile(
                id = uniqueId(name, existingIds),
                category = category,
                // The wizard lists profiles by manufacturer, so a profile without one would never be offered.
                manufacturer = manufacturer?.trim()?.ifEmpty { null } ?: name.trim(),
                model = model?.trim()?.ifEmpty { null },
                commands = emptyList(),
                source = ProfileSource.USER_CREATED,
                notes = notes?.trim()?.ifEmpty { null },
            ),
        )
    }

    /** An editable copy of any profile (bundled ones included) under a new id. */
    fun duplicate(profile: RemoteProfile, existingIds: Set<String>): RemoteProfile = profile.copy(
        id = uniqueId(listOfNotNull(profile.manufacturer, profile.model).joinToString(" ").ifBlank { profile.id }, existingIds),
        source = ProfileSource.USER_CREATED,
        version = 1,
    )

    /**
     * Adds a command, or replaces the one with the same id when [replace] is true. The id is normalised with [slug].
     * An empty [name] falls back to the id. The signal must pass the same validation as imported signals.
     */
    fun withCommand(
        profile: RemoteProfile,
        id: String,
        name: String,
        signal: IrSignal,
        notes: String? = null,
        replace: Boolean = false,
    ): BuildResult {
        if (!isEditable(profile)) return BuildResult.Failed(BuildError.NOT_EDITABLE)
        val cid = slug(id)
        if (cid.isEmpty()) return BuildResult.Failed(BuildError.BLANK_ID)
        val problems = signal.validate()
        if (problems.isNotEmpty()) return BuildResult.Failed(BuildError.INVALID_SIGNAL, problems)
        val existing = profile.commands.indexOfFirst { it.id == cid }
        if (existing >= 0 && !replace) return BuildResult.Failed(BuildError.DUPLICATE_ID)
        val command = IrCommand(cid, name.trim().ifEmpty { cid }, signal, notes?.trim()?.ifEmpty { null })
        val commands = if (existing >= 0) profile.commands.toMutableList().also { it[existing] = command } else profile.commands + command
        return BuildResult.Ok(profile.copy(commands = commands))
    }

    fun withoutCommand(profile: RemoteProfile, id: String): BuildResult {
        if (!isEditable(profile)) return BuildResult.Failed(BuildError.NOT_EDITABLE)
        if (profile.commands.none { it.id == id }) return BuildResult.Failed(BuildError.UNKNOWN_COMMAND)
        return BuildResult.Ok(profile.copy(commands = profile.commands.filterNot { it.id == id }))
    }

    /** Changes only the display name; the id stays so buttons and scenes that use it keep working. */
    fun renameCommand(profile: RemoteProfile, id: String, name: String): BuildResult {
        if (!isEditable(profile)) return BuildResult.Failed(BuildError.NOT_EDITABLE)
        if (profile.commands.none { it.id == id }) return BuildResult.Failed(BuildError.UNKNOWN_COMMAND)
        if (name.isBlank()) return BuildResult.Failed(BuildError.BLANK_NAME)
        return BuildResult.Ok(profile.copy(commands = profile.commands.map { if (it.id == id) it.copy(name = name.trim()) else it }))
    }

    /** Moves a command by [delta] places (negative is up), staying inside the list. */
    fun moveCommand(profile: RemoteProfile, id: String, delta: Int): BuildResult {
        if (!isEditable(profile)) return BuildResult.Failed(BuildError.NOT_EDITABLE)
        val from = profile.commands.indexOfFirst { it.id == id }
        if (from < 0) return BuildResult.Failed(BuildError.UNKNOWN_COMMAND)
        val to = (from + delta).coerceIn(0, profile.commands.lastIndex)
        val list = profile.commands.toMutableList()
        list.add(to, list.removeAt(from))
        return BuildResult.Ok(profile.copy(commands = list))
    }

    /** Standard command ids the profile does not have yet, in the order remotes show them. */
    fun suggestedIds(profile: RemoteProfile): List<String> {
        val have = profile.commands.map { it.id }.toSet()
        return STANDARD_IDS.filter { it !in have }
    }

    private val STANDARD_IDS = listOf(
        CommandIds.POWER, CommandIds.VOLUME_UP, CommandIds.VOLUME_DOWN, CommandIds.MUTE,
        CommandIds.CHANNEL_UP, CommandIds.CHANNEL_DOWN, CommandIds.UP, CommandIds.DOWN, CommandIds.LEFT,
        CommandIds.RIGHT, CommandIds.OK, CommandIds.BACK, CommandIds.HOME, CommandIds.MENU, CommandIds.INPUT,
    )
}
