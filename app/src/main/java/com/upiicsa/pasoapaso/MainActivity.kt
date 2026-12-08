package com.upiicsa.pasoapaso

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.upiicsa.pasoapaso.core.AppContainer
import com.upiicsa.pasoapaso.core.AppDatabase
import com.upiicsa.pasoapaso.core.SesionViewModel
import com.upiicsa.pasoapaso.diario.NotificacionDiscretaWorker
import com.upiicsa.pasoapaso.seguridad.DatabaseKeyProvider
import com.upiicsa.pasoapaso.seguridad.PinManager
import com.upiicsa.pasoapaso.seguridad.PreferenciasSeguras
import com.upiicsa.pasoapaso.seguridad.ui.BloqueoScreen
import com.upiicsa.pasoapaso.seguridad.ui.RegistroScreen
import com.upiicsa.pasoapaso.principal.MainScreen
import com.upiicsa.pasoapaso.ui.theme.PasoAPasoTheme

class MainActivity : FragmentActivity() {

    private lateinit var preferenciasSeguras: PreferenciasSeguras
    private lateinit var databaseKeyProvider: DatabaseKeyProvider
    private lateinit var pinManager: PinManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Bloquea capturas de pantalla y oculta contenido en aplicaciones recientes (HU-02)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        preferenciasSeguras = PreferenciasSeguras(this)
        databaseKeyProvider = DatabaseKeyProvider(preferenciasSeguras)
        // Única puerta al código de 4 a 6 dígitos: cuenta intentos, aplica el retardo
        // progresivo y mantiene PBKDF2 fuera del hilo principal (PS-02, PS-03)
        pinManager = PinManager(preferenciasSeguras, databaseKeyProvider)
        NotificacionDiscretaWorker.programar(this)

        enableEdgeToEdge()
        setContent {
            PasoAPasoTheme {
                // La sesión vive en un ViewModel, no en un remember: así sobrevive a
                // girar el teléfono, que antes devolvía al usuario a la pantalla de código
                val sesion: SesionViewModel = viewModel()

                // Este sí puede ir en remember: se relee de las preferencias cifradas,
                // que persisten, así que la rotación lo recupera con el valor correcto
                var registroCompletado by remember {
                    mutableStateOf(preferenciasSeguras.registroCompletado)
                }

                // HU-06. El recordatorio discreto estaba muerto en silencio en Android 13
                // y posteriores: el worker comprobaba el permiso POST_NOTIFICATIONS y se
                // salía sin hacer nada si no estaba concedido, pero nadie lo pedía nunca.
                //
                // Se pide después de desbloquear, no al abrir por primera vez: pedir
                // permisos antes de que la persona sepa qué es la app es la forma más
                // rápida de que diga que no. Si lo niega, la app sigue igual; el
                // recordatorio es opcional y el worker ya sabe salirse sin romperse.
                val pedirNotificaciones = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { /* concedido o no, no cambia nada más */ }

                LaunchedEffect(sesion.appContainer) {
                    val faltaPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED

                    if (sesion.appContainer != null && faltaPermiso) {
                        pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                when {
                    !registroCompletado -> {
                        RegistroScreen(
                            preferenciasSeguras = preferenciasSeguras,
                            databaseKeyProvider = databaseKeyProvider,
                            pinManager = pinManager,
                            onRegistroFinalizado = { passphrase ->
                                sesion.abrir(AppContainer(this@MainActivity, passphrase, databaseKeyProvider))
                                registroCompletado = true
                            }
                        )
                    }

                    sesion.appContainer == null -> {
                        BloqueoScreen(
                            preferenciasSeguras = preferenciasSeguras,
                            databaseKeyProvider = databaseKeyProvider,
                            pinManager = pinManager,
                            onDesbloqueado = { passphrase ->
                                sesion.abrir(AppContainer(this@MainActivity, passphrase, databaseKeyProvider))
                            }
                        )
                    }

                    else -> {
                        MainScreen(
                            appContainer = sesion.appContainer!!,
                            onCerrarSesion = {
                                databaseKeyProvider.cerrarSesion()
                                AppDatabase.cerrarInstancia()
                                sesion.cerrar()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            databaseKeyProvider.cerrarSesion()
            AppDatabase.cerrarInstancia()
        }
    }
}