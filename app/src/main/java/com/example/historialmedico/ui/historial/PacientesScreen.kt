package com.example.historialmedico.ui.historial

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.historialmedico.R
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.data.AlarmaDao
import com.example.historialmedico.data.ControlTomaDao
import com.example.historialmedico.data.ExamenDao
import com.example.historialmedico.data.HoraMedicaDao
import com.example.historialmedico.data.MedicamentoDao
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.PacienteDao
import com.example.historialmedico.data.Perfil
import com.example.historialmedico.data.PerfilDao
import com.example.historialmedico.data.PresionArterialDao
import com.example.historialmedico.data.TomasDelDiaDao
import com.example.historialmedico.data.VacunaDao
import com.example.historialmedico.data.ReglasPaciente
import com.example.historialmedico.security.PinManager
import com.example.historialmedico.ui.auth.BorrarDatosScreen
import com.example.historialmedico.ui.auth.CambiarPinScreen
import com.example.historialmedico.ui.components.AvisoPrivacidadScreen
import com.example.historialmedico.ui.components.AvisoRecordatorios
import com.example.historialmedico.ui.perfil.CrearPerfilScreen
import com.example.historialmedico.ui.perfil.RespaldoScreen
import com.example.historialmedico.ui.theme.Tono
import com.example.historialmedico.ui.theme.coloresExtra
import com.example.historialmedico.util.Documentos
import com.example.historialmedico.util.Fechas
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PacientesScreen(
    perfilDao: PerfilDao,
    pacienteDao: PacienteDao,
    medicamentoDao: MedicamentoDao,
    horaMedicaDao: HoraMedicaDao,
    examenDao: ExamenDao,
    alarmaDao: AlarmaDao,
    controlTomaDao: ControlTomaDao,
    presionArterialDao: PresionArterialDao,
    vacunaDao: VacunaDao,
    tomasDelDiaDao: TomasDelDiaDao,
    pinManager: PinManager,
    onBorrarTodo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var cargando by remember { mutableStateOf(true) }
    var perfil by remember { mutableStateOf<Perfil?>(null) }
    var pacienteId by rememberSaveable { mutableStateOf<Long?>(null) }
    //true mientras se llena el formulario de un paciente nuevo
    var agregando by rememberSaveable { mutableStateOf(false) }
    //aqui y no en la lista: si el respaldo trae otro perfil la lista se recarga y la pantalla no debe cerrarse a la mitad
    var respaldando by rememberSaveable { mutableStateOf(false) }
    //sigue vivo al salir del paciente, asi guardar o eliminar no se corta a la mitad
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext

    LaunchedEffect(perfilDao) {
        perfilDao.getPerfil().collect {
            perfil = it
            cargando = false
        }
    }

    val perfilActual = perfil
    if (respaldando && perfilActual != null) {
        RespaldoScreen(modifier = modifier.safeDrawingPadding(), onVolver = { respaldando = false })
        return
    }
    when {
        cargando -> Box(modifier = modifier.fillMaxSize())
        perfilActual == null -> CrearPerfilScreen(
            perfilDao = perfilDao,
            modifier = modifier.safeDrawingPadding()
        )

        else -> {
            //null hasta que Room responde, asi no aparece la lista vacia por un momento
            val pacientes = remember(perfilActual.id) {
                pacienteDao.getByPerfil(perfilActual.id)
            }
                .collectAsState(initial = null).value
            val paciente = pacientes?.firstOrNull { it.id == pacienteId }
            when {
                pacientes == null -> Box(modifier = modifier.fillMaxSize())
                paciente != null -> PacienteDetalleScreen(
                    paciente = paciente,
                    pacientes = pacientes,
                    medicamentoDao = medicamentoDao,
                    horaMedicaDao = horaMedicaDao,
                    controlTomaDao = controlTomaDao,
                    examenDao = examenDao,
                    alarmaDao = alarmaDao,
                    presionArterialDao = presionArterialDao,
                    vacunaDao = vacunaDao,
                    tomasDelDiaDao = tomasDelDiaDao,
                    onGuardarPaciente = { editado ->
                        scope.launch { withContext(NonCancellable) { pacienteDao.update(editado) } }
                    },
                    onEliminarPaciente = {
                        //primero se sale del paciente, asi no se ve mientras se borra
                        pacienteId = null
                        scope.launch {
                            eliminarPaciente(
                                appContext,
                                paciente,
                                pacienteDao,
                                alarmaDao
                            )
                        }
                    },
                    //cambia solo esa columna, el resto del paciente no se toca
                    onMostrarEmergencia = { mostrar ->
                        scope.launch {
                            withContext(NonCancellable) {
                                pacienteDao.setMostrarEmergencia(paciente.id, mostrar)
                            }
                        }
                    },
                    modifier = modifier,
                    onBack = { pacienteId = null }
                )

                //ya no existe, por ejemplo si se elimino desde su ficha
                pacienteId != null -> LaunchedEffect(pacienteId) {
                    pacienteId = null
                }

                agregando -> AgregarPacienteScreen(
                    perfilId = perfilActual.id,
                    pacientes = pacientes,
                    modifier = modifier.safeDrawingPadding(),
                    onGuardar = { nuevo ->
                        scope.launch { withContext(NonCancellable) { pacienteDao.insert(nuevo) } }
                        agregando = false
                    },
                    onVolver = { agregando = false }
                )

                else -> ListaPacientesScreen(
                    nombre = perfilActual.nombre,
                    pacientes = pacientes,
                    alarmaDao = alarmaDao,
                    pinManager = pinManager,
                    onBorrarTodo = onBorrarTodo,
                    onRespaldo = { respaldando = true },
                    modifier = modifier.safeDrawingPadding(),
                    onPacienteClick = { pacienteId = it.id },
                    onAgregar = { agregando = true }
                )
            }
        }
    }
}

