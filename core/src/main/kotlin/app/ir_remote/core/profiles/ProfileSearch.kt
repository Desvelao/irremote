package app.ir_remote.core.profiles

import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.RemoteProfile

/** Offline lookup over a list of profiles. Matching ignores case. */
object ProfileSearch {
    /** Manufacturers that have at least one profile in [category], sorted. */
    fun manufacturers(profiles: List<RemoteProfile>, category: DeviceCategory): List<String> =
        profiles.filter { it.category == category }.mapNotNull { it.manufacturer }
            .distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

    fun search(
        profiles: List<RemoteProfile>,
        category: DeviceCategory? = null,
        manufacturer: String? = null,
        query: String = "",
    ): List<RemoteProfile> {
        val q = query.trim().lowercase()
        return profiles.filter { p ->
            (category == null || p.category == category) &&
                (manufacturer == null || p.manufacturer.equals(manufacturer, ignoreCase = true)) &&
                (q.isEmpty() || listOfNotNull(p.manufacturer, p.model, p.protocol, p.notes).any { q in it.lowercase() })
        }.sortedWith(compareBy({ it.manufacturer?.lowercase() }, { it.model?.lowercase() }, { it.id }))
    }
}
