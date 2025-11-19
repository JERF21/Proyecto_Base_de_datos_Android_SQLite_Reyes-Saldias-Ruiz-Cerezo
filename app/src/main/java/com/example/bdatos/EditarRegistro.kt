package com.example.bdatos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bdatos.ui.theme.BDatosTheme

class EditRecordsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dbName = intent.getStringExtra("dbName") ?: ""
        val tableName = intent.getStringExtra("tableName") ?: ""

        setContent {
            BDatosTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    EditRecordsComposable(dbName = dbName, tableName = tableName)
                }
            }
        }
    }
}

@Composable
fun EditRecordsComposable(dbName: String, tableName: String) {
    var registros by remember { mutableStateOf(listOf<Map<String, String>>()) }
    var columnas by remember { mutableStateOf(listOf<Tabla.ColumnInfo>()) }
    var registrosEditables by remember { mutableStateOf(mutableListOf<MutableMap<String, String>>()) }
    var nuevoRegistro by remember { mutableStateOf<MutableMap<String, String>?>(null) } // Registro en creación
    var message by remember { mutableStateOf("") }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    // Cargar columnas y registros al iniciar
    LaunchedEffect(dbName, tableName) {
        columnas = Tabla.listarColumnas(dbName, tableName)
        registros = Registro.listarRegistros(dbName, tableName)
        registrosEditables = registros.map { it.toMutableMap() }.toMutableList()
        if (registros.isEmpty()) message = "No hay registros"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(verticalScroll)
    ) {
        Text("📋 Tabla: $tableName", fontSize = 24.sp, modifier = Modifier.padding(bottom = 16.dp))

        // Mostrar registros existentes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScroll)
        ) {
            Column {
                // Cabecera
                Row(modifier = Modifier.background(Color.LightGray)) {
                    columnas.forEach { col ->
                        Text(col.name, modifier = Modifier.width(150.dp).padding(8.dp), fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(100.dp)) // espacio para botones
                }

                // Filas existentes
                registrosEditables.forEachIndexed { index, filaEditable ->
                    val filaId = filaEditable["id"]?.toIntOrNull() ?: 0
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        columnas.forEach { col ->
                            var value by remember { mutableStateOf(filaEditable[col.name] ?: "") }
                            OutlinedTextField(
                                value = value,
                                onValueChange = {
                                    // Validar según tipo
                                    value = when {
                                        col.type.uppercase().startsWith("INT") ->
                                            it.filter { c -> c.isDigit() }

                                        col.type.uppercase().startsWith("DOUBLE") ||
                                                col.type.uppercase().startsWith("REAL") ->
                                            it.filter { c -> c.isDigit() || c == '.' }   // acepta punto y coma

                                        else -> it
                                    }

                                    filaEditable[col.name] = value
                                },
                                singleLine = true,
                                modifier = Modifier.width(150.dp),
                                keyboardOptions = when {
                                    col.type.uppercase().startsWith("INT") ->
                                        KeyboardOptions(keyboardType = KeyboardType.Number)

                                    col.type.uppercase().startsWith("DOUBLE") ||
                                            col.type.uppercase().startsWith("REAL") ->
                                        KeyboardOptions(keyboardType = KeyboardType.Number)

                                    else -> KeyboardOptions.Default
                                }

                            )
                        }

                        // Botones de editar y borrar
                        Row(modifier = Modifier.width(100.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = {
                                val success = Registro.actualizar(dbName, tableName, filaId, filaEditable)
                                message = if (success) "✅ Registro actualizado" else "❌ Error al actualizar"
                                registros = Registro.listarRegistros(dbName, tableName)
                                registrosEditables = registros.map { it.toMutableMap() }.toMutableList()
                            }) { Icon(Icons.Default.Edit, contentDescription = "Editar registro") }

                            IconButton(onClick = {
                                val success = Registro.eliminar(dbName, tableName, filaId)
                                message = if (success) "✅ Registro eliminado" else "❌ Error al eliminar"
                                registros = Registro.listarRegistros(dbName, tableName)
                                registrosEditables = registros.map { it.toMutableMap() }.toMutableList()
                            }) { Icon(Icons.Default.Delete, contentDescription = "Eliminar registro") }
                        }
                    }
                    Divider(color = Color.Gray, thickness = 0.5.dp)
                }

                // ---------------- Registro nuevo (temporal) ----------------
                nuevoRegistro?.let { fila ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        columnas.forEach { col ->
                            var value by remember { mutableStateOf(fila[col.name] ?: "") }
                            OutlinedTextField(
                                value = value,
                                onValueChange = {
                                    value = when {
                                        col.type.uppercase().startsWith("INT") ->
                                            it.filter { c -> c.isDigit() }

                                        col.type.uppercase().startsWith("DOUBLE") ||
                                                col.type.uppercase().startsWith("REAL") ->
                                            it.filter { c -> c.isDigit() || c == '.' }

                                        else -> it
                                    }

                                    fila[col.name] = value
                                },
                                singleLine = true,
                                modifier = Modifier.width(150.dp),
                                keyboardOptions = when {
                                    col.type.uppercase().startsWith("INT") -> KeyboardOptions(keyboardType = KeyboardType.Number)
                                    col.type.uppercase().startsWith("REAL") -> KeyboardOptions(keyboardType = KeyboardType.Number)
                                    else -> KeyboardOptions.Default
                                }
                            )
                        }
                    }
                    Divider(color = Color.Gray, thickness = 0.5.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botón "Añadir registro" -> solo crea registro temporal
        Button(onClick = { nuevoRegistro = columnas.associate { it.name to "" }.toMutableMap() },
            modifier = Modifier.fillMaxWidth()) {
            Text("+ Añadir registro")
        }

        // Botón "Guardar registro" -> inserta a DB y recarga lista
        nuevoRegistro?.let { fila ->
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = {
                val success = Registro.insertar(dbName, tableName, fila)
                if (success) {
                    registros = Registro.listarRegistros(dbName, tableName)
                    registrosEditables = registros.map { it.toMutableMap() }.toMutableList()
                    message = "✅ Registro guardado"
                    nuevoRegistro = null
                } else {
                    message = "❌ Error al guardar el registro"
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("💾 Guardar registro")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        if (message.isNotEmpty()) Text(message, fontSize = 16.sp)
    }
}
