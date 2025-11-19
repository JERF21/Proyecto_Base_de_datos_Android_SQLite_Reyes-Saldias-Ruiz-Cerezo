package com.example.bdatos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bdatos.ui.theme.BDatosTheme

class EditTableActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dbName = intent.getStringExtra("dbName") ?: ""
        val tableName = intent.getStringExtra("tableName") ?: ""
        setContent {
            BDatosTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    EditTableComposable(dbName = dbName, originalTableName = tableName)
                }
            }
        }
    }
}

@Composable
fun EditTableComposable(dbName: String, originalTableName: String) {
    var tableName by remember { mutableStateOf(originalTableName) }
    var actualTableName by remember { mutableStateOf(originalTableName) }
    var message by remember { mutableStateOf("") }

    data class ColumnTemp(
        var originalName: String = "",
        var name: MutableState<String> = mutableStateOf(""),
        var type: MutableState<String> = mutableStateOf("TEXT"),
        var length: MutableState<String> = mutableStateOf(""),
        var expanded: MutableState<Boolean> = mutableStateOf(false),
        var isExisting: Boolean = false
    )

    val columnsTemp = remember { mutableStateListOf<ColumnTemp>() }
    val tiposColumnas = listOf("INTEGER", "REAL", "TEXT")

    // Cargar columnas existentes
    LaunchedEffect(originalTableName) {
        columnsTemp.clear()
        val existentes = Tabla.listarColumnas(dbName, originalTableName)
        existentes.forEach {
            columnsTemp.add(
                ColumnTemp(
                    originalName = it.name,
                    name = mutableStateOf(it.name),
                    type = mutableStateOf(
                        when {
                            it.type.startsWith("INT", true) -> "INTEGER"
                            it.type.startsWith("REAL", true) -> "REAL"
                            it.type.startsWith("TEXT", true) -> "TEXT"
                            else -> "TEXT"
                        }

                    ),
                    length = mutableStateOf(it.length?.toString() ?: ""),
                    isExisting = true
                )
            )
        }
        actualTableName = originalTableName
    }

    // Diálogo para renombrar columna manualmente
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameOldName by remember { mutableStateOf("") }
    var renameNewName by remember { mutableStateOf("") }
    var renameIndex by remember { mutableStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("✏️ Editar Tabla", fontSize = 24.sp, modifier = Modifier.padding(bottom = 16.dp))

        OutlinedTextField(
            value = tableName,
            onValueChange = { tableName = it },
            label = { Text("Nombre de la tabla") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Columnas:", fontSize = 18.sp)

        columnsTemp.forEachIndexed { index, col ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = col.name.value,
                            onValueChange = { col.name.value = it },
                            label = { Text("Nombre") },
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        if (col.isExisting) {
                            IconButton(onClick = {
                                renameIndex = index
                                renameOldName = col.originalName
                                renameNewName = col.originalName
                                showRenameDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Renombrar columna")
                            }
                        } else {
                            IconButton(onClick = { columnsTemp.removeAt(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar columna nueva")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {

                        Box(modifier = Modifier.weight(2f)) {
                            OutlinedTextField(
                                value = col.type.value,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Tipo") },
                                trailingIcon = {
                                    IconButton(onClick = { col.expanded.value = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Tipos")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            DropdownMenu(
                                expanded = col.expanded.value,
                                onDismissRequest = { col.expanded.value = false }
                            ) {
                                tiposColumnas.forEach { tipo ->
                                    DropdownMenuItem(
                                        text = { Text(tipo) },
                                        onClick = {
                                            col.type.value = tipo
                                            col.expanded.value = false
                                        }
                                    )
                                }
                            }
                        }


                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { columnsTemp.add(ColumnTemp(isExisting = false)) }) {
            Text("+ Añadir columna")
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ---------------------- BOTÓN GUARDAR ----------------------
        Button(onClick = {
            // 1) Renombrar tabla
            if (tableName != actualTableName) {
                val renamed = Tabla.renombrarTabla(dbName, actualTableName, tableName)
                if (!renamed) {
                    message = "❌ Error al renombrar la tabla"
                    return@Button
                }
                actualTableName = tableName
            }

            // 2) Renombrar columnas existentes si cambiaron
            columnsTemp.forEach { col ->
                if (col.isExisting && col.name.value != col.originalName) {
                    val ok = Tabla.renombrarColumna(
                        dbName,
                        actualTableName,
                        col.originalName,
                        col.name.value
                    )
                    if (ok) {
                        col.originalName = col.name.value
                    } else {
                        message = "⚠ Error renombrando '${col.originalName}'"
                    }
                }
            }

            // 3) Agregar columnas nuevas
            columnsTemp.forEach { col ->
                if (!col.isExisting && col.name.value.isNotBlank()) {
                    val lengthInt = col.length.value.toIntOrNull()
                    val finalLength = if (col.type.value == "TEXT") lengthInt else null

                    val added = Tabla.agregarColumna(
                        dbName,
                        actualTableName,
                        col.name.value,
                        col.type.value,
                        finalLength
                    )
                    if (added) {
                        col.isExisting = true
                        col.originalName = col.name.value
                    }
                }
            }

            message = "✅ Cambios aplicados correctamente"

        }, modifier = Modifier.fillMaxWidth()) {
            Text("💾 Guardar")
        }

        if (message.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(message)
        }
    }

    // ---------------- Diálogo de renombrar columna ----------------
    if (showRenameDialog && renameIndex in columnsTemp.indices) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Renombrar columna") },
            text = {
                Column {
                    Text("Columna actual: $renameOldName")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = renameNewName,
                        onValueChange = { renameNewName = it },
                        label = { Text("Nuevo nombre") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newName = renameNewName.trim()
                    if (newName.isBlank()) {
                        message = "❌ Nombre no válido"
                    } else {
                        val ok = Tabla.renombrarColumna(
                            dbName,
                            actualTableName,
                            renameOldName,
                            newName
                        )
                        if (ok) {
                            columnsTemp[renameIndex].originalName = newName
                            columnsTemp[renameIndex].name.value = newName
                            message = "✅ Columna renombrada a '$newName'"
                        } else {
                            message = "❌ No se pudo renombrar la columna"
                        }
                    }
                    showRenameDialog = false
                }) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
