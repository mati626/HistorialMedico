package com.example.historialmedico

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.historialmedico.data.AppDataBase
import com.example.historialmedico.security.PinManager
import com.example.historialmedico.util.BorrarTodo
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//sobrevive cuando android recrea la pantalla (cambio de tema, de letra o de idioma), asi no vuelve al bloqueo,
//pero se borra si android cierra la app: al volver siempre pide entrar de nuevo
class SesionViewModel : ViewModel() {
    var screen by mutableStateOf(AuthScreen.LOCKED)
    var ultimaSalida: Long? = null
    var borrando by mutableStateOf(false)
        private set
    private var iniciada = false

    //solo la primera vez, al recrear la pantalla se queda donde estaba
    fun iniciar(hayPin: Boolean) {
        if (iniciada) return
        screen = if (hayPin) AuthScreen.LOCKED else AuthScreen.CREATE_PIN
        iniciada = true
    }

    //aqui y no en la pantalla: si android la recrea a la mitad, el borrado sigue y termina en crear PIN
    //context de la aplicacion, el de la pantalla no se puede guardar aqui
    fun borrarTodo(appContext: Context, database: AppDataBase, pinManager: PinManager) {
        if (borrando) return
        borrando = true
        viewModelScope.launch {
            withContext(NonCancellable) { BorrarTodo.borrar(appContext, database, pinManager) }
            screen = AuthScreen.CREATE_PIN
            borrando = false
        }
    }
}
