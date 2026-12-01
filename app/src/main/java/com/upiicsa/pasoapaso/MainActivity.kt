package com.upiicsa.pasoapaso

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

                when {
                    !registroCompletado -> {
                        RegistroScreen(
                            preferenciasSeguras = preferenciasSeguras,
                            databaseKeyProvider = databaseKeyProvider,
                            pinManager = pinManager,
                            onRegistroFinalizado = { passphrase ->
                                sesion.abrir(AppContainer(this@MainActivity, passphrase))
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
                                sesion.abrir(AppContainer(this@MainActivity, passphrase))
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