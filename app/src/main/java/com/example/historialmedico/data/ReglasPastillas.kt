package com.example.historialmedico.data

object ReglasPastillas {
    const val CANTIDAD_MAXIMA = 999
    const val UNIDADES_MAXIMAS = 10
    const val DIAS_AVISO = 5

    //division entera: un dia que no alcanza completo no se cuenta
    fun diasRestantes(cantidad: Int, unidadesPorToma: Int, tomasPorDia: Int): Int? {
        val porDia = unidadesPorToma * tomasPorDia
        return if (porDia <= 0) null else cantidad / porDia
    }

    fun quedanPocas(dias: Int?): Boolean = dias != null && dias <= DIAS_AVISO

    //sin conteo no se descuenta nada, y nunca mas de las que quedan
    fun aDescontar(cantidad: Int?, unidadesPorToma: Int): Int =
        if (cantidad == null) 0 else minOf(cantidad, unidadesPorToma)

    //una toma marcada antes de guardar lo descontado devuelve una toma completa, como antes
    fun aDevolver(descontadas: Int?, unidadesPorToma: Int): Int = descontadas ?: unidadesPorToma

    //actual=pastillas que ya tiene, para no pasarse del maximo al reponer
    fun validarCantidad(cantidad: Int?, actual: Int = 0): String? = when {
        cantidad == null -> "Ingrese la cantidad de pastillas"
        cantidad !in 1..CANTIDAD_MAXIMA -> "La cantidad debe estar entre 1 y $CANTIDAD_MAXIMA"
        actual + cantidad > CANTIDAD_MAXIMA -> "No puede tener más de $CANTIDAD_MAXIMA pastillas"
        else -> null
    }

    fun validarUnidadesPorToma(unidades: Int?): String? = when {
        unidades == null -> "Ingrese cuántas pastillas toma cada vez"
        unidades !in 1..UNIDADES_MAXIMAS -> "Las pastillas por toma deben estar entre 1 y $UNIDADES_MAXIMAS"
        else -> null
    }

    fun textoRestantes(cantidad: Int, dias: Int?): String = "Pastillas: ${textoCantidad(cantidad, dias)}"

    //sin la palabra pastillas, para el detalle que ya la tiene como titulo
    fun textoCantidad(cantidad: Int, dias: Int?): String = when {
        cantidad == 0 -> "0 (se acabaron)"
        dias == null -> "$cantidad"
        dias == 0 -> "$cantidad (no alcanzan para un día)"
        dias == 1 -> "$cantidad (alcanzan para 1 día)"
        else -> "$cantidad (alcanzan para $dias días)"
    }
}