@Composable
private fun ListaPacientesScreen(
    nombre: String,
    pacientes: List<Paciente>,
    alarmaDao: AlarmaDao,
    pinManager: PinManager,
    onBorrarTodo: () -> Unit,
    onRespaldo: () -> Unit,
    modifier: Modifier = Modifier,
    onPacienteClick: (Paciente) -> Unit,
    onAgregar: () -> Unit
) {
    val hayRecordatorios by remember { alarmaDao.hayActivas() }.collectAsState(initial = false)
    //se renueva al volver a la app, asi la edad cambia el dia del cumpleaños
    val hoy = Fechas.millisAIso(rememberAhora())
    var leyendoAviso by rememberSaveable { mutableStateOf(false) }
    var cambiandoPin by rememberSaveable { mutableStateOf(false) }
    var borrandoDatos by rememberSaveable { mutableStateOf(false) }

    if (leyendoAviso) {
        AvisoPrivacidadScreen(onVolver = { leyendoAviso = false }, modifier = modifier)
        return
    }
    if (cambiandoPin) {
        CambiarPinScreen(pinManager = pinManager, modifier = modifier, onVolver = { cambiandoPin = false })
        return
    }
    if (borrandoDatos) {
        BorrarDatosScreen(
            pinManager = pinManager,
            modifier = modifier,
            onBorrar = onBorrarTodo,
            onVolver = { borrandoDatos = false }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)) {
            Text(
                saludo(nombre),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Pacientes", style = MaterialTheme.typography.headlineMedium)
        }
        if (hayRecordatorios) {
            AvisoRecordatorios(modifier = Modifier.padding(bottom = 12.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pacientes.isEmpty()) {
                Text(
                    "Todavía no hay pacientes. Agregue el primero con el botón de abajo.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            //el DAO los entrega ordenados por nombre
            pacientes.forEach { paciente ->
                TarjetaPaciente(paciente, hoy, onClick = { onPacienteClick(paciente) })
            }
            //al final de la lista, para usarlos cuando quiera
            Text(
                "Su cuenta",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp)
            )
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    FilaOpcion(Icons.Filled.Lock, "Cambiar PIN", MaterialTheme.coloresExtra.verde) {
                        cambiandoPin = true
                    }
                    FilaOpcion(
                        ImageVector.vectorResource(R.drawable.ic_respaldo),
                        "Respaldo de datos",
                        MaterialTheme.coloresExtra.azul
                    ) { onRespaldo() }
                    FilaOpcion(Icons.Filled.Info, "Aviso de privacidad", MaterialTheme.coloresExtra.lavanda) {
                        leyendoAviso = true
                    }
                    FilaOpcion(
                        Icons.Filled.Delete,
                        "Borrar todos los datos",
                        Tono(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error),
                        colorTexto = MaterialTheme.colorScheme.error
                    ) { borrandoDatos = true }
                }
            }
        }
        BotonAgregar(texto = "Agregar paciente", habilitado = true, onClick = onAgregar)
    }
}

