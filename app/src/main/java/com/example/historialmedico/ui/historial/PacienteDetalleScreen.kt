package com.example.historialmedico.ui.historial

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import com.example.historialmedico.ui.components.AvisoRecordatorios
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.historialmedico.R
import com.example.historialmedico.alarms.RecordatorioReceiver
import com.example.historialmedico.data.Alarma
import com.example.historialmedico.data.AlarmaDao
import com.example.historialmedico.data.ControlToma
import com.example.historialmedico.data.ControlTomaDao
import com.example.historialmedico.data.EstadoExamen
import com.example.historialmedico.data.Examen
import com.example.historialmedico.data.ExamenDao
import com.example.historialmedico.data.HoraMedica
import com.example.historialmedico.data.HoraMedicaDao
import com.example.historialmedico.data.Medicamento
import com.example.historialmedico.data.MedicamentoDao
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.PresionArterial
import com.example.historialmedico.data.PresionArterialDao
import com.example.historialmedico.data.ReglasAsistencia
import com.example.historialmedico.data.ReglasPaciente
import com.example.historialmedico.data.ReglasPastillas
import com.example.historialmedico.data.ReglasVacuna
import com.example.historialmedico.data.Vacuna
import com.example.historialmedico.data.TomasDelDiaDao
import com.example.historialmedico.data.VacunaDao
import com.example.historialmedico.export.PdfExporter
import com.example.historialmedico.security.SalidaInterna
import com.example.historialmedico.ui.theme.Tono
import com.example.historialmedico.ui.theme.coloresExtra
import com.example.historialmedico.util.Fechas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
fun PacienteDetalleScreen(
    paciente: Paciente,
    pacientes: List<Paciente>,
    medicamentoDao: MedicamentoDao,
    horaMedicaDao: HoraMedicaDao,
    examenDao: ExamenDao,
    alarmaDao: AlarmaDao,
    controlTomaDao: ControlTomaDao,
    presionArterialDao: PresionArterialDao,
    vacunaDao: VacunaDao,
    tomasDelDiaDao: TomasDelDiaDao,
    onGuardarPaciente: (Paciente) -> Unit,
    onEliminarPaciente: () -> Unit,
    onMostrarEmergencia: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
) {
    var pestana by rememberSaveable { mutableStateOf(Pestana.HOY) }
    //null = se ven las tarjetas, si no, la lista abierta
    var seccion by rememberSaveable { mutableStateOf<Seccion?>(null) }
    //dentro de una lista: el registro abierto o el formulario para agregar
    var detalleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var agregando by rememberSaveable { mutableStateOf(false) }
    //dentro de un detalle: true mientras se edita ese registro
    var editando by rememberSaveable { mutableStateOf(false) }
    //true mientras se completa o edita la ficha
    var editandoFicha by rememberSaveable { mutableStateOf(false) }
    //guarda lo escrito en un formulario aunque se cambie de pestaña
    val estados = rememberSaveableStateHolder()
    //los avisa el formulario abierto y se mantienen aunque este en otra pestaña
    var cambiosHistorial by rememberSaveable { mutableStateOf(false) }
    var cambiosFicha by rememberSaveable { mutableStateOf(false) }
    //lo que se iba a hacer cuando se pregunto si salir sin guardar
    var alConfirmarSalida by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun siSaleSinGuardar(hayCambios: Boolean, accion: () -> Unit) {
        if (hayCambios) alConfirmarSalida = accion else accion()
    }

    fun abrir(nueva: Seccion?) {
        //al cerrar una lista se borra lo guardado, asi despues no aparece un formulario viejo
        seccion?.let { estados.removeState(it.name) }
        seccion = nueva
        detalleId = null
        agregando = false
        editando = false
        cambiosHistorial = false
    }

    //cada llamada vuelve un paso: formulario, detalle, lista y tarjetas
    fun volver() {
        cambiosHistorial = false
        when {
            agregando -> agregando = false
            editando -> editando = false
            detalleId != null -> detalleId = null
            else -> abrir(null)
        }
    }

    //igual que abrir, al cerrar el formulario de la ficha se borra lo que no se guardo
    fun cerrarFicha() {
        estados.removeState(Pestana.FICHA.name)
        editandoFicha = false
        cambiosFicha = false
    }

    //un formulario en otra pestaña tambien se pierde al salir del paciente
    fun salirDelPaciente() = siSaleSinGuardar(cambiosHistorial || cambiosFicha) { onBack() }

    BackHandler {
        //atras primero cierra lo abierto, despues vuelve a Hoy y desde Hoy a Pacientes
        when {
            pestana == Pestana.HISTORIAL && seccion != null -> siSaleSinGuardar(cambiosHistorial) { volver() }
            pestana == Pestana.FICHA && editandoFicha -> siSaleSinGuardar(cambiosFicha) { cerrarFicha() }
            pestana != Pestana.HOY -> pestana = Pestana.HOY
            else -> salirDelPaciente()
        }
    }

    alConfirmarSalida?.let { accion ->
        ConfirmarSalir(
            onSalir = {
                alConfirmarSalida = null
                accion()
            },
            onSeguir = { alConfirmarSalida = null }
        )
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.clip(
                    MaterialTheme.shapes.large.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
                )
            ) {
                NavigationBarItem(
                    selected = pestana == Pestana.HOY,
                    onClick = { pestana = Pestana.HOY },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Hoy") }
                )
                NavigationBarItem(
                    selected = pestana == Pestana.HISTORIAL,
                    onClick = {
                        //si ya esta en Historial, tocarlo de nuevo vuelve a las tarjetas
                        if (pestana == Pestana.HISTORIAL) siSaleSinGuardar(cambiosHistorial) { abrir(null) }
                        pestana = Pestana.HISTORIAL
                    },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text("Historial") }
                )
                NavigationBarItem(
                    selected = pestana == Pestana.CALENDARIO,
                    onClick = { pestana = Pestana.CALENDARIO },
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    label = { Text("Calendario") }
                )
                NavigationBarItem(
                    selected = pestana == Pestana.FICHA,
                    onClick = {
                        //igual que Historial, tocarlo de nuevo cierra el formulario
                        if (pestana == Pestana.FICHA && editandoFicha) siSaleSinGuardar(cambiosFicha) { cerrarFicha() }
                        pestana = Pestana.FICHA
                    },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text("Ficha") }
                )
                NavigationBarItem(
                    selected = pestana == Pestana.COMPARTIR,
                    onClick = { pestana = Pestana.COMPARTIR },
                    icon = { Icon(Icons.Filled.Share, contentDescription = null) },
                    label = { Text("Compartir") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            val abierta = seccion
            when {
                pestana == Pestana.HOY -> {
                    EncabezadoPaciente(paciente, onCambiar = { salirDelPaciente() })
                    PestanaHoy(
                        paciente,
                        medicamentoDao,
                        alarmaDao,
                        controlTomaDao,
                        horaMedicaDao,
                        examenDao,
                        vacunaDao,
                        tomasDelDiaDao
                    )
                }

                pestana == Pestana.CALENDARIO -> {
                    EncabezadoPaciente(paciente, onCambiar = { salirDelPaciente() })
                    PestanaCalendario(paciente, tomasDelDiaDao, horaMedicaDao, examenDao, vacunaDao)
                }

                pestana == Pestana.COMPARTIR -> {
                    EncabezadoPaciente(paciente, onCambiar = { salirDelPaciente() })
                    PestanaCompartir(
                        paciente,
                        medicamentoDao,
                        horaMedicaDao,
                        examenDao,
                        presionArterialDao,
                        vacunaDao
                    )
                }

                pestana == Pestana.FICHA && editandoFicha -> {
                    BarraVolver(
                        titulo = if (ReglasPaciente.fichaCompleta(paciente)) "Editar ficha" else "Completar ficha",
                        onVolver = { siSaleSinGuardar(cambiosFicha) { cerrarFicha() } }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        estados.SaveableStateProvider(Pestana.FICHA.name) {
                            CompositionLocalProvider(LocalAvisarCambios provides { cambiosFicha = it }) {
                                PacienteFormulario(
                                    perfilId = paciente.perfilId,
                                    inicial = paciente,
                                    pacientes = pacientes,
                                    onGuardar = {
                                        onGuardarPaciente(it)
                                        cerrarFicha()
                                    }
                                )
                            }
                        }
                    }
                }

                pestana == Pestana.FICHA -> {
                    EncabezadoPaciente(paciente, onCambiar = { salirDelPaciente() })
                    PestanaFicha(
                        paciente = paciente,
                        onEditar = { editandoFicha = true },
                        onEliminar = onEliminarPaciente,
                        onMostrarEmergencia = onMostrarEmergencia
                    )
                }

                abierta != null -> {
                    //en el detalle no va titulo aqui porque el detalle muestra el nombre del registro
                    BarraVolver(
                        titulo = when {
                            agregando -> abierta.tituloAgregar
                            editando -> abierta.tituloEditar
                            detalleId != null -> null
                            else -> abierta.titulo
                        },
                        onVolver = { siSaleSinGuardar(cambiosHistorial) { volver() } },
                        icono = painterResource(abierta.icono),
                        tono = tonoSeccion(abierta)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        estados.SaveableStateProvider(abierta.name) {
                            CompositionLocalProvider(LocalAvisarCambios provides { cambiosHistorial = it }) {
                                when (abierta) {
                                    Seccion.MEDICAMENTOS -> MedicamentosSection(
                                        dao = medicamentoDao,
                                        alarmaDao = alarmaDao,
                                        paciente = paciente,
                                        detalleId = detalleId,
                                        agregando = agregando,
                                        editando = editando,
                                        onVerDetalle = { detalleId = it },
                                        onAgregar = { agregando = true },
                                        onEditar = { editando = true },
                                        onVolver = { volver() }
                                    )

                                    Seccion.HORAS_MEDICAS -> HorasMedicasSection(
                                        dao = horaMedicaDao,
                                        alarmaDao = alarmaDao,
                                        examenDao = examenDao,
                                        paciente = paciente,
                                        detalleId = detalleId,
                                        agregando = agregando,
                                        editando = editando,
                                        onVerDetalle = { detalleId = it },
                                        onAgregar = { agregando = true },
                                        onEditar = { editando = true },
                                        onVolver = { volver() }
                                    )

                                    Seccion.EXAMENES -> ExamenesSection(
                                        dao = examenDao,
                                        horaMedicaDao = horaMedicaDao,
                                        paciente = paciente,
                                        detalleId = detalleId,
                                        agregando = agregando,
                                        editando = editando,
                                        onVerDetalle = { detalleId = it },
                                        onAgregar = { agregando = true },
                                        onEditar = { editando = true },
                                        onVolver = { volver() }
                                    )

                                    Seccion.PRESION -> PresionArterialSection(
                                        dao = presionArterialDao,
                                        paciente = paciente,
                                        detalleId = detalleId,
                                        agregando = agregando,
                                        editando = editando,
                                        onVerDetalle = { detalleId = it },
                                        onAgregar = { agregando = true },
                                        onEditar = { editando = true },
                                        onVolver = { volver() }
                                    )

                                    Seccion.VACUNAS -> VacunasSection(
                                        dao = vacunaDao,
                                        alarmaDao = alarmaDao,
                                        paciente = paciente,
                                        detalleId = detalleId,
                                        agregando = agregando,
                                        editando = editando,
                                        onVerDetalle = { detalleId = it },
                                        onAgregar = { agregando = true },
                                        onEditar = { editando = true },
                                        onVolver = { volver() }
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    EncabezadoPaciente(paciente, onCambiar = { salirDelPaciente() })
                    TarjetasHistorial(
                        paciente,
                        medicamentoDao,
                        horaMedicaDao,
                        examenDao,
                        presionArterialDao,
                        vacunaDao,
                        onAbrir = { abrir(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EncabezadoPaciente(paciente: Paciente, onCambiar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarInicial(paciente.nombre, tonoPaciente(paciente.id))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(paciente.nombre, style = MaterialTheme.typography.headlineSmall)
            Text(
                paciente.relacion,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        //con borde, asi se ve como boton y no como texto suelto
        OutlinedButton(
            onClick = onCambiar,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        ) { Text("Cambiar") }
    }
}

@Composable
private fun TarjetasHistorial(
    paciente: Paciente,
    medicamentoDao: MedicamentoDao,
    horaMedicaDao: HoraMedicaDao,
    examenDao: ExamenDao,
    presionArterialDao: PresionArterialDao,
    vacunaDao: VacunaDao,
    onAbrir: (Seccion) -> Unit
) {
    val ahora = rememberAhora()
    //null hasta que Room responde, para no mostrar "Ninguno todavía" por un instante
    val medicamentos = remember(paciente.id) { medicamentoDao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val horasMedicas = remember(paciente.id) { horaMedicaDao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val examenes = remember(paciente.id) { examenDao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val presiones = remember(paciente.id) { presionArterialDao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val vacunas = remember(paciente.id) { vacunaDao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Historial", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        //tarjetas de a 2 por fila
        Seccion.entries.chunked(2).forEach { fila ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fila.forEach { s ->
                    val resumen = when (s) {
                        Seccion.MEDICAMENTOS -> medicamentos?.let { resumenMedicamentos(it.size) }
                        Seccion.HORAS_MEDICAS ->
                            horasMedicas?.let { resumenHorasMedicas(it, ahora) }

                        Seccion.EXAMENES -> examenes?.let { resumenExamenes(it) }
                        Seccion.PRESION -> presiones?.let { resumenPresion(it) }
                        Seccion.VACUNAS -> vacunas?.let { resumenVacunas(it, Fechas.millisAIso(ahora)) }
                    }
                    Card(
                        onClick = { onAbrir(s) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 140.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconoConFondo(painterResource(s.icono), tonoSeccion(s))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    s.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                resumen?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                //si la fila queda con una sola, ocupa media fila como las demas
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun resumenMedicamentos(cantidad: Int): String = when (cantidad) {
    0 -> "Ninguno todavía"
    1 -> "1 registrado"
    else -> "$cantidad registrados"
}

private fun resumenHorasMedicas(horas: List<HoraMedica>, ahora: Long): String {
    val proxima = proximaHora(horas, ahora)
    return when {
        horas.isEmpty() -> "Ninguna todavía"
        proxima == null -> "Sin horas próximas"
        else -> "Próxima: ${Fechas.isoAVisible(Fechas.millisAIso(proxima.fechaHora))}"
    }
}

private fun resumenExamenes(examenes: List<Examen>): String {
    val pendientes = examenes.count { it.estado != EstadoExamen.REALIZADO }
    return when {
        examenes.isEmpty() -> "Ninguno todavía"
        pendientes == 0 -> "Todos realizados"
        pendientes == 1 -> "1 pendiente"
        else -> "$pendientes pendientes"
    }
}

private fun resumenVacunas(vacunas: List<Vacuna>, hoy: String): String {
    val proxima = ReglasVacuna.proxima(vacunas, hoy)?.proximaDosis
    return when {
        vacunas.isEmpty() -> "Ninguna todavía"
        proxima != null -> "Próxima dosis: ${Fechas.isoAVisible(proxima)}"
        vacunas.size == 1 -> "1 registrada"
        else -> "${vacunas.size} registradas"
    }
}

//el DAO las entrega de la mas nueva a la mas antigua
private fun resumenPresion(presiones: List<PresionArterial>): String =
    presiones.firstOrNull()?.let { "Última: ${it.sistolica}/${it.diastolica}" } ?: "Sin mediciones"

//el DAO las entrega ordenadas por fecha, la primera futura es la próxima
private fun proximaHora(horas: List<HoraMedica>, ahora: Long): HoraMedica? =
    horas.firstOrNull { it.fechaHora > ahora }

//el DAO los entrega ordenados por fecha, uno agendado para hoy todavia cuenta como proximo
private fun proximoExamen(examenes: List<Examen>, hoy: String): Examen? =
    examenes.firstOrNull {
        it.estado == EstadoExamen.AGENDADO && it.fecha != null && it.fecha >= hoy
    }

//se renueva al volver a la app, para que "hoy" y "proxima" no queden atrasados
@Composable
internal fun rememberAhora(): Long {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { ahora = System.currentTimeMillis() }
    return ahora
}

@Composable
private fun PestanaHoy(
    paciente: Paciente,
    medicamentoDao: MedicamentoDao,
    alarmaDao: AlarmaDao,
    controlTomaDao: ControlTomaDao,
    horaMedicaDao: HoraMedicaDao,
    examenDao: ExamenDao,
    vacunaDao: VacunaDao,
    tomasDelDiaDao: TomasDelDiaDao
) {
    val ahora = rememberAhora()
    val hoy = Fechas.millisAIso(ahora)
    //null hasta que Room responde: si no, "No hay tomas" o una toma sin marcar se ven un instante
    val medicamentos = remember(paciente.id) { medicamentoDao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val alarmas = remember(paciente.id) { alarmaDao.getDeMedicamentos(paciente.id) }
        .collectAsState(initial = null).value
    val controles = remember(paciente.id, hoy) { controlTomaDao.getDelDia(paciente.id, hoy) }
        .collectAsState(initial = null).value
    val horasMedicas by remember(paciente.id) { horaMedicaDao.getByPaciente(paciente.id) }
        .collectAsState(initial = emptyList())
    val examenes by remember(paciente.id) { examenDao.getByPaciente(paciente.id) }
        .collectAsState(initial = emptyList())
    val vacunas by remember(paciente.id) { vacunaDao.getByPaciente(paciente.id) }
        .collectAsState(initial = emptyList())
    val hayRecordatorios by remember { alarmaDao.hayActivas() }.collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val tomasDeHoy = if (medicamentos != null && alarmas != null && controles != null)
        calcularTomasDeHoy(medicamentos, alarmas, controles) else null
    val proxima = proximaHora(horasMedicas, ahora)
    val examen = proximoExamen(examenes, hoy)
    val vacuna = ReglasVacuna.proxima(vacunas, hoy)
    val porResponder = ReglasAsistencia.porResponder(horasMedicas, ahora)

    //cada cambio en las tomas de hoy queda guardado para el calendario
    LaunchedEffect(paciente.id, hoy, tomasDeHoy) {
        if (tomasDeHoy != null) tomasDelDiaDao.actualizar(paciente.id, hoy)
    }

    fun responder(horaMedica: HoraMedica, asistio: Boolean) {
        scope.launch {
            withContext(NonCancellable) { horaMedicaDao.setAsistio(horaMedica.id, asistio) }
        }
    }

    fun marcar(toma: TomaDeHoy, tomada: Boolean) {
        //si el recordatorio ya llego, ya no hace falta que siga en la barra
        if (tomada) RecordatorioReceiver.quitarNotificacion(context, toma.alarmaId)
        scope.launch {
            //si sale de la pantalla justo despues de tocar, la toma igual se guarda
            withContext(NonCancellable) {
                controlTomaDao.marcarToma(toma.medicamento.id, hoy, toma.hora, tomada)
            }
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        //espera a Room, asi no dice "No hay tomas" por un instante
        if (tomasDeHoy != null) ResumenHoy(hoy, tomasDeHoy)
        //arriba de las tomas, asi se responde antes de que la consulta salga de la semana
        porResponder?.let { consulta ->
            TarjetaAsistencia(consulta, onResponder = { responder(consulta, it) })
        }
        //el mismo aviso de pacientes, aqui se ve todos los dias
        if (hayRecordatorios) AvisoRecordatorios()
        tomasDeHoy?.forEach { toma ->
            if (toma.tomada) {
                TomaHecha(toma, onDesmarcar = { marcar(toma, false) })
            } else {
                TomaPendiente(toma, onTomar = { marcar(toma, true) })
            }
        }
        proxima?.let {
            TarjetaProximo(
                etiqueta = "Próxima hora médica",
                nombre = it.especialidad,
                fecha = Fechas.fechaHoraVisible(it.fechaHora),
                icono = R.drawable.ic_hora_medica,
                tono = MaterialTheme.coloresExtra.lavanda,
                lugar = it.lugar
            )
        }
        //proximoExamen solo devuelve agendados, que siempre tienen fechas
        if (examen?.fecha != null) {
            TarjetaProximo(
                etiqueta = "Próximo examen",
                nombre = examen.tipo,
                fecha = Fechas.isoAVisible(examen.fecha),
                icono = R.drawable.ic_examen,
                tono = MaterialTheme.coloresExtra.ambar
            )
        }
        //proxima solo devuelve vacunas con proxima dosis
        vacuna?.proximaDosis?.let {
            TarjetaProximo(
                etiqueta = "Próxima vacuna",
                nombre = vacuna.nombre,
                fecha = Fechas.isoAVisible(it),
                icono = R.drawable.ic_vacuna,
                tono = MaterialTheme.coloresExtra.rosa
            )
        }
    }
}

//fecha, cuantas tomas quedan y una marca por toma, llenas las ya tomadas
@Composable
private fun ResumenHoy(hoy: String, tomas: List<TomaDeHoy>) {
    val extra = MaterialTheme.coloresExtra
    val tomadas = tomas.count { it.tomada }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = extra.resumen.fondo,
            contentColor = extra.resumen.contenido
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            //hoy se renueva al volver a la app, asi la fecha cambia sola despues de medianoche
            Text(
                Fechas.diaVisible(hoy),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = extra.fechaResumen
            )
            Text(textoResumen(tomas.size, tomas.size - tomadas), style = MaterialTheme.typography.headlineSmall)
            if (tomas.isEmpty()) {
                Text("Los medicamentos con recordatorio aparecen aquí.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(tomas.size) { i ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .background(if (i < tomadas) extra.barraLlena else extra.barraVacia, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

private fun textoResumen(total: Int, quedan: Int): String = when {
    total == 0 -> "No hay tomas para hoy"
    quedan == 0 -> "Ya marcó todas las tomas de hoy"
    quedan == 1 -> "Le queda 1 toma hoy"
    else -> "Le quedan $quedan tomas hoy"
}

@Composable
private fun TomaPendiente(toma: TomaDeHoy, onTomar: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoConFondo(painterResource(R.drawable.ic_medicamento), MaterialTheme.coloresExtra.verde)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    NombreYDosis(toma.medicamento, MaterialTheme.typography.titleLarge)
                    Text(
                        "A las ${Fechas.minutosAHora(toma.hora)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            toma.pocasPastillas?.let { EtiquetaAviso(textoReponer(it)) }
            Button(
                onClick = onTomar,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Marcar como tomada")
            }
        }
    }
}

//aviso corto para Hoy, el detalle del medicamento dice para cuantos dias alcanzan
private fun textoReponer(cantidad: Int): String = when (cantidad) {
    0 -> "Se acabaron las pastillas"
    1 -> "Queda 1 pastilla, reponga pronto"
    else -> "Quedan $cantidad pastillas, reponga pronto"
}

@Composable
private fun TomaHecha(toma: TomaDeHoy, onDesmarcar: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            //cuadro lleno con el visto, asi la toma hecha se distingue de las pendientes
            IconoConFondo(
                rememberVectorPainter(Icons.Filled.Check),
                Tono(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                NombreYDosis(toma.medicamento, MaterialTheme.typography.titleMedium)
                //"tomada" va en texto y no solo en el icono
                Text(
                    "A las ${Fechas.minutosAHora(toma.hora)}, ya tomada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            //por si se marco sin querer
            TextButton(onClick = onDesmarcar) { Text("Desmarcar") }
        }
    }
}

//pregunta si fue a una consulta que ya paso, la respuesta se ve en el calendario
@Composable
private fun TarjetaAsistencia(consulta: HoraMedica, onResponder: (Boolean) -> Unit) {
    val tono = MaterialTheme.coloresExtra.lavanda
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoConFondo(painterResource(R.drawable.ic_hora_medica), tono)
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "¿Fue a esta consulta?",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = tono.contenido
                    )
                    Text(consulta.especialidad, style = MaterialTheme.typography.titleMedium)
                    Text(Fechas.fechaHoraVisible(consulta.fechaHora), style = MaterialTheme.typography.bodyLarge)
                }
            }
            BotonesAsistencia(onResponder)
        }
    }
}

//proxima hora medica o examen, la misma tarjeta para los dos con el color de su seccion
@Composable
private fun TarjetaProximo(
    etiqueta: String,
    nombre: String,
    fecha: String,
    @DrawableRes icono: Int,
    tono: Tono,
    lugar: String? = null
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconoConFondo(painterResource(icono), tono)
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    etiqueta,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = tono.contenido
                )
                Text(nombre, style = MaterialTheme.typography.titleMedium)
                Text(fecha, style = MaterialTheme.typography.bodyLarge)
                lugar?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

//una toma es un recordatorio de un medicamento para hoy, pocasPastillas es null si no hay que avisar
private data class TomaDeHoy(
    val alarmaId: Long,
    val medicamento: Medicamento,
    val hora: Int,
    val tomada: Boolean,
    val pocasPastillas: Int?
)

//junta cada recordatorio con su medicamento y lo marcado hoy, primero las pendientes y por hora
private fun calcularTomasDeHoy(
    medicamentos: List<Medicamento>,
    alarmas: List<Alarma>,
    controles: List<ControlToma>
): List<TomaDeHoy> {
    val porId = medicamentos.associateBy { it.id }
    val tomadas = controles.filter { it.tomado }.map { it.medicamentoId to it.hora }.toSet()
    //igual que en la lista de medicamentos: cada recordatorio con hora es una toma al dia
    val tomasPorDia = alarmas.filter { it.hora != null }.groupingBy { it.medicamentoId }.eachCount()
    return alarmas.mapNotNull { alarma ->
        //si la alarma llega antes que su medicamento, se salta hasta la siguiente actualizacion
        val medicamento = alarma.medicamentoId?.let { porId[it] } ?: return@mapNotNull null
        //uno suspendido no se toma, no tiene tomas que marcar
        if (medicamento.suspendidoDesde != null) return@mapNotNull null
        val hora = alarma.hora ?: return@mapNotNull null
        val cantidad = medicamento.cantidad
        val dias = cantidad?.let {
            ReglasPastillas.diasRestantes(it, medicamento.unidadesPorToma, tomasPorDia[medicamento.id] ?: 0)
        }
        TomaDeHoy(
            alarma.id,
            medicamento,
            hora,
            tomada = (medicamento.id to hora) in tomadas,
            pocasPastillas = if (ReglasPastillas.quedanPocas(dias)) cantidad else null
        )
    }.sortedWith(compareBy<TomaDeHoy>({ it.tomada }, { it.hora }))
}

//cada seccion con su color, el mismo en el historial y en Hoy
@Composable
private fun tonoSeccion(seccion: Seccion): Tono = when (seccion) {
    Seccion.MEDICAMENTOS -> MaterialTheme.coloresExtra.verde
    Seccion.HORAS_MEDICAS -> MaterialTheme.coloresExtra.lavanda
    Seccion.EXAMENES -> MaterialTheme.coloresExtra.ambar
    Seccion.PRESION -> MaterialTheme.coloresExtra.azul
    Seccion.VACUNAS -> MaterialTheme.coloresExtra.rosa
}

@Composable
private fun PestanaCompartir(
    paciente: Paciente,
    medicamentoDao: MedicamentoDao,
    horaMedicaDao: HoraMedicaDao,
    examenDao: ExamenDao,
    presionArterialDao: PresionArterialDao,
    vacunaDao: VacunaDao
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var exportando by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Compartir", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Crea un PDF con el historial para mostrárselo o enviárselo a su médico.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "Incluye la ficha del paciente, medicamentos, horas médicas, exámenes, presión, vacunas y documentos escaneados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Button(
            onClick = {
                exportando = true
                scope.launch {
                    val uri = try {
                        withContext(Dispatchers.IO) {
                            val medicamentos = medicamentoDao.getByPaciente(paciente.id).first()
                            val horasMedicas = horaMedicaDao.getByPaciente(paciente.id).first()
                            val examenes = examenDao.getByPaciente(paciente.id).first()
                            val presiones =
                                presionArterialDao.getByPaciente(paciente.id).first()
                            val vacunas = vacunaDao.getByPaciente(paciente.id).first()
                            PdfExporter.generarPdf(
                                context,
                                paciente,
                                medicamentos,
                                horasMedicas,
                                examenes,
                                presiones,
                                vacunas
                            )
                        }
                    } catch (e: IOException) {
                        null
                    } catch (e: OutOfMemoryError) {
                        null
                    }
                    exportando = false
                    if (uri == null) {
                        Toast.makeText(context, "No se pudo generar el PDF", Toast.LENGTH_LONG)
                            .show()
                        return@launch
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Compartir historial"))
                    SalidaInterna.marcar()
                }
            },
            enabled = !exportando,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (exportando) "Generando PDF..." else "Compartir historial en PDF")
        }
    }
}

//pestaña de la barra inferior
private enum class Pestana { HOY, HISTORIAL, CALENDARIO, FICHA, COMPARTIR }

//cada tarjeta del historial abre una de estas listas
private enum class Seccion(
    val titulo: String,
    val tituloAgregar: String,
    val tituloEditar: String,
    @DrawableRes val icono: Int
) {
    MEDICAMENTOS(
        "Medicamentos",
        "Agregar medicamento",
        "Editar medicamento",
        R.drawable.ic_medicamento
    ),
    HORAS_MEDICAS(
        "Horas médicas",
        "Agregar hora médica",
        "Editar hora médica",
        R.drawable.ic_hora_medica
    ),
    EXAMENES("Exámenes", "Agregar examen", "Editar examen", R.drawable.ic_examen),
    PRESION("Presión", "Agregar medición", "Editar medición", R.drawable.ic_presion),
    VACUNAS("Vacunas", "Agregar vacuna", "Editar vacuna", R.drawable.ic_vacuna)
}
