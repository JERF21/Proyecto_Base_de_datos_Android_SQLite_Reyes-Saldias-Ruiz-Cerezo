package com.example.bdatos

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bdatos.ui.theme.BDatosTheme
import java.io.File
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color


class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Verificar permisos especiales Android 11+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }
        }

        setContent {
            BDatosTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DatabaseManagerUI()
                }
            }
        }
    }
}


////COMPONENTE PRINCIPAL
////COMPONENTE PRINCIPAL
////COMPONENTE PRINCIPAL
////COMPONENTE PRINCIPAL


@Composable
fun DatabaseManagerUI() {

    val context = LocalContext.current
    var newDatabaseName by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val prefs = context.getSharedPreferences("bdd_prefs", Context.MODE_PRIVATE)
    val ultimaBase = prefs.getString("ultima_base", "") ?: ""
    val dbFile = File(BDD.getDefaultFolder(), ultimaBase)
    var selectedDatabase by remember { mutableStateOf(if (dbFile.exists()) ultimaBase else "") }




    // Estado para cambiar de pantalla
    var mostrarContenido by remember { mutableStateOf(false) }

    // Si está activado, mostramos la otra pantalla
    if (mostrarContenido && selectedDatabase.isNotEmpty()) {
        DatabaseContentScreen(
            dbName = selectedDatabase,
            onBack = { mostrarContenido = false }
        )
        return
    }

    // Selector de archivo para importar
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val file = File(context.cacheDir, "imported.db")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // Obtener nombre real del archivo
            val nombreArchivo = uri.lastPathSegment ?: "importada.db"
            val limpio = nombreArchivo.substringAfterLast("/")

            val dbName = if (limpio.endsWith(".db")) limpio else "$limpio.db"

            val success = BDD.importarBaseDeDatos(file, dbName)
            if (success) {
                selectedDatabase = dbName
                // <-- Añadir aquí:
                val prefs = context.getSharedPreferences("bdd_prefs", Context.MODE_PRIVATE)
                prefs.edit().putString("ultima_base", dbName).apply()
                message = "✅ Base importada: $dbName"
            } else {
                message = "❌ Error al importar la base"
            }
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "📂 Aplicación de Base de Datos Compartida",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        )

        // -------------------- SECCIÓN GESTIÓN -------------------------
        SectionCard("🛠️ Gestión de Base de Datos") {
            val actions = listOf("Exportar a PDF vertical", "Exportar a PDF horizontal", "Importar base de datos")
            MultiOptionDropdown("⚙️ Acciones", actions) { option ->
                when (option) {
                    "Exportar a PDF vertical" -> {
                        if (selectedDatabase.isNotEmpty()) {
                            // Guardar en Downloads/BDD usando getDefaultFolder()
                            val destino = File(BDD.getDefaultFolder(), "${selectedDatabase}-export-v.pdf")
                            val success = BDD.exportarBaseDeDatosAPdf(context, selectedDatabase, destino)
                            message = if (success) "✅ PDF generado: ${destino.path}" else "❌ Error al generar PDF"
                        } else {
                            message = "⚠️ Selecciona una base primero"
                        }
                    }
                    "Exportar a PDF horizontal" -> {
                        if (selectedDatabase.isNotEmpty()) {
                            // Guardar en Downloads/BDD usando getDefaultFolder()
                            val destino = File(BDD.getDefaultFolder(), "${selectedDatabase}-export-h.pdf")
                            val success = BDD.exportarBaseDeDatosAPdfHorizontal(context, selectedDatabase, destino)
                            message = if (success) "✅ PDF generado: ${destino.path}" else "❌ Error al generar PDF"
                        } else {
                            message = "⚠️ Selecciona una base primero"
                        }
                    }

                    "Importar base de datos" -> {
                        importLauncher.launch("*/*")
                    }
                }
            }
            if (selectedDatabase.isNotEmpty()) {
                Text(
                    text = "📌 Base seleccionada: $selectedDatabase",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        // -------------------- SECCIÓN OPCIONES -------------------------
        SectionCard("📁 Opciones de Base de Datos") {
            val options = listOf("Crear base de datos", "Borrar base de datos", "Ver bases de datos")

            OutlinedTextField(
                value = newDatabaseName,
                onValueChange = { newDatabaseName = it },
                label = { Text("Nombre de la base de datos") },
                placeholder = { Text("Ej: MiBase.db") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )

            MultiOptionDropdown("📋 Opciones", options) { option ->
                when (option) {

                    "Crear base de datos" -> {
                        if (newDatabaseName.isBlank()) {
                            message = "⚠️ Ingresa un nombre para la base"
                        } else {
                            val dbName = if (newDatabaseName.endsWith(".db")) newDatabaseName else "${newDatabaseName}.db"
                            val success = BDD.crearBaseDeDatos(context, dbName)
                            if (success) {
                                selectedDatabase = dbName
                                val prefs = context.getSharedPreferences("bdd_prefs", Context.MODE_PRIVATE)
                                prefs.edit().putString("ultima_base", dbName).apply()
                                message = "✅ Base de datos '$dbName' creada correctamente"
                            } else {
                                message = "⚠️ Ya existe una base con ese nombre"
                            }
                        }
                    }

                    "Borrar base de datos" -> {
                        if (selectedDatabase.isEmpty()) {
                            message = "⚠️ No puedes borrar una base si no hay ninguna seleccionada"
                            return@MultiOptionDropdown
                        }

                        val success = BDD.eliminarBaseDeDatos(selectedDatabase)
                        message = if (success)
                            "🗑️ Base '${selectedDatabase}' eliminada"
                        else
                            "❌ Error al eliminar la base"

                        if (success) {
                            // Limpiar la selección en la UI
                            selectedDatabase = ""
                            // <-- Añadir: limpiar la base seleccionada en SharedPreferences
                            val prefs = context.getSharedPreferences("bdd_prefs", Context.MODE_PRIVATE)
                            prefs.edit().remove("ultima_base").apply()
                        }
                    }


                    "Ver bases de datos" -> {
                        if (selectedDatabase.isEmpty()) {
                            message = "⚠️ Selecciona primero una base de datos"
                        } else {
                            // ACTIVAR LA NUEVA PANTALLA
                            mostrarContenido = true
                        }
                    }
                }
            }
        }

        if (message.isNotEmpty()) {
            Text(message, modifier = Modifier.padding(top = 16.dp))
        }

        var selectedTable by remember { mutableStateOf("") }

        TableManagerUI(
            selectedDatabase = selectedDatabase,
            onTableSelected = { selectedTable = it },
            onMessage = { message = it } // Puedes mostrarlo en tu UI como antes
        )

    }
}


@Composable
fun DatabaseContentScreen(dbName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var tablas by remember { mutableStateOf<List<String>>(emptyList()) }
    var message by remember { mutableStateOf("") }

    // Cargar las tablas de la base de datos
    LaunchedEffect(dbName) {
        try {
            tablas = BDD.listarTablas(context, dbName)
        } catch (e: Exception) {
            message = "❌ Error al cargar la base de datos"
        }
    }

    ///CONTENIDO DE BASES
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📊 Contenido de: $dbName", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Button(onClick = { onBack() }) { Text("⬅️") }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.error)
        } else {
            // Mostrar cada tabla
            tablas.forEach { tabla ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    elevation = CardDefaults.cardElevation()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("📋 Tabla: $tabla", fontWeight = FontWeight.SemiBold)

                        // **Obtener columnas de la tabla**
                        val columnas = Tabla.listarColumnas(dbName, tabla)
                        if (columnas.isNotEmpty()) {
                            Text(
                                columnas.joinToString(" | ") { it.name },
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        // Mostrar registros
                        val filas = BDD.listarFilas(context, dbName, tabla)
                        filas.forEach { fila ->
                            Text(fila.joinToString(" | "))
                        }
                    }
                }
            }
        }
    }

}