//"María José Pérez" queda "Hola, María"
private fun saludo(nombre: String): String {
    val primero = nombre.trim().substringBefore(' ')
    return if (primero.isEmpty()) "Hola" else "Hola, $primero"
}

//una opcion de Su cuenta, toda la fila se puede tocar
@Composable
private fun FilaOpcion(
    icono: ImageVector,
    texto: String,
    tono: Tono,
    colorTexto: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoConFondo(rememberVectorPainter(icono), tono, tamano = 36.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colorTexto)
    }
}

@Composable
private fun TarjetaPaciente(paciente: Paciente, hoy: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarInicial(paciente.nombre, tonoPaciente(paciente.id))
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(paciente.nombre, style = MaterialTheme.typography.titleMedium)
                //"Madre, 92 años", sin fecha de nacimiento queda solo la relacion
                val edad = paciente.fechaNacimiento?.let { ReglasPaciente.textoEdad(it, hoy) }
                Text(
                    listOfNotNull(paciente.relacion, edad).joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                //los pacientes antiguos y el Yo del perfil parten sin ficha
                if (!ReglasPaciente.fichaCompleta(paciente)) EtiquetaAviso("Faltan datos de la ficha")
            }
            //la flecha muestra que al tocar se abre el paciente
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

//el formulario va en su propia pantalla, asi la lista no queda tapada por el teclado
@Composable
private fun AgregarPacienteScreen(
    perfilId: Long,
    pacientes: List<Paciente>,
    modifier: Modifier = Modifier,
    onGuardar: (Paciente) -> Unit,
    onVolver: () -> Unit
) {
    var hayCambios by rememberSaveable { mutableStateOf(false) }
    var preguntando by remember { mutableStateOf(false) }
    fun volver() {
        if (hayCambios) preguntando = true else onVolver()
    }

    BackHandler { volver() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        BarraVolver(titulo = "Agregar paciente", onVolver = { volver() })
        CompositionLocalProvider(LocalAvisarCambios provides { hayCambios = it }) {
            PacienteFormulario(
                perfilId = perfilId,
                inicial = null,
                pacientes = pacientes,
                onGuardar = onGuardar
            )
        }
    }
    if (preguntando) {
        ConfirmarSalir(
            onSalir = {
                preguntando = false
                onVolver()
            },
            onSeguir = { preguntando = false }
        )
    }
}

//Room borra en cascada las filas, pero las alarmas del sistema y los archivos hay que borrarlos aparte
private suspend fun eliminarPaciente(
    context: Context,
    paciente: Paciente,
    pacienteDao: PacienteDao,
    alarmaDao: AlarmaDao
) {
    withContext(NonCancellable) {
        alarmaDao.getIdsByPaciente(paciente.id).forEach { AlarmScheduler.cancelar(context, it) }
        //se leen antes de borrar, despues ya no quedan en la base
        val documentos = pacienteDao.getDocumentos(paciente.id)
        pacienteDao.delete(paciente)
        documentos.forEach { Documentos.borrar(it) }
    }
}