package com.example.historialmedico.data

import androidx.room.Entity
import androidx.room.ForeignKey

//cuantas tomas tocaban y cuantas se marcaron un dia, para el calendario
//se guarda cada dia porque despues los recordatorios cambian y ya no se podria saber
@Entity(
    tableName = "tomas_del_dia",
    primaryKeys = ["pacienteId", "fecha"],
    foreignKeys = [
        ForeignKey(
            entity = Paciente::class,
            parentColumns = ["id"],
            childColumns = ["pacienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TomasDelDia(
    val pacienteId: Long,
    //"2026-12-16"
    val fecha: String,
    val esperadas: Int,
    val tomadas: Int
)
