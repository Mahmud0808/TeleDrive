package com.drdisagree.teledrive.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.drdisagree.teledrive.data.local.database.MIGRATION_11_12
import com.drdisagree.teledrive.data.local.database.MIGRATION_12_13
import com.drdisagree.teledrive.data.local.database.MIGRATION_13_14
import com.drdisagree.teledrive.data.local.database.MIGRATION_14_15
import com.drdisagree.teledrive.data.local.database.MIGRATION_15_16
import com.drdisagree.teledrive.data.local.database.MIGRATION_16_17
import com.drdisagree.teledrive.data.local.database.MIGRATION_17_18
import com.drdisagree.teledrive.data.local.database.MIGRATION_18_19
import com.drdisagree.teledrive.data.local.database.MIGRATION_19_20
import com.drdisagree.teledrive.data.local.database.MIGRATION_20_21
import com.drdisagree.teledrive.data.local.database.MIGRATION_21_22
import com.drdisagree.teledrive.data.local.database.MIGRATION_22_23
import com.drdisagree.teledrive.data.local.database.MIGRATION_23_24
import com.drdisagree.teledrive.data.local.database.MIGRATION_24_25
import com.drdisagree.teledrive.data.local.database.MIGRATION_25_26
import com.drdisagree.teledrive.data.local.database.MIGRATION_26_27
import com.drdisagree.teledrive.data.local.database.MIGRATION_27_28
import com.drdisagree.teledrive.data.local.database.MIGRATION_28_29
import com.drdisagree.teledrive.data.local.database.MIGRATION_29_30
import com.drdisagree.teledrive.data.local.database.MIGRATION_30_31
import com.drdisagree.teledrive.data.local.database.MIGRATION_31_32
import com.drdisagree.teledrive.data.local.database.MIGRATION_32_33
import com.drdisagree.teledrive.data.local.database.MIGRATION_33_34
import com.drdisagree.teledrive.data.local.database.TeleDriveDatabase
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Builds a database exactly as an older app version left it, from that version's exported schema. */
fun createLegacyDatabase(file: File, version: Int, vararg inserts: String) {
    val schema = Json.parseToJsonElement(schemaFile(version).readText())
        .jsonObject.getValue("database").jsonObject

    BundledSQLiteDriver().open(file.absolutePath).use { connection ->
        schema.getValue("entities").jsonArray.forEach { entity ->
            val table = entity.jsonObject.getValue("tableName").jsonPrimitive.content
            connection.execSQL(
                entity.jsonObject.getValue("createSql").jsonPrimitive.content
                    .replace("\${TABLE_NAME}", table)
            )

            entity.jsonObject["indices"]?.jsonArray?.forEach { index ->
                connection.execSQL(
                    index.jsonObject.getValue("createSql").jsonPrimitive.content
                        .replace("\${TABLE_NAME}", table)
                )
            }
        }

        schema.getValue("setupQueries").jsonArray.forEach {
            connection.execSQL(it.jsonPrimitive.content)
        }

        inserts.forEach { connection.execSQL(it) }
        connection.execSQL("PRAGMA user_version = $version")
    }
}

fun openMigrated(file: File): TeleDriveDatabase =
    Room.databaseBuilder<TeleDriveDatabase>(name = file.absolutePath)
        .addMigrations(
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20,
            MIGRATION_20_21,
            MIGRATION_21_22,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25,
            MIGRATION_25_26,
            MIGRATION_26_27,
            MIGRATION_27_28,
            MIGRATION_28_29,
            MIGRATION_29_30,
            MIGRATION_30_31,
            MIGRATION_31_32,
            MIGRATION_32_33,
            MIGRATION_33_34
        )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

private fun schemaFile(version: Int): File {
    val relative =
        "schemas/com.drdisagree.teledrive.data.local.database.TeleDriveDatabase/$version.json"
    return listOf(File(relative), File("shared/$relative")).first { it.exists() }
}
