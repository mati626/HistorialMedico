package com.example.historialmedico.ui.historial

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.PresionArterial
import com.example.historialmedico.ui.theme.coloresExtra
import com.example.historialmedico.util.Fechas
import kotlin.math.roundToInt

//las ultimas mediciones, con mas los puntos quedan muy juntos en el celular
private const val MAXIMO_PUNTOS = 15

//espacio arriba, abajo y a la derecha para que el punto elegido con su borde no se corte
private val MARGEN = 8.dp

//lineas guia de 20 en 20, o de 40 si los valores estan muy separados
private class Escala(val minimo: Int, val maximo: Int, val paso: Int)

private fun escalaDe(serie: List<PresionArterial>): Escala {
    val bajo = serie.minOf { it.diastolica }
    val alto = serie.maxOf { it.sistolica }
    val paso = if (alto - bajo > 100) 40 else 20
    //la sistolica siempre es mayor que la diastolica, asi minimo y maximo nunca quedan iguales
    return Escala(minimo = bajo / paso * paso, maximo = (alto + paso - 1) / paso * paso, paso = paso)
}

//muestra los valores tal cual, sin zonas ni limites: la app registra la presion, no la interpreta
//la lista de abajo tiene cada valor, el grafico solo ayuda a ver como cambian
@Composable
internal fun GraficoPresion(mediciones: List<PresionArterial>) {
    //el DAO las entrega de la mas nueva a la mas antigua, el grafico va de izquierda a derecha en el tiempo
    val serie = remember(mediciones) { mediciones.take(MAXIMO_PUNTOS).asReversed() }
    if (serie.size < 2) return
    //sin elegir muestra la ultima, si se borra la elegida vuelve a la ultima
    var elegidaId by rememberSaveable { mutableStateOf<Long?>(null) }
    val elegida = serie.firstOrNull { it.id == elegidaId } ?: serie.last()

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
            Text(
                "Últimas ${serie.size} mediciones",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilaSerie("Sistólica", elegida.sistolica, MaterialTheme.coloresExtra.sistolica)
                FilaSerie("Diastólica", elegida.diastolica, MaterialTheme.coloresExtra.diastolica)
                Text(
                    Fechas.fechaHoraVisible(elegida.fechaHora),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LienzoPresion(serie, elegida, onElegir = { elegidaId = it.id })
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    fechaCorta(serie.first()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    fechaCorta(serie.last()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Toque o deslice el dedo sobre el gráfico para ver otra medición.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun fechaCorta(medicion: PresionArterial): String =
    Fechas.isoAVisible(Fechas.millisAIso(medicion.fechaHora))

//la raya de color dice cual linea es, el texto va en el color del tema para que se lea bien
@Composable
private fun FilaSerie(nombre: String, valor: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 20.dp, height = 3.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            nombre,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 96.dp)
        )
        Text("$valor mmHg", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LienzoPresion(
    serie: List<PresionArterial>,
    elegida: PresionArterial,
    onElegir: (PresionArterial) -> Unit
) {
    val sistolica = MaterialTheme.coloresExtra.sistolica
    val diastolica = MaterialTheme.coloresExtra.diastolica
    val superficie = MaterialTheme.colorScheme.surface
    val guia = MaterialTheme.colorScheme.outlineVariant
    val textoEje = MaterialTheme.colorScheme.onSurfaceVariant
    val estiloEje = MaterialTheme.typography.bodySmall.copy(color = textoEje)
    val medidor = rememberTextMeasurer()
    val escala = remember(serie) { escalaDe(serie) }
    val elegidaIndice = serie.indexOf(elegida)
    //lo mismo para dibujar y para saber que punto se toco
    val margenIzquierdo = with(LocalDensity.current) {
        medidor.measure("000", estiloEje).size.width + MARGEN.toPx()
    }
    val alElegir by rememberUpdatedState(onElegir)

    fun indiceCercano(x: Float, ancho: Float, margenDerecho: Float): Int {
        val paso = (ancho - margenDerecho - margenIzquierdo) / (serie.size - 1)
        return ((x - margenIzquierdo) / paso).roundToInt().coerceIn(0, serie.size - 1)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics {
                contentDescription =
                    "Gráfico de la presión sistólica y diastólica de las últimas ${serie.size} mediciones. " +
                        "Cada valor está en la lista de mediciones."
            }
            //el margen en la clave: cambia si el usuario agranda la letra del celular
            .pointerInput(serie, margenIzquierdo) {
                detectTapGestures { toque ->
                    alElegir(serie[indiceCercano(toque.x, size.width.toFloat(), MARGEN.toPx())])
                }
            }
            .pointerInput(serie, margenIzquierdo) {
                detectHorizontalDragGestures { cambio, _ ->
                    cambio.consume()
                    alElegir(serie[indiceCercano(cambio.position.x, size.width.toFloat(), MARGEN.toPx())])
                }
            }
    ) {
        val izquierda = margenIzquierdo
        val derecha = size.width - MARGEN.toPx()
        val arriba = MARGEN.toPx()
        val abajo = size.height - MARGEN.toPx()
        fun x(i: Int) = izquierda + i * (derecha - izquierda) / (serie.size - 1)
        fun y(valor: Int) =
            abajo - (valor - escala.minimo).toFloat() / (escala.maximo - escala.minimo) * (abajo - arriba)

        //lineas guia finas con su valor a la izquierda
        for (valor in escala.minimo..escala.maximo step escala.paso) {
            drawLine(guia, Offset(izquierda, y(valor)), Offset(derecha, y(valor)), strokeWidth = 1.dp.toPx())
            val texto = medidor.measure(valor.toString(), estiloEje)
            drawText(
                texto,
                topLeft = Offset(
                    izquierda - MARGEN.toPx() - texto.size.width,
                    y(valor) - texto.size.height / 2f
                )
            )
        }
        //raya vertical en la medicion elegida
        drawLine(
            textoEje,
            Offset(x(elegidaIndice), arriba),
            Offset(x(elegidaIndice), abajo),
            strokeWidth = 1.dp.toPx()
        )
        val puntosSistolica = serie.indices.map { Offset(x(it), y(serie[it].sistolica)) }
        val puntosDiastolica = serie.indices.map { Offset(x(it), y(serie[it].diastolica)) }
        dibujarLinea(puntosSistolica, sistolica)
        dibujarLinea(puntosDiastolica, diastolica)
        //los puntos van despues de las dos lineas, asi el borde los separa de la otra linea
        dibujarPuntos(puntosSistolica, sistolica, superficie, elegidaIndice)
        dibujarPuntos(puntosDiastolica, diastolica, superficie, elegidaIndice)
    }
}

private fun DrawScope.dibujarLinea(puntos: List<Offset>, color: Color) {
    val linea = Path().apply {
        moveTo(puntos.first().x, puntos.first().y)
        puntos.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(
        linea,
        color,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

//el elegido mas grande, todos con un borde del color de la tarjeta
private fun DrawScope.dibujarPuntos(puntos: List<Offset>, color: Color, superficie: Color, elegido: Int) {
    puntos.forEachIndexed { i, punto ->
        val radio = if (i == elegido) 6.dp.toPx() else 4.dp.toPx()
        drawCircle(superficie, radio + 2.dp.toPx(), punto)
        drawCircle(color, radio, punto)
    }
}
