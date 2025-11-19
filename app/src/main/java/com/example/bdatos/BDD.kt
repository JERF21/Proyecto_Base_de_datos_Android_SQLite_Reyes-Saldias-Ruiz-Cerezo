package com.example.bdatos

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Environment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument

object BDD {

    // Carpeta por defecto: Downloads/BDD
    fun getDefaultFolder(): File {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BDD")
        if (!folder.exists()) folder.mkdirs()
        return folder
    }

    // Crear base de datos
    fun crearBaseDeDatos(context: Context, dbName: String): Boolean {
        return try {
            val carpetaBD = getDefaultFolder()
            if (!carpetaBD.exists()) carpetaBD.mkdirs()

            val archivoBD = File(carpetaBD, dbName)

            if (archivoBD.exists()) {
                // Ya existe, no crear
                return false
            }

            // Crear archivo vacío como base SQLite
            SQLiteDatabase.openOrCreateDatabase(archivoBD, null).close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }


    // Borrar base de datos
    fun eliminarBaseDeDatos(dbName: String): Boolean {
        return try {
            val dbFile = File(getDefaultFolder(), dbName)
            dbFile.delete()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Exportar base de datos a otro archivo
    fun exportarBaseDeDatos(dbName: String, destino: File): Boolean {
        return try {
            val dbFile = File(getDefaultFolder(), dbName)
            FileInputStream(dbFile).use { input ->
                FileOutputStream(destino).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Importar base de datos desde archivo externo
    fun importarBaseDeDatos(origen: File, dbName: String): Boolean {
        return try {
            val dbFile = File(getDefaultFolder(), dbName)
            FileInputStream(origen).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun listarTablas(dbName: String): List<String> {
        return try {
            val dbFile = File(getDefaultFolder(), dbName)
            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            val tablas = mutableListOf<String>()
            val cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null)
            if (cursor.moveToFirst()) {
                do {
                    tablas.add(cursor.getString(0))
                } while (cursor.moveToNext())
            }
            cursor.close()
            db.close()
            tablas
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun listarTablas(context: Context, dbName: String): List<String> {
        val dbFile = File(getDefaultFolder(), dbName)
        val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        val tablas = mutableListOf<String>()
        val cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null)
        if (cursor.moveToFirst()) {
            do {
                tablas.add(cursor.getString(0))
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return tablas
    }

    fun listarFilas(context: Context, dbName: String, tabla: String): List<List<String>> {
        val dbFile = File(getDefaultFolder(), dbName)
        val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        val filas = mutableListOf<List<String>>()
        val cursor = db.rawQuery("SELECT * FROM $tabla", null)
        val columnCount = cursor.columnCount
        if (cursor.moveToFirst()) {
            do {
                val fila = mutableListOf<String>()
                for (i in 0 until columnCount) {
                    fila.add(cursor.getString(i) ?: "")
                }
                filas.add(fila)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return filas
    }

    fun guardarBaseSeleccionada(context: Context, dbName: String) {
        val prefs = context.getSharedPreferences("bdd_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("ultima_base", dbName).apply()
    }
    fun borrarBaseSeleccionada(context: Context) {
        val prefs = context.getSharedPreferences("bdd_prefs", Context.MODE_PRIVATE)
        prefs.edit().remove("ultima_base").apply()
    }


    fun exportarBaseDeDatosAPdf(context: Context, dbName: String, destino: File): Boolean {
        return try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false

            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            val tablas = mutableListOf<String>()
            val cursorTablas = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null)
            if (cursorTablas.moveToFirst()) do { tablas.add(cursorTablas.getString(0)) } while (cursorTablas.moveToNext())
            cursorTablas.close()

            val document = PdfDocument()
            val paintText = Paint().apply { textSize = 12f }
            val paintHeader = Paint().apply { textSize = 14f; isFakeBoldText = true }
            val paintLine = Paint().apply { strokeWidth = 1f; style = Paint.Style.STROKE }

            var pageIndex = 0
            val pageWidth = 595f
            val pageHeight = 842f
            val rowHeight = 25f
            val startX = 40f
            val startY = 50f
            val colWidth = 120f

            tablas.forEach { tabla ->
                val cursor = db.rawQuery("SELECT * FROM $tabla", null)
                val columnas = cursor.columnNames
                val rows = mutableListOf<List<String>>()
                if (cursor.moveToFirst()) {
                    do { rows.add(columnas.map { col -> cursor.getString(cursor.getColumnIndex(col)) ?: "" }) } while (cursor.moveToNext())
                }
                cursor.close()

                // Dividir columnas si no caben en la página
                val maxColsPerPage = ((pageWidth - startX * 2) / colWidth).toInt()
                var colStart = 0

                while (colStart < columnas.size) {
                    val colEnd = minOf(colStart + maxColsPerPage, columnas.size)
                    var y = startY

                    // Página nueva
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageIndex + 1).create()
                    val page = document.startPage(pageInfo)
                    val canvas = page.canvas

                    // Título
                    canvas.drawText("Tabla: $tabla", startX, y, paintHeader)
                    y += rowHeight

                    // Dibujar cabeceras visibles
                    for (i in colStart until colEnd) {
                        val x = startX + (i - colStart) * colWidth
                        canvas.drawRect(x, y, x + colWidth, y + rowHeight, paintLine)
                        canvas.drawText(columnas[i], x + 5, y + rowHeight - 8, paintHeader)
                    }
                    y += rowHeight

                    // Dibujar filas visibles
                    for (fila in rows) {
                        for (i in colStart until colEnd) {
                            val x = startX + (i - colStart) * colWidth
                            canvas.drawRect(x, y, x + colWidth, y + rowHeight, paintLine)
                            canvas.drawText(fila[i], x + 5, y + rowHeight - 8, paintText)
                        }
                        y += rowHeight
                        if (y + rowHeight > pageHeight - 50) { // nueva página vertical
                            document.finishPage(page)
                            pageIndex++
                            val newPageInfo = PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageIndex + 1).create()
                            val newPage = document.startPage(newPageInfo)
                            canvas.drawText("Tabla: $tabla (continuación)", startX, startY, paintHeader)
                            y = startY + rowHeight * 2
                        }
                    }

                    document.finishPage(page)
                    pageIndex++
                    colStart = colEnd
                }
            }

            db.close()
            FileOutputStream(destino).use { document.writeTo(it) }
            document.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    fun exportarBaseDeDatosAPdfHorizontal(context: Context, dbName: String, destino: File): Boolean {
        return try {
            val dbFile = File(BDD.getDefaultFolder(), dbName)
            if (!dbFile.exists()) return false

            val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
            val tablas = mutableListOf<String>()
            val cursorTablas = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null)
            if (cursorTablas.moveToFirst()) do { tablas.add(cursorTablas.getString(0)) } while (cursorTablas.moveToNext())
            cursorTablas.close()

            val document = PdfDocument()
            val paintText = Paint().apply { textSize = 12f }
            val paintHeader = Paint().apply { textSize = 14f; isFakeBoldText = true }
            val paintLine = Paint().apply { strokeWidth = 1f; style = Paint.Style.STROKE }

            var pageIndex = 0
            // Horizontal (landscape): ancho = 842, alto = 595
            val pageWidth = 842f
            val pageHeight = 595f
            val rowHeight = 25f
            val startX = 40f
            val startY = 50f
            val colWidth = 120f

            tablas.forEach { tabla ->
                val cursor = db.rawQuery("SELECT * FROM $tabla", null)
                val columnas = cursor.columnNames
                val rows = mutableListOf<List<String>>()
                if (cursor.moveToFirst()) do { rows.add(columnas.map { col -> cursor.getString(cursor.getColumnIndex(col)) ?: "" }) } while (cursor.moveToNext())
                cursor.close()

                // Dividir columnas si no caben en la página
                val maxColsPerPage = ((pageWidth - startX * 2) / colWidth).toInt()
                var colStart = 0

                while (colStart < columnas.size) {
                    val colEnd = minOf(colStart + maxColsPerPage, columnas.size)
                    var y = startY

                    // Página nueva
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageIndex + 1).create()
                    val page = document.startPage(pageInfo)
                    val canvas = page.canvas

                    // Título
                    canvas.drawText("Tabla: $tabla", startX, y, paintHeader)
                    y += rowHeight

                    // Cabeceras visibles
                    for (i in colStart until colEnd) {
                        val x = startX + (i - colStart) * colWidth
                        canvas.drawRect(x, y, x + colWidth, y + rowHeight, paintLine)
                        canvas.drawText(columnas[i], x + 5, y + rowHeight - 8, paintHeader)
                    }
                    y += rowHeight

                    // Filas visibles
                    for (fila in rows) {
                        for (i in colStart until colEnd) {
                            val x = startX + (i - colStart) * colWidth
                            canvas.drawRect(x, y, x + colWidth, y + rowHeight, paintLine)
                            canvas.drawText(fila[i], x + 5, y + rowHeight - 8, paintText)
                        }
                        y += rowHeight
                        if (y + rowHeight > pageHeight - 50) { // nueva página vertical
                            document.finishPage(page)
                            pageIndex++
                            val newPageInfo = PdfDocument.PageInfo.Builder(pageWidth.toInt(), pageHeight.toInt(), pageIndex + 1).create()
                            val newPage = document.startPage(newPageInfo)
                            y = startY
                            // repetir título y cabeceras
                            canvas.drawText("Tabla: $tabla (continuación)", startX, y, paintHeader)
                            y += rowHeight
                            for (i in colStart until colEnd) {
                                val x = startX + (i - colStart) * colWidth
                                canvas.drawRect(x, y, x + colWidth, y + rowHeight, paintLine)
                                canvas.drawText(columnas[i], x + 5, y + rowHeight - 8, paintHeader)
                            }
                            y += rowHeight
                        }
                    }

                    document.finishPage(page)
                    pageIndex++
                    colStart = colEnd
                }
            }

            db.close()
            FileOutputStream(destino).use { document.writeTo(it) }
            document.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    object PrefsTabla {

        private const val PREFS_NAME = "prefs_tabla"
        private const val KEY_TABLA = "tablaSeleccionada"

        fun guardarTabla(context: Context, tabla: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_TABLA, tabla).apply()
        }

        fun cargarTabla(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_TABLA, "") ?: ""
        }
    }


}
