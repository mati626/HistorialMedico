package com.example.historialmedico.util

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.historialmedico.data.AppDataBase
import com.example.historialmedico.data.Medicamento
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.Perfil
import com.example.historialmedico.security.PinManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

//borra los documentos y el PIN reales de la app, igual que las otras pruebas: solo en el emulador
@RunWith(AndroidJUnit4::class)
class BorrarTodoTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: AppDataBase
    private lateinit var pinManager: PinManager

    @Before
    fun crearBaseYPin() {
        db = Room.inMemoryDatabaseBuilder(context, AppDataBase::class.java).build()
        context.deleteSharedPreferences("auth_prefs")
        pinManager = PinManager(context)
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    //si queda algo, los datos de salud siguen en el telefono aunque el usuario crea que los borro
    @Test
    fun borrar_noQuedanDatosNiDocumentosNiPin() {
        runBlocking {
            pinManager.setPin("1234")
            val perfilId = db.perfilDao().insert(Perfil(nombre = "Juan Lopez"))
            val pacienteId = db.pacienteDao().insert(Paciente(perfilId = perfilId, nombre = "Juan Lopez", relacion = "Yo"))
            val medicamento = Medicamento(pacienteId = pacienteId, nombre = "Enalapril Maleato", dosis = "10 mg")
            db.medicamentoDao().insertConAlarmas(medicamento, listOf(480))
            val carpeta = File(context.filesDir, "documentos").apply { mkdirs() }
            val receta = File(carpeta, "receta.jpg").apply { writeText("receta") }

            BorrarTodo.borrar(context, db, pinManager)

            assertNull(db.perfilDao().getPerfil().first())
            assertTrue(db.pacienteDao().getByPerfil(perfilId).first().isEmpty())
            assertTrue(db.alarmaDao().getTodosLosIds().isEmpty())
            assertFalse(receta.exists())
            assertFalse(pinManager.hasPinSet())
        }
    }
}
