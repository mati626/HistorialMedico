package com.example.historialmedico

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.lifecycleScope
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.data.AppDataBase
import com.example.historialmedico.export.PdfExporter
import com.example.historialmedico.security.BiometricAuthManager
import com.example.historialmedico.security.PinManager
import com.example.historialmedico.security.ReglasBloqueo
import com.example.historialmedico.security.SalidaInterna
import com.example.historialmedico.ui.auth.BorrandoDatosScreen
import com.example.historialmedico.ui.auth.CreatePinScreen
import com.example.historialmedico.ui.auth.EmergenciaScreen
import com.example.historialmedico.ui.auth.LockScreen
import com.example.historialmedico.ui.auth.PinEntryScreen
import com.example.historialmedico.ui.historial.PacientesScreen
import com.example.historialmedico.ui.theme.HistorialMedicoTheme
import com.example.historialmedico.util.Documentos
import com.example.historialmedico.util.Fechas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AuthScreen { CREATE_PIN, LOCKED, ENTER_PIN, EMERGENCIA, AUTHENTICATED }
class MainActivity : FragmentActivity() {

    private lateinit var biometricAuthManager: BiometricAuthManager
    private lateinit var pinManager: PinManager
    private lateinit var database: AppDataBase
    private val sesion: SesionViewModel by viewModels()

