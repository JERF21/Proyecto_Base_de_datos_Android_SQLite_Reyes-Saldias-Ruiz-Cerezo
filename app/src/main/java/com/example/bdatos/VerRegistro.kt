package com.example.bdatos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bdatos.ui.theme.BDatosTheme

class ViewTableActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dbName = intent.getStringExtra("dbName") ?: ""
        val tableName = intent.getStringExtra("tableName") ?: ""
        setContent {
            BDatosTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ViewTableComposable(dbName = dbName, tableName = tableName)
                }
            }
        }
    }
}

@Composable
fun ViewTableComposable(dbName: String, tableName: String) {
    var registros by remember { mutableStateOf(listOf<Map<String, String>>()) }
    var message by remember { mutableStateOf("") }

    // Estados de scroll
    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    // Cargar registros
    LaunchedEffect(dbName, tableName) {
        registros = Registro.listarRegistros(dbName, tableName)
        if (registros.isEmpty()) message = "No hay registros en la tabla"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(verticalScrollState)
    ) {
        Text(
            "📋 Contenido de la tabla '$tableName'",
            fontSize = 24.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (registros.isEmpty()) {
            Text(message, fontSize = 16.sp)
            return@Column
        }

        // Obtener todas las columnas
        val columnas = registros.first().keys.toList()

        // Scrollable horizontal para la tabla
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScrollState)
        ) {
            Column {
                // ------------------- CABECERA -------------------
                Row(modifier = Modifier.background(Color.LightGray)) {
                    columnas.forEach { col ->
                        Text(
                            col,
                            modifier = Modifier
                                .width(150.dp)
                                .padding(8.dp),
                            fontSize = 16.sp
                        )
                    }
                }

                // ------------------- FILAS -------------------
                registros.forEach { fila ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        columnas.forEach { col ->
                            Text(
                                fila[col] ?: "",
                                modifier = Modifier
                                    .width(150.dp)
                                    .padding(8.dp),
                                fontSize = 14.sp
                            )
                        }
                    }
                    Divider(color = Color.Gray, thickness = 0.5.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Total de registros: ${registros.size}", fontSize = 16.sp)
    }
}
