/**
 *     Goodtime Productivity
 *     Copyright (C) Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.apps.adrcotfas.goodtime.data.local

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.apps.adrcotfas.goodtime.data.local.migrations.MIGRATIONS
import com.apps.adrcotfas.goodtime.data.local.migrations.MIGRATION_10_11
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoxioMigrationTest {
    @Test
    fun `migrations include 10 to 11 and execute expected Foxio DDL`() {
        assertEquals(10, MIGRATION_10_11.startVersion)
        assertEquals(11, MIGRATION_10_11.endVersion)
        assertTrue(MIGRATIONS.any { it.startVersion == 9 && it.endVersion == 10 })
        assertTrue(MIGRATIONS.any { it.startVersion == 10 && it.endVersion == 11 })

        val executedSql = mutableListOf<String>()
        val recordingConnection =
            object : SQLiteConnection {
                override fun prepare(sql: String): SQLiteStatement {
                    executedSql.add(sql.trim())
                    return object : SQLiteStatement {
                        override fun bindBlob(index: Int, value: ByteArray) = Unit

                        override fun bindDouble(index: Int, value: Double) = Unit

                        override fun bindLong(index: Int, value: Long) = Unit

                        override fun bindText(index: Int, value: String) = Unit

                        override fun bindNull(index: Int) = Unit

                        override fun getBlob(index: Int): ByteArray = byteArrayOf()

                        override fun getDouble(index: Int): Double = 0.0

                        override fun getLong(index: Int): Long = 0L

                        override fun getText(index: Int): String = ""

                        override fun isNull(index: Int): Boolean = true

                        override fun getColumnCount(): Int = 0

                        override fun getColumnName(index: Int): String = ""

                        override fun getColumnType(index: Int): Int = 0

                        override fun step(): Boolean = false

                        override fun reset() = Unit

                        override fun clearBindings() = Unit

                        override fun close() = Unit
                    }
                }

                override fun close() = Unit
            }

        MIGRATION_10_11.migrate(recordingConnection)
        val joined = executedSql.joinToString("\n")
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `foxioTokenWallet`"))
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `foxioDailyAppUsage`"))
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `foxioShieldEvent`"))
        assertTrue(joined.contains("CREATE INDEX IF NOT EXISTS `index_foxioShieldEvent_timestampMs`"))
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS `foxioStudyChannel`"))

        val schemaFile =
            File("schemas/com.apps.adrcotfas.goodtime.data.local.ProductivityDatabase/11.json")
        if (schemaFile.exists()) {
            val schemaText = schemaFile.readText()
            assertTrue(schemaText.contains("\"tableName\": \"foxioTokenWallet\""))
            assertTrue(schemaText.contains("\"tableName\": \"foxioDailyAppUsage\""))
            assertTrue(schemaText.contains("\"tableName\": \"foxioShieldEvent\""))
            assertTrue(schemaText.contains("\"tableName\": \"foxioStudyChannel\""))
        }
    }
}
