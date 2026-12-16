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

@RunWith(AndroidJUnit4::class)
class VacunaDaoTest {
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

    private fun influenza() = Vacuna(
        pacienteId = pacienteId,
        nombre = "Influenza",
        dosis = DosisVacuna.ANUAL,
        fecha = "2026-04-10",
        proximaDosis = "2027-04-10"
    )

    //si el id no sale en getIdsByPaciente, al borrar el paciente su aviso seguiria programado en el sistema
    @Test
    fun eliminarPaciente_borraLaVacunaYSuAviso() {
        runBlocking {
            val alarma = db.vacunaDao().insertConRecordatorio(influenza(), 1_000L)!!
            assertEquals(listOf(alarma.id), db.alarmaDao().getIdsByPaciente(pacienteId))

            db.pacienteDao().delete(db.pacienteDao().getById(pacienteId)!!)

            assertTrue(db.vacunaDao().getByPaciente(pacienteId).first().isEmpty())
            assertTrue(db.alarmaDao().getTodosLosIds().isEmpty())
        }
    }

    //al cambiar el aviso queda uno solo, el nuevo
    @Test
    fun updateConRecordatorio_reemplazaElAvisoAnterior() {
        runBlocking {
            val dao = db.vacunaDao()
            val anterior = dao.insertConRecordatorio(influenza(), 1_000L)!!
            val vacuna = dao.getByPaciente(pacienteId).first().single()

            val nueva = dao.updateConRecordatorio(vacuna.copy(proximaDosis = "2027-05-01"), anterior, 2_000L)

            val alarmas = db.alarmaDao().getDeVacunas(pacienteId).first()
            assertEquals(listOf(nueva?.id), alarmas.map { it.id })
            assertEquals(2_000L, alarmas.single().fechaHoraMillis)
            assertEquals("2027-05-01", dao.getById(vacuna.id)?.proximaDosis)
        }
    }
}
