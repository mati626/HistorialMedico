package com.example.historialmedico.ui.historial

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.Medicamento
import com.example.historialmedico.ui.theme.Tono
import com.example.historialmedico.ui.theme.coloresExtra

//piezas que comparten las listas y los detalles del historial

//tarjeta con un titulo chico arriba para agrupar datos del detalle
@Composable
internal fun BloqueDetalle(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                titulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            contenido()
        }
    }
}

//boton rojo para eliminar, va en el detalle y nunca en la lista
@Composable
internal fun BotonEliminar(texto: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.error
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Icon(Icons.Filled.Delete, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(texto)
    }
}

@Composable
internal fun BotonEditar(texto: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Icon(Icons.Filled.Edit, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(texto)
    }
}

//pide confirmar antes de borrar porque no se puede deshacer
@Composable
internal fun ConfirmarEliminar(
    titulo: String,
    texto: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(onClick = onConfirmar) { Text("Eliminar") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

//el formulario abierto avisa aqui si tiene algo sin guardar, la pantalla que lo muestra pregunta antes de cerrarlo
internal val LocalAvisarCambios = compositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
internal fun AvisarCambios(hayCambios: Boolean) {
    val avisar = LocalAvisarCambios.current
    LaunchedEffect(hayCambios) { avisar(hayCambios) }
}

@Composable
internal fun ConfirmarSalir(onSalir: () -> Unit, onSeguir: () -> Unit) {
    AlertDialog(
        onDismissRequest = onSeguir,
        title = { Text("¿Salir sin guardar?") },
        text = { Text("Los cambios que hizo en este formulario no se han guardado. Si sale ahora, se perderán.") },
        confirmButton = {
            TextButton(onClick = onSalir) { Text("Salir sin guardar") }
        },
        dismissButton = {
            TextButton(onClick = onSeguir) { Text("Seguir editando") }
        }
    )
}

//tarjeta de una lista, se puede tocar entera y abre el detalle
@Composable
internal fun TarjetaLista(onClick: () -> Unit, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            contenido()
            //esta fila solo muestra que al tocar se abre el detalle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Ver detalle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

//cuadro con la inicial y el color del paciente, ayuda a reconocerlo de un vistazo
//el nombre ya esta al lado, por eso el lector de pantalla no lee la letra
@Composable
internal fun AvatarInicial(nombre: String, tono: Tono) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .background(tono.fondo, MaterialTheme.shapes.medium)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center
    ) {
        Text(
            nombre.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = tono.contenido
        )
    }
}

//sale del id y no de la posicion, asi el color no cambia al agregar o borrar otro paciente
@Composable
internal fun tonoPaciente(id: Long): Tono {
    val extra = MaterialTheme.coloresExtra
    val tonos = listOf(extra.verde, extra.lavanda, extra.ambar, extra.azul)
    return tonos[(id - 1).mod(tonos.size)]
}

//icono sobre un cuadro de color, dice de un vistazo de que seccion es la tarjeta
@Composable
internal fun IconoConFondo(icono: Painter, tono: Tono, tamano: Dp = 48.dp) {
    Box(
        modifier = Modifier
            .size(tamano)
            .background(tono.fondo, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = null, tint = tono.contenido, modifier = Modifier.size(tamano * 0.55f))
    }
}

//aviso corto con fondo rojo suave, el icono lo hace notar y el texto dice que pasa
@Composable
internal fun EtiquetaAviso(texto: String) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.errorContainer, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

//boton fijo abajo de cada lista, se ve siempre aunque la lista sea larga
@Composable
internal fun BotonAgregar(texto: String, habilitado: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .heightIn(min = 56.dp)
    ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(texto)
    }
}

//boton Volver y titulo arriba de las listas y formularios, null = sin titulo
@Composable
internal fun BarraVolver(titulo: String?, onVolver: () -> Unit, icono: Painter? = null, tono: Tono? = null) {
    TextButton(onClick = onVolver) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Volver")
    }
    if (titulo != null) {
        //el mismo icono y color de la tarjeta que abrio la pantalla, asi se sabe donde se esta
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icono != null && tono != null) {
                IconoConFondo(icono, tono, tamano = 44.dp)
                Spacer(Modifier.width(12.dp))
            }
            Text(
                titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

//respuesta a si fue a una hora medica, en Hoy y en su detalle
@Composable
internal fun BotonesAsistencia(onResponder: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { onResponder(true) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) { Text("Sí, fui") }
        OutlinedButton(
            onClick = { onResponder(false) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
        ) { Text("No fui") }
    }
}

//nombre arriba y dosis abajo, asi un nombre largo como Amoxicilina + Acido clavulanico no corta la dosis
@Composable
internal fun NombreYDosis(medicamento: Medicamento, estiloNombre: TextStyle) {
    Column {
        Text(medicamento.nombre, style = estiloNombre, fontWeight = FontWeight.Bold)
        Text(medicamento.dosis, style = MaterialTheme.typography.bodyLarge)
    }
}