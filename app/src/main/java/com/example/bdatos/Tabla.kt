package com.example.bdatos
import java.io.File
import android.database.sqlite.SQLiteDatabase

object Tabla {

    //Crear tabla
    fun crearTabla(dbName: String, tableName: String): Boolean {
        if (tableName.isBlank()) return false
        return try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false // Debe existir la base
            val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)

            // Verificar que la tabla no exista
            val tablas = BDD.listarTablas(dbName)
            if (tablas.any { it.equals(tableName, ignoreCase = true) }) {
                db.close()
                return false
            }

            val sql = "CREATE TABLE `$tableName` (id INTEGER PRIMARY KEY AUTOINCREMENT)"
            db.execSQL(sql)
            db.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    //Listar tablas
    fun listarTablas(dbName: String): List<String> {
        return try {
            BDD.listarTablas(dbName)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    //Eliminar tabla
    fun eliminarTabla(dbName: String, tableName: String): Boolean {
        if (tableName.isBlank()) return false
        return try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false
            val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            val sql = "DROP TABLE IF EXISTS `$tableName`"
            db.execSQL(sql)
            db.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    //Renombrar tabla
    fun renombrarTabla(dbName: String, oldName: String, newName: String): Boolean {
        if (oldName.isBlank() || newName.isBlank() || oldName == newName) return false
        return try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false

            val existingTables = BDD.listarTablas(dbName)
            if (!existingTables.contains(oldName)) return false
            if (existingTables.contains(newName)) return false // No sobreescribir otra tabla

            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE)
            db.execSQL("ALTER TABLE `$oldName` RENAME TO `$newName`")
            db.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }


    //Agregar columna
    fun agregarColumna(dbName: String, tableName: String, columnName: String, columnType: String, length: Int? = null): Boolean {
        if (columnName.isBlank() || tableName.isBlank()) return false
        return try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false

            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE)
            val tablas = BDD.listarTablas(dbName)
            if (!tablas.contains(tableName)) {
                db.close()
                return false
            }

            val existentes = listarColumnas(dbName, tableName)
            if (existentes.any { it.name.equals(columnName, ignoreCase = true) }) {
                db.close()
                return false
            }

            val tipo = when (columnType.uppercase()) {
                "INTEGER" -> "INTEGER"
                "REAL" -> "REAL"
                "TEXT" -> "TEXT"
                else -> "TEXT"
            }

            db.execSQL("ALTER TABLE `$tableName` ADD COLUMN `$columnName` $tipo")
            db.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    //Listar columnas
    fun listarColumnas(dbName: String, tableName: String): List<ColumnInfo> {
        val columnas = mutableListOf<ColumnInfo>()
        try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return columnas

            val tablas = BDD.listarTablas(dbName)
            if (!tablas.contains(tableName)) return columnas

            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            val cursor = db.rawQuery("PRAGMA table_info(`$tableName`)", null)

            if (cursor.moveToFirst()) {
                do {
                    val nameIndex = cursor.getColumnIndex("name")
                    val typeIndex = cursor.getColumnIndex("type")
                    if (nameIndex != -1 && typeIndex != -1) {
                        val name = cursor.getString(nameIndex) ?: ""
                        val type = cursor.getString(typeIndex)?.uppercase()?.let {
                            if (it.startsWith("VARCHAR")) "TEXT" else it
                        } ?: "TEXT"
                        val length: Int? = if (type.uppercase().startsWith("VARCHAR")) {
                            Regex("""\((\d+)\)""").find(type)?.groupValues?.get(1)?.toIntOrNull()
                        } else null
                        columnas.add(ColumnInfo(name, type, length))
                    }
                } while (cursor.moveToNext())
            }

            cursor.close()
            db.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return columnas
    }

    //Clase ColumnInfo
    data class ColumnInfo(
        val name: String,
        val type: String,
        val length: Int? = null
    )

    fun renombrarColumna(dbName: String, tableName: String, oldColumn: String, newColumn: String): Boolean {
        if (oldColumn.isBlank() || newColumn.isBlank() || tableName.isBlank()) return false
        if (oldColumn.equals(newColumn, ignoreCase = true)) return false

        try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false

            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE)

            // 1) Verificar existencia de tabla y columnas
            val tables = BDD.listarTablas(dbName)
            if (!tables.contains(tableName)) {
                db.close()
                return false
            }

            // obtener columnas actuales
            val cursor = db.rawQuery("PRAGMA table_info(`$tableName`)", null)
            val cols = mutableListOf<Pair<String, String>>() // nombre, type
            if (cursor.moveToFirst()) {
                do {
                    val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    val type = cursor.getString(cursor.getColumnIndexOrThrow("type")) ?: "TEXT"
                    cols.add(name to type)
                } while (cursor.moveToNext())
            }
            cursor.close()

            // comprobar que oldColumn exista y newColumn no exista
            if (cols.none { it.first.equals(oldColumn, true) }) {
                db.close()
                return false
            }
            if (cols.any { it.first.equals(newColumn, true) }) {
                db.close()
                return false
            }

            // 2) Intentar ALTER TABLE ... RENAME COLUMN (SQLite >= 3.25)
            try {
                db.execSQL("ALTER TABLE `$tableName` RENAME COLUMN `$oldColumn` TO `$newColumn`")
                db.close()
                return true
            } catch (e: Exception) {
                // puede que la versión de SQLite no lo soporte -> fallback
                e.printStackTrace()
            }

            // 3) Fallback: reconstruir tabla (crear temp, copiar datos, borrar original, renombrar)
            db.beginTransaction()
            try {
                // - Construir definición columnas para CREATE TABLE (manteniendo types)
                val newColsDef = cols.map { (name, type) ->
                    val colName = if (name.equals(oldColumn, true)) newColumn else name
                    // mantener tipo textual tal cual
                    "`$colName` $type"
                }.joinToString(", ")

                val tempTable = "${tableName}_tmp_${System.currentTimeMillis()}"

                // crear tabla temporal
                val createSql = "CREATE TABLE `$tempTable` ($newColsDef)"
                db.execSQL(createSql)

                // columnas para SELECT/INSERT: lista original nombres y la lista nueva para insertar
                val originalNames = cols.map { "`${it.first}`" }.joinToString(", ")
                val insertColumns = cols.map { (name, _) ->
                    if (name.equals(oldColumn, true)) "`$newColumn`" else "`$name`"
                }.joinToString(", ")

                // copiar datos
                // INSERT INTO temp (newcol, col2, ...) SELECT oldcol, col2, ... FROM original;
                val copySql = "INSERT INTO `$tempTable` ($insertColumns) SELECT $originalNames FROM `$tableName`"
                db.execSQL(copySql)

                // borrar tabla original
                db.execSQL("DROP TABLE `$tableName`")

                // renombrar temp a original
                db.execSQL("ALTER TABLE `$tempTable` RENAME TO `$tableName`")

                db.setTransactionSuccessful()
                return true
            } catch (e: Exception) {
                e.printStackTrace()
                return false
            } finally {
                db.endTransaction()
                db.close()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
}
