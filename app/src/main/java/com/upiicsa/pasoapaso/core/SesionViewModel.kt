package com.upiicsa.pasoapaso.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/**
 * Sostiene la sesión abierta mientras la app está viva (HU-02).
 *
 * Antes el AppContainer vivía en un `remember` de Compose, y ese estado muere cuando
 * Android destruye y vuelve a crear la Activity, que es justo lo que pasa al girar el
 * teléfono. Resultado: girar la pantalla regresaba al usuario a escribir su código
 * aunque ya hubiera entrado.
 *
 * Un ViewModel sobrevive a los cambios de configuración y muere con el proceso, que es
 * exactamente la vida que debe tener una sesión desbloqueada: aguanta una rotación,
 * pero no sobrevive a que el sistema mate la app ni a cerrarla a propósito. Guardarla
 * en algo más duradero sería guardar la llave de la base fuera de memoria, y eso no.
 */
class SesionViewModel : ViewModel() {

    var appContainer by mutableStateOf<AppContainer?>(null)
        private set

    fun abrir(container: AppContainer) {
        appContainer = container
    }

    fun cerrar() {
        appContainer = null
    }

    override fun onCleared() {
        super.onCleared()
        appContainer = null
    }
}