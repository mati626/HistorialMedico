package com.example.historialmedico

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

//sobrevive cuando android recrea la pantalla (cambio de tema, de letra o de idioma), asi no vuelve al bloqueo,
//pero se borra si android cierra la app: al volver siempre pide entrar de nuevo
class SesionViewModel : ViewModel() {
    var screen by mutableStateOf(AuthScreen.LOCKED)
    var ultimaSalida: Long? = null
    private var iniciada = false

    //solo la primera vez, al recrear la pantalla se queda donde estaba
    fun iniciar(hayPin: Boolean) {
        if (iniciada) return
        screen = if (hayPin) AuthScreen.LOCKED else AuthScreen.CREATE_PIN
        iniciada = true
    }
}
