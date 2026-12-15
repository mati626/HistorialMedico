package com.example.historialmedico.util

import java.text.Collator
import java.util.Locale

object OrdenAlfabetico {
    private val ESPANOL = Locale.forLanguageTag("es-CL")

    //SQLite y sortedBy comparan codigos: "ana" y "Ángela" quedaban despues de "Zoe"
    //Collator ordena como un diccionario en español, con la ñ despues de la n
    fun <T> ordenar(lista: List<T>, nombre: (T) -> String): List<T> {
        val collator = Collator.getInstance(ESPANOL)
        return lista.sortedWith(compareBy(collator, nombre))
    }
}
