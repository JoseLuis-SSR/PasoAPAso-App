package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.seguridad.Tratamiento

enum class AutorMensaje {
    USUARIO,
    ASISTENTE
}

data class MensajeChat(
    val id: Long = System.nanoTime(),
    val texto: String,
    val autor: AutorMensaje,
    val esAlertaCrisis: Boolean = false
)

data class RespuestaMotorChat(
    val texto: String,
    val esAlertaCrisis: Boolean = false,
    val sugerirRedAyuda: Boolean = false
)

fun interface MotorChatAsistente {
    fun procesarMensaje(mensajeUsuario: String, tratamiento: Tratamiento): RespuestaMotorChat

    /** Reinicia el estado de la conversación (turnos). Por omisión no hace nada. */
    fun reiniciarConversacion() {}
}