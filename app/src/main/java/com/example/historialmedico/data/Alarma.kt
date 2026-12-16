package com.example.historialmedico.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "alarmas",
    foreignKeys = [
        ForeignKey(
            entity = Medicamento::class,
            parentColumns = ["id"],
            childColumns = ["medicamentoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HoraMedica::class,
            parentColumns = ["id"],
            childColumns = ["horaMedicaId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Vacuna::class,
            parentColumns = ["id"],
            childColumns = ["vacunaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("medicamentoId"), Index("horaMedicaId"), Index("vacunaId")]
)
data class Alarma(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicamentoId: Long? = null,
    val horaMedicaId: Long? = null,
    val hora: Int? = null,
    val fechaHoraMillis: Long? = null,
    val activo: Boolean = true,
    //aviso de la proxima dosis de una vacuna
    val vacunaId: Long? = null
){
    init {
        require(listOfNotNull(medicamentoId, horaMedicaId, vacunaId).size == 1){
            "Una alarma pertenece a un medicamento, a una hora medica o a una vacuna, solo a uno"
        }
        if(medicamentoId!=null){
            require(hora!=null&&hora in 0..1439 && fechaHoraMillis==null){
                "Una alarma de medicamento necesita hora (0 a 1439) y no lleva fechaHoraMillis"
            }
        }else{
            require(fechaHoraMillis!=null&&hora==null){
                "Una alarma de hora medica o de vacuna necesita fechaHoraMillis y no lleva hora"
            }
        }
    }
}
