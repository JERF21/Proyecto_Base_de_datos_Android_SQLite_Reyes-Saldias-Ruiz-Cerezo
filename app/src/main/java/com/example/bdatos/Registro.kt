package com.example.bdatos

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.io.File

object Registro {

    // ----------------------------------------------------------
    // Abrir base de datos
    // ----------------------------------------------------------
    private fun openDB(dbName: String): SQLiteDatabase? {
        val dbFile = File(BDD.getDefaultFolder(), dbName)
        if (!dbFile.exists()) return null
        return SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE)
    }

    // ----------------------------------------------------------
    // Convertir cualquier valor al tipo correcto
    // ----------------------------------------------------------
    private fun putTyped(cv: ContentValues, col: String, type: String, value: Any?) {
        val t = type.uppercase()

        when {
            value == null -> cv.putNull(col)

            t.startsWith("INT") || t == "INTEGER" -> {
                cv.put(col, value.toString().toLongOrNull())
            }

            t == "REAL" || t == "DOUBLE" || t == "FLOAT" -> {
                cv.put(col, value.toString().toDoubleOrNull())
            }

            t.startsWith("VARCHAR") || t == "TEXT" -> {
                cv.put(col, value.toString())
            }

            else -> cv.put(col, value.toString())
        }
    }

    // ----------------------------------------------------------
    // Listar registros
    // ----------------------------------------------------------
    fun listarRegistros(dbName: String, tableName: String): List<Map<String, String>> {
        val resultado = mutableListOf<Map<String, String>>()

        try {
            val db = openDB(dbName) ?: return resultado
            val cursor = db.rawQuery("SELECT * FROM `$tableName`", null)

            if (cursor.moveToFirst()) {
                do {
                    val fila = mutableMapOf<String, String>()
                    for (col in cursor.columnNames) {
                        val idx = cursor.getColumnIndex(col)
                        fila[col] = cursor.getString(idx) ?: ""
                    }
                    resultado.add(fila)
                } while (cursor.moveToNext())
            }

            cursor.close()
            db.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return resultado
    }

    // ----------------------------------------------------------
    // Insertar registro dinámico
    // ----------------------------------------------------------
    fun insertar(dbName: String, tableName: String, datos: Map<String, Any?>): Boolean {
        try {
            val db = openDB(dbName) ?: return false

            // Obtener columnas reales
            val columnas = Tabla.listarColumnas(dbName, tableName)

            val cv = ContentValues()

            for (col in columnas) {

                // No asignar id autoincremental manualmente
                if (col.name.equals("id", ignoreCase = true)) continue

                if (datos.containsKey(col.name)) {
                    val valor = datos[col.name]
                    putTyped(cv, col.name, col.type, valor)
                }
            }

            val resultado = db.insert(tableName, null, cv)
            db.close()

            return resultado != -1L

        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    // ----------------------------------------------------------
    // Actualizar registro por ID
    // ----------------------------------------------------------
    fun actualizar(dbName: String, tableName: String, id: Int, datos: Map<String, Any?>): Boolean {
        try {
            val db = openDB(dbName) ?: return false

            val columnas = Tabla.listarColumnas(dbName, tableName)
            val cv = ContentValues()

            for (col in columnas) {
                if (col.name.equals("id")) continue

                if (datos.containsKey(col.name)) {
                    val valor = datos[col.name]
                    putTyped(cv, col.name, col.type, valor)
                }
            }

            val result = db.update(tableName, cv, "id = ?", arrayOf(id.toString()))
            db.close()

            return result > 0
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    // ----------------------------------------------------------
    // Eliminar registro
    // ----------------------------------------------------------
    fun eliminar(dbName: String, tableName: String, id: Int): Boolean {
        return try {
            val db = openDB(dbName) ?: return false
            val res = db.delete(tableName, "id = ?", arrayOf(id.toString()))
            db.close()
            res > 0
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ----------------------------------------------------------
    // Obtener registro por ID
    // ----------------------------------------------------------
    fun obtenerPorId(dbName: String, tableName: String, id: Int): Map<String, String>? {
        try {
            val db = openDB(dbName) ?: return null
            val cursor = db.rawQuery("SELECT * FROM `$tableName` WHERE id = ?", arrayOf(id.toString()))

            if (!cursor.moveToFirst()) {
                cursor.close()
                db.close()
                return null
            }

            val fila = mutableMapOf<String, String>()
            cursor.columnNames.forEach { col ->
                val idx = cursor.getColumnIndex(col)
                fila[col] = cursor.getString(idx) ?: ""
            }

            cursor.close()
            db.close()
            return fila

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
