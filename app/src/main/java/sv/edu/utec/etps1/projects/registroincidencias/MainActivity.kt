package sv.edu.utec.etps1.projects.registroincidencias

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.room.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sv.edu.utec.etps1.projects.registroincidencias.ui.theme.RegistroIncidenciasTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private const val TAG_LIFECYCLE = "CicloVidaMainActivity"

@Entity(tableName = "incidencias")
data class IncidenciaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titulo: String,
    val descripcion: String,
    val fechaHora: String,
    val prioridad: String
)

@Dao
interface IncidenciaDao {
    @Insert
    suspend fun insertar(incidencia: IncidenciaEntity)

    @Query("SELECT * FROM incidencias ORDER BY id DESC")
    suspend fun obtenerTodas(): List<IncidenciaEntity>
}

@Database(entities = [IncidenciaEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun incidenciaDao(): IncidenciaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "incidencias_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class IncidenciasController(
    private val dao: IncidenciaDao,
    private val scope: CoroutineScope
) {
    var titulo by mutableStateOf("")
        private set
    var descripcion by mutableStateOf("")
        private set
    var prioridad by mutableStateOf("Media")
        private set
    var mensaje by mutableStateOf("")
        private set
    var incidencias = mutableStateListOf<IncidenciaEntity>()
        private set

    init {
        cargarIncidencias()
    }

    fun onTituloChange(nuevo: String) {
        titulo = nuevo
    }

    fun onDescripcionChange(nueva: String) {
        descripcion = nueva
    }

    fun onPrioridadChange(nueva: String) {
        prioridad = nueva
    }

    fun cargarIncidencias() {
        scope.launch(Dispatchers.IO) {
            val lista = dao.obtenerTodas()
            withContext(Dispatchers.Main) {
                incidencias.clear()
                incidencias.addAll(lista)
            }
        }
    }

    fun guardarIncidencia(onSuccessHideKeyboard: () -> Unit) {
        if (titulo.isNotBlank() && descripcion.isNotBlank()) {
            val fechaActual = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
            val nueva = IncidenciaEntity(
                titulo = titulo.trim(),
                descripcion = descripcion.trim(),
                fechaHora = fechaActual,
                prioridad = prioridad
            )
            val prioridadGuardada = prioridad

            scope.launch(Dispatchers.IO) {
                dao.insertar(nueva)
                val actualizada = dao.obtenerTodas()
                withContext(Dispatchers.Main) {
                    incidencias.clear()
                    incidencias.addAll(actualizada)
                    mensaje = "Incidencia ($prioridadGuardada) guardada en Room"
                    titulo = ""
                    descripcion = ""
                    prioridad = "Media"
                    onSuccessHideKeyboard()
                }
            }
        } else {
            mensaje = "Por favor complete todos los campos"
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG_LIFECYCLE, "onCreate")
        setContent {
            RegistroIncidenciasTheme {
                AppNavegacion()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG_LIFECYCLE, "onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG_LIFECYCLE, "onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG_LIFECYCLE, "onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG_LIFECYCLE, "onStop")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG_LIFECYCLE, "onDestroy")
    }
}

@Composable
fun AppNavegacion() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }
    val controller = remember { IncidenciasController(db.incidenciaDao(), scope) }

    // SEMANA 15: rememberSaveable conserva el estado al rotar
    var pantallaActual by rememberSaveable { mutableStateOf("registro") }

    when (pantallaActual) {
        "registro" -> PantallaRegistro(
            controller = controller,
            onIrALista = { pantallaActual = "lista" },
            onIrASensor = { pantallaActual = "sensor" }
        )
        "lista" -> PantallaListaIncidencias(
            incidencias = controller.incidencias,
            onIrARegistro = { pantallaActual = "registro" }
        )
        "sensor" -> PantallaDiagnosticoSensor(
            onVolver = { pantallaActual = "registro" }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRegistro(
    controller: IncidenciasController,
    onIrALista: () -> Unit,
    onIrASensor: () -> Unit
) {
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

        // SEMANA 10: KeyboardOptions + ImeAction.Next
        OutlinedTextField(
            value = controller.titulo,
            onValueChange = { controller.onTituloChange(it) },
            label = { Text("Título") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )
        Spacer(modifier = Modifier.height(12.dp))

        // SEMANA 10: KeyboardOptions + ImeAction.Done
        OutlinedTextField(
            value = controller.descripcion,
            onValueChange = { controller.onDescripcionChange(it) },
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

        Text(
            text = "Prioridad seleccionada: ${controller.prioridad}",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .align(Alignment.Start)
                .clickable {
                    val idx = opcionesPrioridad.indexOf(controller.prioridad)
                    controller.onPrioridadChange(opcionesPrioridad[(idx + 1) % opcionesPrioridad.size])
                }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            opcionesPrioridad.forEach { opcion ->
                FilterChip(
                    selected = (controller.prioridad == opcion),
                    onClick = { controller.onPrioridadChange(opcion) },
                    label = { Text(opcion) }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                controller.guardarIncidencia { keyboardController?.hide() }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Agregar incidencia")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onIrALista) {
                Icon(Icons.Default.List, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Historial (${controller.incidencias.size})")
            }
            TextButton(onClick = onIrASensor) {
                Icon(Icons.Default.Sensors, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Sensor")
            }
        }

        if (controller.mensaje.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = controller.mensaje,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PantallaListaIncidencias(
    incidencias: List<IncidenciaEntity>,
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
                items(incidencias, key = { it.id }) { item ->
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
                                Text(
                                    text = item.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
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

// --- SEMANAS 11 Y 12: ACELERÓMETRO, UMBRAL, INTERPRETACIÓN Y LIMPIEZA ---
@Composable
fun PantallaDiagnosticoSensor(onVolver: () -> Unit) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val acelerometro = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }

    var xVal by rememberSaveable { mutableStateOf(0f) }
    var yVal by rememberSaveable { mutableStateOf(0f) }
    var zVal by rememberSaveable { mutableStateOf(0f) }
    var interpretacion by rememberSaveable { mutableStateOf("Esperando lectura...") }

    val disponible = acelerometro != null
    val umbralCambio = 1.5f

    DisposableEffect(acelerometro) {
        if (acelerometro == null) {
            interpretacion = "Acelerómetro no disponible en este dispositivo."
            onDispose {}
        } else {
            var ultimoX: Float? = null
            var ultimoY: Float? = null
            var ultimoZ: Float? = null

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val nx = event.values[0]
                    val ny = event.values[1]
                    val nz = event.values[2]

                    val delta = if (ultimoX == null || ultimoY == null || ultimoZ == null) {
                        umbralCambio + 1f
                    } else {
                        abs(nx - ultimoX!!) + abs(ny - ultimoY!!) + abs(nz - ultimoZ!!)
                    }

                    if (delta >= umbralCambio) {
                        ultimoX = nx
                        ultimoY = ny
                        ultimoZ = nz
                        xVal = nx
                        yVal = ny
                        zVal = nz
                        interpretacion = if (delta > 4.0f) {
                            "Movimiento brusco / impacto detectado"
                        } else {
                            "Movimiento moderado o cambio de orientación"
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            sensorManager.registerListener(listener, acelerometro, SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Diagnóstico de Acelerómetro", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (!disponible) {
            Text(
                text = "Recurso no disponible: el dispositivo no cuenta con acelerómetro.",
                fontWeight = FontWeight.Bold
            )
        } else {
            Text("X: ${"%.2f".format(xVal)} m/s²")
            Text("Y: ${"%.2f".format(yVal)} m/s²")
            Text("Z: ${"%.2f".format(zVal)} m/s²")
            Spacer(modifier = Modifier.height(12.dp))
            Text("Interpretación: $interpretacion", fontWeight = FontWeight.Bold)
            Text(
                text = "Umbral aplicado: $umbralCambio m/s² (evita ruido menor)",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver al registro")
        }
    }
}