    //vacio a proposito: si lo niega, AvisoRecordatorios lo avisa donde hay recordatorios y abre los ajustes
    private val permisoNotificacionesLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        //Recientes no guarda una imagen con datos de salud, FLAG_SECURE impediria tomar capturas
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(false)
        biometricAuthManager = BiometricAuthManager(this)
        pinManager = PinManager(this)
        database = AppDataBase.getInstance(this)
        sesion.iniciar(pinManager.hasPinSet())
        lifecycleScope.launch(Dispatchers.IO) {
            AlarmScheduler.reprogramarFaltantes(applicationContext)
            PdfExporter.borrarTemporales(applicationContext)
            //el dia queda en el calendario aunque no se abra cada paciente
            database.tomasDelDiaDao().actualizarTodos(Fechas.hoyIso())
            //solo al abrir de cero: si android recrea la pantalla, un formulario puede volver con un escaneo sin guardar
            if (savedInstanceState == null) {
                Documentos.borrarHuerfanos(applicationContext, database.pacienteDao().getDocumentosEnUso())
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            HistorialMedicoTheme {
                var screen by sesion::screen
                var errorMessage by remember { mutableStateOf<String?>(null) }
                var verificando by remember { mutableStateOf(false) }
                var esperaPin by remember { mutableLongStateOf(pinManager.esperaRestante()) }
                //la tarjeta de emergencia del bloqueo aparece solo si algun paciente esta activado
                val hayEmergencia by remember { database.pacienteDao().hayEmergencia() }
                    .collectAsState(initial = false)
                //se relanza cada vez que cambia esperaPin: baja el contador hasta llegar a 0
                LaunchedEffect(esperaPin) {
                    if (esperaPin > 0L) {
                        delay(1_000)
                        esperaPin = pinManager.esperaRestante()
                    }
                }
                //desde ingresar PIN y desde emergencia, atras vuelve al bloqueo
                BackHandler(enabled = screen == AuthScreen.ENTER_PIN || screen == AuthScreen.EMERGENCIA) {
                    screen = AuthScreen.LOCKED
                    errorMessage = null
                }

                //elapsedRealtime sigue contando con la pantalla apagada y no cambia si se ajusta la hora
                LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                    sesion.ultimaSalida = SystemClock.elapsedRealtime()
                }

                LifecycleEventEffect(Lifecycle.Event.ON_START) {
                    val salida = sesion.ultimaSalida
                    if (screen == AuthScreen.AUTHENTICATED && salida != null && ReglasBloqueo.debeBloquear(
                            SystemClock.elapsedRealtime() - salida, SalidaInterna.activa
                        )
                    ) {
                        screen = AuthScreen.LOCKED
                    }
                }
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    SalidaInterna.limpiar()
                }

                //mientras borra, atras no cierra la app a la mitad
                BackHandler(enabled = sesion.borrando) {}

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (sesion.borrando) {
                        BorrandoDatosScreen(modifier = Modifier.padding(innerPadding))
                    } else {
                        when (screen) {
                            //sin innerPadding: la barra inferior del paciente pone su propio relleno y debe llegar hasta el borde
                            AuthScreen.AUTHENTICATED -> PacientesScreen(
                                perfilDao = database.perfilDao(),
                                pacienteDao = database.pacienteDao(),
                                medicamentoDao = database.medicamentoDao(),
                                horaMedicaDao = database.horaMedicaDao(),
                                examenDao = database.examenDao(),
                                alarmaDao = database.alarmaDao(),
                                presionArterialDao = database.presionArterialDao(),
                                controlTomaDao = database.controlTomaDao(),
                                vacunaDao = database.vacunaDao(),
                                tomasDelDiaDao = database.tomasDelDiaDao(),
                                pinManager = pinManager,
                                onBorrarTodo = { sesion.borrarTodo(applicationContext, database, pinManager) },
                            )

                            AuthScreen.LOCKED -> LockScreen(
                                modifier = Modifier.padding(innerPadding),
                                errorMessage = errorMessage,
                                showBiometricOption = biometricAuthManager.canAuthenticate(),
                                onUnlockClick = {
                                    biometricAuthManager.authenticate(
                                        title = "Historial Médico",
                                        subtitle = "Use su huella para entrar",
                                        negativeButtonText = "Cancelar",
                                        onSuccess = {
                                            screen = AuthScreen.AUTHENTICATED
                                            errorMessage = null
                                            pinManager.reiniciarIntentos()
                                            esperaPin = 0L
                                        },
                                        onError = { codigo, errString ->
                                            errorMessage = when (codigo) {
                                                //cancelar o tocar fuera de la ventana no es un error
                                                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                                                BiometricPrompt.ERROR_USER_CANCELED -> null
                                                //el sistema corto la huella, ejemplo: error 5 del Samsung
                                                BiometricPrompt.ERROR_CANCELED -> "No se pudo usar la huella. Intente de nuevo o use su PIN"
                                                else -> errString.toString()
                                            }
                                        },
                                        onFailed = {
                                            errorMessage =
                                                "No se reconoció la huella. Intente de nuevo"
                                        }
                                    )
                                },
                                onUsePinClick = {
                                    screen = AuthScreen.ENTER_PIN
                                    errorMessage = null
                                    //los fallos al cambiar el PIN o al borrar los datos tambien cuentan
                                    esperaPin = pinManager.esperaRestante()
                                },
                                mostrarEmergencia = hayEmergencia,
                                onEmergenciaClick = {
                                    screen = AuthScreen.EMERGENCIA
                                    errorMessage = null
                                }
                            )

                            //sin PIN a proposito: solo muestra los pacientes que el dueño activo en su ficha
                            AuthScreen.EMERGENCIA -> EmergenciaScreen(
                                pacienteDao = database.pacienteDao(),
                                onVolver = { screen = AuthScreen.LOCKED },
                                modifier = Modifier.padding(innerPadding)
                            )

                            AuthScreen.CREATE_PIN -> CreatePinScreen(
                                modifier = Modifier.padding(innerPadding),
                                onPinCreated = { pin ->
                                    lifecycleScope.launch {
                                        withContext(Dispatchers.Default) {
                                            pinManager.setPin(pin)
                                        }
                                        screen = AuthScreen.LOCKED
                                    }
                                }
                            )

                            AuthScreen.ENTER_PIN -> PinEntryScreen(
                                modifier = Modifier.padding(innerPadding),
                                errorMessage = errorMessage,
                                esperaMs = esperaPin,
                                verificando = verificando,
                                onPinEntered = { pin ->
                                    verificando = true
                                    lifecycleScope.launch {
                                        //el hash tarda a proposito: fuera del hilo principal para no congelar la pantalla
                                        val correcto = withContext(Dispatchers.Default) {
                                            pinManager.intentarPin(pin)
                                        }

                                        verificando = false
                                        if (correcto) {
                                            screen = AuthScreen.AUTHENTICATED
                                            errorMessage = null
                                        } else {
                                            esperaPin = pinManager.esperaRestante()
                                            errorMessage = "PIN incorrecto"
                                        }
                                    }
                                },
                                onBack = {
                                    screen = AuthScreen.LOCKED
                                    errorMessage = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}