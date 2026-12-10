package app.ir_remote.data.database

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the hand-written migration against the schema Room exports (no emulator needed). */
class MigrationSchemaTest {
    private fun schema(version: Int): String {
        val dir = File("schemas").listFiles { f -> f.isDirectory }!!.single()
        return File(dir, "$version.json").readText()
    }

    private fun creates(json: String): Set<String> {
        // createSql strings use `${TABLE_NAME}` as a placeholder for the table name.
        val tables = Regex("\"tableName\": \"(\\w+)\",\\s*\"createSql\": \"((?:[^\"\\\\]|\\\\.)*)\"").findAll(json)
            .map { it.groupValues[2].replace("\\\"", "\"").replace("\${TABLE_NAME}", it.groupValues[1]) }
        val indices = Regex("\"createSql\": \"(CREATE INDEX[^\"]*)\"").findAll(json).map { it.groupValues[1] }
        return (tables + indices).toSet()
    }

    @Test
    fun migrationCreatesExactlyWhatVersion2AddsToVersion1() {
        val v1 = creates(schema(1))
        val v2 = creates(schema(2))
        assertTrue(v1.isNotEmpty())
        val added = v2 - v1
        assertEquals("version 1 statements must be unchanged in version 2", emptySet<String>(), v1 - v2)
        // The exported index statements keep the ${TABLE_NAME} placeholder; the migration needs the real name.
        val normalized = added.map { it.replace(Regex("ON `\\$\\{TABLE_NAME}`"), "ON `?`") }.toSet()
        val migration = MIGRATION_1_2_SQL.map { it.replace(Regex("ON `\\w+`"), "ON `?`") }.toSet()
        assertEquals(normalized, migration)
        assertEquals(added.size, MIGRATION_1_2_SQL.size)
    }
}
