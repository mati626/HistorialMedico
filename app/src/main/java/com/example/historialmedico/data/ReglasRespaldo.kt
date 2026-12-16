package com.example.historialmedico.data

//la contraseña del respaldo es propia y no el PIN: el PIN tiene pocos numeros y se adivina rapido
object ReglasRespaldo {
    const val MINIMO = 8
    const val MAXIMO = 64

    //sin quitar espacios: la contraseña se usa tal como se escribio
    fun validarNueva(contrasena: String, repetida: String): String? = when {
        contrasena.isEmpty() -> "Escriba una contraseña para el respaldo"
        contrasena.isBlank() -> "La contraseña no puede ser solo espacios"
        contrasena.length < MINIMO -> "La contraseña debe tener al menos $MINIMO caracteres"
        contrasena.length > MAXIMO -> "La contraseña puede tener hasta $MAXIMO caracteres"
        contrasena != repetida -> "Las contraseñas no coinciden"
        else -> null
    }

    //solo la fecha, el nombre de un paciente no debe quedar a la vista en una carpeta compartida
    fun nombreArchivo(hoy: String): String = "historial-medico-$hoy.respaldo"
}
