package id.sigapri.core

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.sigapri.core.data.local.SigapDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Migrasi Room v1 → v2 (kolom sheet "Ada laporan serupa" dibuang, Keputusan tambahan #22): laporan di outbox HP yang
 * belum terkirim tidak boleh hilang. Basis data v1 dibangun dari skema yang diekspor (`core/schemas/.../1.json`).
 */
@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repoRoot = File(System.getProperty("sigap.repoRoot") ?: error("sigap.repoRoot tidak diset"))

    @Test
    fun v1KeV2_laporanOutboxTetapAda_kolomSerupaHilang() {
        val name = "migrasi-v1.db"
        context.deleteDatabase(name)
        createV1(context.getDatabasePath(name).apply { parentFile?.mkdirs() })

        val db = Room.databaseBuilder(context, SigapDatabase::class.java, name).allowMainThreadQueries().build()
        val sql = db.openHelper.readableDatabase
        sql.query("SELECT id FROM outbox_report").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("laporan-lama", c.getString(0))
        }
        val columns = sql.query("PRAGMA table_info(outbox_report)").use { c -> buildList { while (c.moveToNext()) add(c.getString(1)) } }
        assertTrue("kolom serupa masih ada: $columns", columns.none { it.startsWith("similar") })
        assertEquals(2, sql.version)
        db.close()
    }

    /** Membuat basis data persis seperti skema v1 yang diekspor Room, berisi satu laporan outbox. */
    private fun createV1(file: File) {
        val schema = Json.parseToJsonElement(File(repoRoot, V1_SCHEMA).readText()).jsonObject.getValue("database").jsonObject
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { entity ->
                val table = entity.str("tableName")
                db.execSQL(entity.str("createSql").replace($$"${TABLE_NAME}", table))
                entity["indices"]?.jsonArray?.forEach { db.execSQL(it.jsonObject.str("createSql").replace($$"${TABLE_NAME}", table)) }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            val report = schema.getValue("entities").jsonArray.map { it.jsonObject }.first { it.str("tableName") == "outbox_report" }
            val required = report.getValue("fields").jsonArray.map { it.jsonObject }.filter { it["notNull"]?.jsonPrimitive?.boolean == true }
            val values = required.map { f ->
                when {
                    f.str("columnName") == "id" -> "'laporan-lama'"
                    f.str("affinity") == "TEXT" -> "'QUEUED'"
                    else -> "0"
                }
            }
            db.execSQL("INSERT INTO outbox_report (${required.joinToString { "`" + it.str("columnName") + "`" }}) VALUES (${values.joinToString()})")
            db.version = 1
        }
    }

    private fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content

    private companion object {
        const val V1_SCHEMA = "android/core/schemas/id.sigapri.core.data.local.SigapDatabase/1.json"
    }
}