////COMPONENTE PRINCIPAL
////COMPONENTE PRINCIPAL
////COMPONENTE PRINCIPAL





///COMPONENTE DE TABLA
///COMPONENTE DE TABLA
///COMPONENTE DE TABLA

@Composable
fun TableManagerUI(selectedDatabase: String, onTableSelected: (String) -> Unit, onMessage: (String) -> Unit) {
    var newTableName by remember { mutableStateOf("") }
    var showSelectTableDialog by remember { mutableStateOf(false) }
    var tablasDisponibles by remember { mutableStateOf(listOf<String>()) }
    var showEditTableComposable by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var selectedTable by remember {
        mutableStateOf(BDD.PrefsTabla.cargarTabla(context))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SectionCard("📊 Gestión de Tablas") {

            OutlinedTextField(
                value = newTableName,
                onValueChange = { newTableName = it },
                label = { Text("Nombre de la tabla") },
                placeholder = { Text("Ej: Usuarios") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )

            val options = listOf("Crear tabla", "Seleccionar tabla", "Eliminar tabla", "Editar tabla", "Gestionar registros", "Ver registros")

            MultiOptionDropdown("📋 Opciones", options) { option ->
                when (option) {

                    // -------------------- CREAR TABLA ----------------------
                    "Crear tabla" -> {
                        if (selectedDatabase.isEmpty()) {
                            onMessage("⚠️ Selecciona primero una base de datos")
                            return@MultiOptionDropdown
                        }
                        if (newTableName.isBlank()) {
                            onMessage("⚠️ Ingresa un nombre para la tabla")
                            return@MultiOptionDropdown
                        }

                        val tablas = Tabla.listarTablas(selectedDatabase) // solo dbName
                        if (tablas.contains(newTableName)) {
                            onMessage("❌ Ya existe una tabla llamada '$newTableName'")
                            return@MultiOptionDropdown
                        }

                        val success = Tabla.crearTabla(selectedDatabase, newTableName)
                        if (success) {
                            selectedTable = newTableName
                            BDD.PrefsTabla.guardarTabla(context, newTableName)   // <-- agregar aquí
                            onTableSelected(newTableName)
                            onMessage("✅ Tabla '$newTableName' creada correctamente")
                        }
 else {
                            onMessage("❌ Error al crear la tabla")
                        }
                    }

                    // -------------------- SELECCIONAR TABLA ----------------------
                    "Seleccionar tabla" -> {
                        if (selectedDatabase.isEmpty()) {
                            onMessage("⚠️ Selecciona primero una base de datos")
                            return@MultiOptionDropdown
                        }

                        tablasDisponibles = Tabla.listarTablas(selectedDatabase) // solo dbName
                        if (tablasDisponibles.isEmpty()) {
                            onMessage("⚠️ No hay tablas en esta base de datos")
                        } else {
                            showSelectTableDialog = true
                        }
                    }

                    // -------------------- ELIMINAR TABLA ----------------------
                    "Eliminar tabla" -> {
                        if (selectedTable.isEmpty()) {
                            onMessage("⚠️ Selecciona una tabla primero")
                            return@MultiOptionDropdown
                        }

                        val success = Tabla.eliminarTabla(selectedDatabase, selectedTable) // solo dbName y tableName
                        if (success) {
                            onMessage("🗑️ Tabla '$selectedTable' eliminada")
                            selectedTable = ""
                            onTableSelected("")
                        } else {
                            onMessage("❌ Error al eliminar tabla")
                        }
                    }
                    "Editar tabla" -> {

                        if (selectedDatabase.isEmpty() || selectedTable.isEmpty()) {
                            onMessage("⚠️ Selecciona primero la base y tabla")
                            return@MultiOptionDropdown
                        }
                        val intent = Intent(context, EditTableActivity::class.java)
                        intent.putExtra("dbName", selectedDatabase)
                        intent.putExtra("tableName", selectedTable)
                        context.startActivity(intent)
                    }
                    "Gestionar registros" -> {
                        if (selectedDatabase.isEmpty() || selectedTable.isEmpty()) {
                            onMessage("⚠️ Selecciona primero la base y tabla")
                            return@MultiOptionDropdown
                        }
                        val intent = Intent(context, EditRecordsActivity::class.java)
                        intent.putExtra("dbName", selectedDatabase)
                        intent.putExtra("tableName", selectedTable)
                        context.startActivity(intent)
                    }

                    // -------------------- VER REGISTROS ----------------------
                    "Ver registros" -> {
                        if (selectedDatabase.isEmpty() || selectedTable.isEmpty()) {
                            onMessage("⚠️ Selecciona primero la base y tabla")
                            return@MultiOptionDropdown
                        }
                        val intent = Intent(context, ViewTableActivity::class.java) // Puedes crear ViewRecordsActivity si quieres solo ver
                        intent.putExtra("dbName", selectedDatabase)
                        intent.putExtra("tableName", selectedTable)
                        context.startActivity(intent)
                    }

                }
            }

            if (selectedTable.isNotEmpty()) {
                Text(
                    text = "📌 Tabla seleccionada: $selectedTable",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

    }

    // -------------------- DIALOG PARA SELECCIONAR TABLA ----------------------
    if (showSelectTableDialog) {
        AlertDialog(
            onDismissRequest = { showSelectTableDialog = false },
            title = { Text("Seleccionar tabla") },
            text = {
                Column {
                    tablasDisponibles.forEach { tabla ->
                        TextButton(
                            onClick = {
                                selectedTable = tabla
                                BDD.PrefsTabla.guardarTabla(context, tabla)
                                onTableSelected(tabla)
                                showSelectTableDialog = false
                                onMessage("📌 Tabla seleccionada: $tabla")
                            }
                        ) {
                            Text(tabla)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSelectTableDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
    if (showEditTableComposable) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "🔹 Composable de prueba para Editar Tabla",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }
    }
}

///COMPONENTE DE TABLA
///COMPONENTE DE TABLA
///COMPONENTE DE TABLA






@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            )
            content()
        }
    }
}


@Composable
fun MultiOptionDropdown(
    title: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Button(onClick = { expanded = true }) { Text(title) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onOptionSelected(option)
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewDatabaseManager() {
    BDatosTheme {
        DatabaseManagerUI()
    }
}
