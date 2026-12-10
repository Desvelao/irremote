package app.ir_remote

import app.ir_remote.ui.settings.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test fun emptyOrNullIsSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTags(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTags(null))
    }

    @Test fun regionIsIgnored() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTags("es-MX"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromTags("de"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTags("fr,en"))
    }

    @Test fun unknownIsSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTags("ja"))
    }
}
