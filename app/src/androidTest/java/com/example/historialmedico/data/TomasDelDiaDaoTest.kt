package com.example.historialmedico.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val HOY = "2026-12-16"

@RunWith(AndroidJUnit4::class)
class TomasDelDiaDaoTest {
    private lateinit var db: AppDataBase
    private var pacienteId = 0L

    @Before
    fun crearBaseConPaciente() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDataBase::class.java).build()
        runBlocking {
            val perfilId = db.perfilDao().insert(Perfil(nombre = "Juan Lopez"))
            pacienteId = db.pacienteDao().insert(Paciente(perfilId = perfilId, nombre = "Juan Lopez", relacion = "Yo"))
        }
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    private suspend fun dia() = db.tomasDelDiaDao().getEntre(pacienteId, HOY, HOY).first()

    //tiene que contar lo mismo que muestra Hoy, si no el calendario diria que falto una toma
    @Test
    fun actualizar_cuentaComoHoySinSuspendidos() {
        runBlocking {
            val medicamentos = db.medicamentoDao()
            val enalapril = medicamentos.insertConAlarmas(
                Medicamento(pacienteId = pacienteId, nombre = "Enalapril", dosis = "10 mg"), listOf(480, 1200)
            ).first().medicamentoId!!
            val suspendido = medicamentos.insertConAlarmas(
                Medicamento(pacienteId = pacienteId, nombre = "Metformina", dosis = "850 mg"), listOf(840)
            ).first().medicamentoId!!
            medicamentos.suspender(suspendido, HOY)
            db.controlTomaDao().marcarToma(enalapril, HOY, 480, true)
            //una toma de una hora que ya no tiene recordatorio no cuenta
            db.controlTomaDao().marcarToma(enalapril, HOY, 600, true)

            db.tomasDelDiaDao().actualizar(pacienteId, HOY)

            assertEquals(listOf(TomasDelDia(pacienteId, HOY, esperadas = 2, tomadas = 1)), dia())
        }
    }

    //sin recordatorios no hay nada que cumplir, el dia queda sin datos
    @Test
    fun actualizar_sinRecordatorios_noDejaElDia() {
        runBlocking {
            db.tomasDelDiaDao().guardar(TomasDelDia(pacienteId, HOY, esperadas = 1, tomadas = 0))

            db.tomasDelDiaDao().actualizar(pacienteId, HOY)

            assertTrue(dia().isEmpty())
        }
    }
}
