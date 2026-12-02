package com.upiicsa.pasoapaso.asistente

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.upiicsa.pasoapaso.seguridad.PreferenciasSeguras
import com.upiicsa.pasoapaso.seguridad.Tratamiento

class AsistenteViewModel(
    private val preferenciasSeguras: PreferenciasSeguras,
    private val motorChat: MotorChatAsistente
) : ViewModel() {

    val mensajes = mutableStateListOf<MensajeChat>()

    var textoEntrada by mutableStateOf("")
        private set

    var mostrarBannerCrisis by mutableStateOf(false)
        private set

    init {
        motorChat.reiniciarConversacion()
        val saludo = when (preferenciasSeguras.tratamiento) {
            Tratamiento.MASCULINO -> "Hola, estoy aquí para acompañarte. ¿Cómo te sientes hoy?"
            Tratamiento.FEMENINO -> "Hola, estoy aquí para acompañarte. ¿Cómo te sientes hoy?"
            Tratamiento.NEUTRO -> "Hola, este es tu espacio seguro. ¿Cómo te sientes en este momento?"
        }
        mensajes.add(
            MensajeChat(
                texto = saludo,
                autor = AutorMensaje.ASISTENTE
            )
        )
    }

    fun onTextoChange(nuevoTexto: String) {
        textoEntrada = nuevoTexto
    }

    fun enviarMensaje(textoDirecto: String? = null) {
        val contenido = (textoDirecto ?: textoEntrada).trim()
        if (contenido.isEmpty()) return

        mensajes.add(
            MensajeChat(
                texto = contenido,
                autor = AutorMensaje.USUARIO
            )
        )

        if (textoDirecto == null) {
            textoEntrada = ""
        }

        val respuesta = motorChat.procesarMensaje(
            mensajeUsuario = contenido,
            tratamiento = preferenciasSeguras.tratamiento
        )

        if (respuesta.esAlertaCrisis || respuesta.sugerirRedAyuda) {
            mostrarBannerCrisis = true
        }

        mensajes.add(
            MensajeChat(
                texto = respuesta.texto,
                autor = AutorMensaje.ASISTENTE,
                esAlertaCrisis = respuesta.esAlertaCrisis
            )
        )
    }

    fun ocultarBannerCrisis() {
        mostrarBannerCrisis = false
    }

    companion object {
        fun factory(
            preferenciasSeguras: PreferenciasSeguras,
            motorChat: MotorChatAsistente
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AsistenteViewModel(preferenciasSeguras, motorChat) as T
            }
        }
    }
}