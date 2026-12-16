package com.example.historialmedico.ui.historial

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.EstadoTomas
import com.example.historialmedico.data.EventoDelDia
import com.example.historialmedico.data.ExamenDao
import com.example.historialmedico.data.HoraMedicaDao
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.ReglasCalendario
import com.example.historialmedico.data.ResumenMes
import com.example.historialmedico.data.TipoEvento
import com.example.historialmedico.data.TomasDelDia
import com.example.historialmedico.data.TomasDelDiaDao
import com.example.historialmedico.data.VacunaDao
import com.example.historialmedico.ui.theme.Tono
import com.example.historialmedico.ui.theme.coloresExtra
import com.example.historialmedico.util.Fechas

private val DIAS_SEMANA = listOf("L", "M", "M", "J", "V", "S", "D")

//un mes con el color de las tomas de cada dia y un punto por consulta, examen o vacuna
@Composable
internal fun PestanaCalendario(
    paciente: Paciente,
    tomasDelDiaDao: TomasDelDiaDao,
    horaMedicaDao: HoraMedicaDao,
    examenDao: ExamenDao,
    vacunaDao: VacunaDao
) {
    val ahora = rememberAhora()
    val hoy = Fechas.millisAIso(ahora)
    val mesDeHoy = hoy.take(7)
    var mes by rememberSaveable { mutableStateOf(mesDeHoy) }
    //null en otro mes hasta que toque un dia
    var elegido by rememberSaveable { mutableStateOf<String?>(hoy) }

    //"2026-12-31" sirve de tope en todos los meses porque se comparan como texto
    val dias = remember(paciente.id, mes) { tomasDelDiaDao.getEntre(paciente.id, "$mes-01", "$mes-31") }
        .collectAsState(initial = null).value
    val horas = remember(paciente.id) { horaMedicaDao.getByPaciente(paciente.id) }
        .collectAsState(initial = emptyList()).value
    val examenes = remember(paciente.id) { examenDao.getByPaciente(paciente.id) }
        .collectAsState(initial = emptyList()).value
    val vacunas = remember(paciente.id) { vacunaDao.getByPaciente(paciente.id) }
        .collectAsState(initial = emptyList()).value

    val semanas = remember(mes) { ReglasCalendario.semanasDelMes(mes) }
    val porFecha = remember(dias) { dias.orEmpty().associateBy { it.fecha } }
    val eventos = remember(horas, examenes, vacunas, ahora) {
        ReglasCalendario.eventosPorDia(horas, examenes, vacunas, ahora)
    }

    fun irAMes(nuevo: String) {
        mes = nuevo
        elegido = if (nuevo == mesDeHoy) hoy else null
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EncabezadoMes(
                    mes = mes,
                    onAnterior = { irAMes(ReglasCalendario.mesMovido(mes, -1)) },
                    onSiguiente = { irAMes(ReglasCalendario.mesMovido(mes, 1)) }
                )
                if (mes != mesDeHoy) {
                    TextButton(
                        onClick = { irAMes(mesDeHoy) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { Text("Volver al mes actual") }
                }
                //cada cuadro ya dice su dia completo, las letras no se leen en voz alta
                Row(
                    modifier = Modifier.clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DIAS_SEMANA.forEach { letra ->
                        Text(
                            letra,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                semanas.forEach { semana ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        semana.forEach { fecha ->
                            if (fecha == null) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                CeldaDia(
                                    fecha = fecha,
                                    hoy = hoy,
                                    dia = porFecha[fecha],
                                    eventos = eventos[fecha].orEmpty(),
                                    elegido = fecha == elegido,
                                    onElegir = { elegido = fecha }
                                )
                            }
                        }
                    }
                }
                Leyenda()
            }
        }
        //los meses que vienen no tienen tomas que resumir
        if (dias != null && mes <= mesDeHoy) ResumenDelMes(ReglasCalendario.resumenMes(dias, hoy), mes == mesDeHoy)
        DetalleDelDia(
            fecha = elegido,
            hoy = hoy,
            dia = elegido?.let { porFecha[it] },
            eventos = elegido?.let { eventos[it] }.orEmpty()
        )
    }
}

@Composable
private fun EncabezadoMes(mes: String, onAnterior: () -> Unit, onSiguiente: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onAnterior) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
        }
        Text(
            Fechas.mesVisible(mes),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        IconButton(onClick = onSiguiente) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
        }
    }
}

