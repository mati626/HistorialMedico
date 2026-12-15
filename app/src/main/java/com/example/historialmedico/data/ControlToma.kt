package com.example.historialmedico.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "controles_toma",
    foreignKeys = [
        ForeignKey(
            entity = Medicamento::class,
            parentColumns = ["id"],
            childColumns = ["medicamentoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["medicamentoId", "fecha", "hora"], unique = true)]
)
data class ControlToma(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicamentoId: Long,
    val fecha: String,
    val hora: Int,
    val tomado: Boolean,
    //pastillas que desconto al marcarla, para devolver solo esas al desmarcar
    //null en las tomas marcadas antes de la version 10, que no lo guardaban
    val descontadas: Int? = null
)