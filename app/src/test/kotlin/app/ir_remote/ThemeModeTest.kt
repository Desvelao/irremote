package app.ir_remote

import app.ir_remote.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun knownNamesParse() = assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))

    @Test
    fun missingOrUnknownFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("SEPIA"))
    }
}
