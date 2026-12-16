package com.example.historialmedico.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

//las tarjetas usan large y los cuadros de los iconos medium
private val FormasApp = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

//se definen todos los colores que usa Material: los que faltan salen lavanda de la plantilla
private val ColoresClaros = lightColorScheme(
    primary = VerdePrincipal,
    onPrimary = Color.White,
    primaryContainer = VerdeSuave,
    onPrimaryContainer = VerdeTexto,
    secondary = VerdeOscuro,
    onSecondary = Color.White,
    secondaryContainer = VerdeSuave,
    onSecondaryContainer = VerdeTexto,
    tertiary = LavandaTexto,
    onTertiary = Color.White,
    tertiaryContainer = LavandaSuave,
    onTertiaryContainer = LavandaTexto,
    error = RojoError,
    onError = Color.White,
    errorContainer = CoralSuave,
    onErrorContainer = CoralTexto,
    background = FondoClaro,
    onBackground = TextoPrincipal,
    surface = SuperficieClara,
    onSurface = TextoPrincipal,
    surfaceVariant = SuperficieGris,
    onSurfaceVariant = TextoSecundario,
    surfaceTint = VerdePrincipal,
    outline = BordeClaro,
    outlineVariant = BordeSuaveClaro,
    surfaceContainerLowest = SuperficieClara,
    surfaceContainerLow = SuperficieClara,
    surfaceContainer = SuperficieClara,
    surfaceContainerHigh = SuperficieClara,
    surfaceContainerHighest = SuperficieGris
)

private val ColoresOscuros = darkColorScheme(
    primary = VerdeClaro,
    onPrimary = VerdeSobreClaro,
    primaryContainer = VerdeProfundo,
    onPrimaryContainer = VerdeTextoClaro,
    secondary = VerdeSecundarioClaro,
    onSecondary = VerdeSobreClaro,
    secondaryContainer = VerdeProfundo,
    onSecondaryContainer = VerdeTextoClaro,
    tertiary = LavandaTextoClaro,
    onTertiary = LavandaProfunda,
    tertiaryContainer = LavandaProfunda,
    onTertiaryContainer = LavandaTextoClaro,
    error = RojoClaro,
    onError = RojoSobreClaro,
    errorContainer = CoralProfundo,
    onErrorContainer = CoralTextoClaro,
    background = FondoOscuro,
    onBackground = TextoClaro,
    surface = SuperficieOscura,
    onSurface = TextoClaro,
    surfaceVariant = SuperficieOscuraMaxima,
    onSurfaceVariant = TextoSecundarioOscuro,
    surfaceTint = VerdeClaro,
    outline = BordeOscuro,
    outlineVariant = BordeSuaveOscuro,
    surfaceContainerLowest = FondoOscuro,
    surfaceContainerLow = SuperficieOscura,
    surfaceContainer = SuperficieOscura,
    surfaceContainerHigh = SuperficieOscuraAlta,
    surfaceContainerHighest = SuperficieOscuraMaxima
)

//fondo suave y el color que va encima, para iconos y avatares
@Immutable
data class Tono(val fondo: Color, val contenido: Color)

//dias del calendario segun las tomas marcadas, el borde de ninguna va sobre la superficie
@Immutable
data class ColoresCalendario(
    val todas: Tono,
    val mayoria: Tono,
    val pocas: Tono,
    val sinDatos: Tono,
    val ninguna: Color
)

//colores que Material no trae: uno por seccion, los del resumen de Hoy, las lineas del grafico de presion y los del calendario
@Immutable
data class ColoresExtra(
    val verde: Tono,
    val lavanda: Tono,
    val ambar: Tono,
    val azul: Tono,
    val rosa: Tono,
    val resumen: Tono,
    val fechaResumen: Color,
    val barraLlena: Color,
    val barraVacia: Color,
    val sistolica: Color,
    val diastolica: Color,
    val calendario: ColoresCalendario
)

private val ExtraClaros = ColoresExtra(
    verde = Tono(VerdeSuave, VerdeTexto),
    lavanda = Tono(LavandaSuave, LavandaTexto),
    ambar = Tono(AmbarSuave, AmbarTexto),
    azul = Tono(AzulSuave, AzulTexto),
    rosa = Tono(RosaSuave, RosaTexto),
    resumen = Tono(VerdePrincipal, Color.White),
    fechaResumen = VerdeSuave,
    barraLlena = Color.White,
    barraVacia = BarraVaciaClara,
    sistolica = SerieAzulClara,
    diastolica = SerieNaranjaClara,
    calendario = ColoresCalendario(
        todas = Tono(VerdePrincipal, Color.White),
        mayoria = Tono(CalendarioMayoria, CalendarioTextoVerde),
        pocas = Tono(CalendarioPocas, CalendarioTextoVerde),
        sinDatos = Tono(SuperficieGris, TextoSecundario),
        ninguna = CalendarioNinguna
    )
)

private val ExtraOscuros = ColoresExtra(
    verde = Tono(VerdeProfundo, VerdeTextoClaro),
    lavanda = Tono(LavandaProfunda, LavandaTextoClaro),
    ambar = Tono(AmbarProfundo, AmbarTextoClaro),
    azul = Tono(AzulProfundo, AzulTextoClaro),
    rosa = Tono(RosaProfundo, RosaTextoClaro),
    resumen = Tono(VerdeResumen, TextoResumen),
    fechaResumen = FechaResumen,
    barraLlena = VerdeClaro,
    barraVacia = BarraVaciaOscura,
    sistolica = SerieAzulOscura,
    diastolica = SerieNaranjaOscura,
    calendario = ColoresCalendario(
        todas = Tono(VerdeClaro, VerdeSobreClaro),
        mayoria = Tono(CalendarioMayoria, CalendarioTextoMayoria),
        pocas = Tono(CalendarioPocasOscuro, TextoResumen),
        sinDatos = Tono(SuperficieOscuraMaxima, TextoSecundarioOscuro),
        ninguna = CalendarioNingunaOscuro
    )
)

private val LocalColoresExtra = staticCompositionLocalOf { ExtraClaros }

//se usa igual que colorScheme, por ejemplo MaterialTheme.coloresExtra.lavanda
val MaterialTheme.coloresExtra: ColoresExtra
    @Composable
    @ReadOnlyComposable
    get() = LocalColoresExtra.current

@Composable
fun HistorialMedicoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalColoresExtra provides if (darkTheme) ExtraOscuros else ExtraClaros) {
        MaterialTheme(
            colorScheme = if (darkTheme) ColoresOscuros else ColoresClaros,
            typography = Typography,
            shapes = FormasApp,
            content = content
        )
    }
}
