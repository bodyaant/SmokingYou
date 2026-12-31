package com.smokingtracker.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.lang.reflect.Proxy

class SmokingDatabaseMigrationTest {

    private fun createCapturingDb(capturedSql: MutableList<String>): SupportSQLiteDatabase {
        return Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty() && args[0] is String) {
                capturedSql.add(args[0] as String)
            }
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                Float::class.javaPrimitiveType -> 0f
                Double::class.javaPrimitiveType -> 0.0
                else -> null
            }
        } as SupportSQLiteDatabase
    }

    @Test
    fun `migration 1 to 2 adds isResisted column with default 0`() {
        assertEquals(1, MIGRATION_1_2.startVersion)
        assertEquals(2, MIGRATION_1_2.endVersion)

        val executedSql = mutableListOf<String>()
        MIGRATION_1_2.migrate(createCapturingDb(executedSql))

        assertEquals(1, executedSql.size)
        assertTrue(
            executedSql[0].contains("ALTER TABLE smoking_entries ADD COLUMN isResisted INTEGER NOT NULL DEFAULT 0"),
        )
    }

    @Test
    fun `migration 2 to 3 recreates table with trigger_name, preserves rows, and adds timestamp index`() {
        assertEquals(2, MIGRATION_2_3.startVersion)
        assertEquals(3, MIGRATION_2_3.endVersion)

        val executedSql = mutableListOf<String>()
        MIGRATION_2_3.migrate(createCapturingDb(executedSql))

        assertEquals(5, executedSql.size)
        assertTrue(executedSql[0].contains("CREATE TABLE IF NOT EXISTS `smoking_entries_new`"))
        assertTrue(executedSql[0].contains("`trigger_name` TEXT"))
        assertTrue(executedSql[0].contains("`isResisted` INTEGER NOT NULL DEFAULT 0"))

        assertTrue(executedSql[1].contains("INSERT INTO `smoking_entries_new` (`id`, `timestamp`, `trigger_name`, `isResisted`)"))
        assertTrue(executedSql[1].contains("SELECT `id`, `timestamp`, `trigger`, `isResisted` FROM `smoking_entries`"))

        assertEquals("DROP TABLE `smoking_entries`", executedSql[2])
        assertEquals("ALTER TABLE `smoking_entries_new` RENAME TO `smoking_entries`", executedSql[3])
        assertEquals(
            "CREATE INDEX IF NOT EXISTS `index_smoking_entries_timestamp` ON `smoking_entries` (`timestamp`)",
            executedSql[4],
        )
    }

    @Test
    fun `exported Room schema files exist and match v3 schema expectations`() {
        val candidates = listOf(
            File("schemas/com.smokingtracker.data.local.SmokingDatabase"),
            File("app/schemas/com.smokingtracker.data.local.SmokingDatabase"),
        )
        val schemaDir = candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate Room schemas directory from working dir: ${File(".").absolutePath}")

        val schema1 = File(schemaDir, "1.json")
        val schema2 = File(schemaDir, "2.json")
        val schema3 = File(schemaDir, "3.json")

        assertTrue(schema1.isFile, "Missing 1.json schema")
        assertTrue(schema2.isFile, "Missing 2.json schema")
        assertTrue(schema3.isFile, "Missing 3.json schema")

        val v2Text = schema2.readText()
        assertTrue(v2Text.contains("\"columnName\": \"isResisted\""))
        assertTrue(v2Text.contains("\"columnName\": \"trigger\""))

        val v3Text = schema3.readText()
        assertTrue(v3Text.contains("\"columnName\": \"trigger_name\""))
        assertTrue(v3Text.contains("\"name\": \"index_smoking_entries_timestamp\""))
    }
}
