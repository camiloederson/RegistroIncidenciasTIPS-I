package sv.edu.utec.etps1.projects.registroincidencias

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import sv.edu.utec.etps1.projects.registroincidencias.ui.theme.RegistroIncidenciasTheme

data class Incidencia(
    val titulo: String,
    val descripcion: String,
    val fechaHora: String,
    val prioridad: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RegistroIncidenciasTheme {
                AppNavegacion()
            }
        }
    }
}

@Composable
fun AppNavegacion() {
    val listaIncidencias = remember { mutableStateListOf<Incidencia>() }
    var verPantallaRegistro by remember { mutableStateOf(true) }

    if (verPantallaRegistro) {
        PantallaRegistro(
            onGuardarIncidencia = { nuevaIncidencia ->
                listaIncidencias.add(0, nuevaIncidencia)
            },
            onIrALista = { verPantallaRegistro = false }
        )
    } else {
        PantallaListaIncidencias(
            incidencias = listaIncidencias,
            onIrARegistro = { verPantallaRegistro = true }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRegistro(
    onGuardarIncidencia: (Incidencia) -> Unit,
    onIrALista: () -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var prioridadSeleccionada by remember { mutableStateOf("Media") }
    var mensaje by remember { mutableStateOf("") }

    val keyboardController = LocalSoftwareKeyboardController.current
    val opcionesPrioridad = listOf("Baja", "Media", "Alta")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Registro de Incidencias", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        // Teclado contextual 1: Mayúscula inicial + Acción Siguiente
        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            label = { Text("Título") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Teclado contextual 2: Acción Listo (Done)
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { keyboardController?.hide() }
            )
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Interacción Táctil: Selección de Prioridad mediante Chips táctiles
        Text("Prioridad:", style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.Start))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            opcionesPrioridad.forEach { opcion ->
                FilterChip(
                    selected = (prioridadSeleccionada == opcion),
                    onClick = { prioridadSeleccionada = opcion },
                    label = { Text(opcion) }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (titulo.isNotBlank() && descripcion.isNotBlank()) {
                    val fechaActual = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                    onGuardarIncidencia(Incidencia(titulo, descripcion, fechaActual, prioridadSeleccionada))
                    mensaje = "Incidencia ($prioridadSeleccionada) registrada con éxito"
                    titulo = ""
                    descripcion = ""
                    prioridadSeleccionada = "Media"
                    keyboardController?.hide()
                } else {
                    mensaje = "Por favor complete todos los campos"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Agregar incidencia")
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onIrALista) {
            Icon(Icons.Default.List, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Ver lista de incidencias")
        }

        if (mensaje.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = mensaje, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PantallaListaIncidencias(
    incidencias: List<Incidencia>,
    onIrARegistro: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Historial de Incidencias", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (incidencias.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No hay incidencias registradas.")
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(incidencias) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = item.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = item.prioridad,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(text = item.descripcion, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fecha: ${item.fechaHora}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onIrARegistro,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver a registrar")
        }
    }
}