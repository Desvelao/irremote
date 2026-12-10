package app.ir_remote.ui.settings

/** Languages the app ships. [tag] is a BCP 47 language tag; [SYSTEM] follows the system language. */
enum class AppLanguage(val tag: String, val nativeName: String?) {
    SYSTEM("", null),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    GERMAN("de", "Deutsch"),
    FRENCH("fr", "Français"),
    ITALIAN("it", "Italiano"),
    ;

    companion object {
        /** Maps the app's stored locale tags (for example "es-ES" or "") to a language; unknown means [SYSTEM]. */
        fun fromTags(tags: String?): AppLanguage {
            val first = tags?.substringBefore(',')?.substringBefore('-')?.substringBefore('_')?.lowercase().orEmpty()
            return entries.firstOrNull { it.tag.isNotEmpty() && it.tag == first } ?: SYSTEM
        }
    }
}