@Composable
private fun tonoDe(estado: EstadoTomas): Tono {
    val colores = MaterialTheme.coloresExtra.calendario
    val superficie = MaterialTheme.colorScheme.surface
    return when (estado) {
        EstadoTomas.TODAS -> colores.todas
        EstadoTomas.MAYORIA -> colores.mayoria
        EstadoTomas.POCAS -> colores.pocas
        EstadoTomas.SIN_DATOS -> colores.sinDatos
        EstadoTomas.NINGUNA, EstadoTomas.EN_CURSO -> Tono(superficie, MaterialTheme.colorScheme.onSurface)
        EstadoTomas.FUTURO -> Tono(superficie, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun colorDe(tipo: TipoEvento): Color = when (tipo) {
    TipoEvento.CONSULTA -> MaterialTheme.coloresExtra.lavanda.contenido
    TipoEvento.EXAMEN -> MaterialTheme.coloresExtra.ambar.contenido
    TipoEvento.VACUNA -> MaterialTheme.coloresExtra.rosa.contenido
}

@Composable
private fun RowScope.CeldaDia(
    fecha: String,
    hoy: String,
    dia: TomasDelDia?,
    eventos: List<EventoDelDia>,
    elegido: Boolean,
    onElegir: () -> Unit
) {
    val estado = ReglasCalendario.estadoTomas(fecha, hoy, dia)
    val tono = tonoDe(estado)
    val borde = when (estado) {
        EstadoTomas.NINGUNA -> BorderStroke(2.dp, MaterialTheme.coloresExtra.calendario.ninguna)
        EstadoTomas.FUTURO, EstadoTomas.EN_CURSO -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> null
    }
    //el anillo va por fuera del cuadro, asi no tapa el borde de un dia sin tomas
    val anillo = when {
        elegido -> MaterialTheme.colorScheme.onSurface
        fecha == hoy -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val tipos = eventos.map { it.tipo }.distinct().sortedBy { it.ordinal }
    val descripcion = buildString {
        append(Fechas.diaVisible(fecha))
        if (fecha == hoy) append(", hoy")
        append(", ")
        append(ReglasCalendario.textoTomas(fecha, hoy, dia).replaceFirstChar { it.lowercase() })
        if (tipos.isNotEmpty()) append(", con ").append(tipos.joinToString(" y ") { it.nombre })
    }
    val forma = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 52.dp)
            .clip(forma)
            .clickable(onClick = onElegir)
            .clearAndSetSemantics {
                contentDescription = descripcion
                role = Role.Button
                selected = elegido
                onClick {
                    onElegir()
                    true
                }
            }
            .border(2.dp, anillo, forma)
            .padding(3.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tono.fondo)
            .then(if (borde != null) Modifier.border(borde, RoundedCornerShape(9.dp)) else Modifier)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                fecha.takeLast(2).trimStart('0'),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.ExtraBold,
                color = tono.contenido
            )
            //siempre ocupa su alto, asi los numeros quedan a la misma altura con o sin puntos
            Row(
                modifier = Modifier.height(9.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tipos.forEach { PuntoEvento(colorDe(it)) }
            }
        }
    }
}

//el borde del color de la tarjeta lo separa de cualquier fondo del cuadro
@Composable
private fun PuntoEvento(color: Color, tamano: Int = 6) {
    Box(
        modifier = Modifier
            .size((tamano + 3).dp)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .padding(1.5.dp)
            .background(color, CircleShape)
    )
}

@Composable
private fun Leyenda() {
    val colores = MaterialTheme.coloresExtra.calendario
    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ItemLeyenda("Todas") { Cuadro(colores.todas.fondo) }
        ItemLeyenda("Faltó alguna") {
            Cuadro(colores.mayoria.fondo)
            Cuadro(colores.pocas.fondo)
        }
        ItemLeyenda("Ninguna") { Cuadro(MaterialTheme.colorScheme.surface, colores.ninguna) }
        ItemLeyenda("Sin datos") { Cuadro(colores.sinDatos.fondo) }
        TipoEvento.entries.forEach { tipo ->
            ItemLeyenda(tipo.nombre.replaceFirstChar { it.uppercase() }) { PuntoEvento(colorDe(tipo), tamano = 8) }
        }
    }
}

@Composable
private fun ItemLeyenda(texto: String, muestra: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        muestra()
        Spacer(Modifier.width(2.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Cuadro(fondo: Color, borde: Color? = null) {
    val forma = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(14.dp)
            .background(fondo, forma)
            .then(if (borde != null) Modifier.border(2.dp, borde, forma) else Modifier)
    )
}

@Composable
private fun ResumenDelMes(resumen: ResumenMes, esMesActual: Boolean) {
    if (resumen.diasConDatos == 0) {
        TarjetaResumen {
            Text("Sin datos de tomas este mes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Se registran desde esta actualización, para los medicamentos con recordatorio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaResumen(Modifier.weight(1f)) {
                Cifra("${resumen.tomadas} de ${resumen.esperadas}")
                EtiquetaCifra("tomas marcadas")
            }
            TarjetaResumen(Modifier.weight(1f)) {
                Cifra("${resumen.diasCompletos} de ${resumen.diasConDatos}")
                EtiquetaCifra("días con todas sus tomas")
            }
        }
        if (esMesActual) {
            Text(
                "Hoy se suma cuando termine el día.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TarjetaResumen(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) { contenido() }
    }
}

@Composable
private fun Cifra(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun EtiquetaCifra(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun DetalleDelDia(fecha: String?, hoy: String, dia: TomasDelDia?, eventos: List<EventoDelDia>) {
    TarjetaResumen {
        if (fecha == null) {
            Text(
                "Toque un día para ver sus tomas, consultas, exámenes y vacunas.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@TarjetaResumen
        }
        Text(Fechas.diaVisible(fecha), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            ReglasCalendario.textoTomas(fecha, hoy, dia),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        eventos.forEach { evento ->
            Row(
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PuntoEvento(colorDe(evento.tipo), tamano = 10)
                Spacer(Modifier.width(8.dp))
                Text(evento.texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text(evento.estado, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
