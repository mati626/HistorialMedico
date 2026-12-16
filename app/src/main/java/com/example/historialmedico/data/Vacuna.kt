package com.example.historialmedico.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vacunas",
    foreignKeys = [
        ForeignKey(
            entity = Paciente::class,
            parentColumns = ["id"],
            childColumns = ["pacienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("pacienteId")]
)
data class Vacuna(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pacienteId: Long,
    val nombre: String,
    val dosis: DosisVacuna,
    //fecha "2026-12-15" en que se puso, solo se registran vacunas ya puestas
    val fecha: String,
    val lugar: String? = null,
    //fecha de la dosis que sigue, null si no hay otra
    val proximaDosis: String? = null
)
