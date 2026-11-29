package com.upiicsa.pasoapaso.core

import android.content.Context
import com.upiicsa.pasoapaso.asistente.MotorChatAsistente
import com.upiicsa.pasoapaso.asistente.RespuestaMotorChat
import com.upiicsa.pasoapaso.ayuda.AyudaRepository
import com.upiicsa.pasoapaso.diario.DiarioRepository
import com.upiicsa.pasoapaso.diario.PatronesAnalyzer
import com.upiicsa.pasoapaso.emergencia.ContactoRepository
import com.upiicsa.pasoapaso.seguridad.PreferenciasSeguras

class AppContainer(
    context: Context,
    passphrase: ByteArray
) {
    private val appContext = context.applicationContext

    val preferenciasSeguras: PreferenciasSeguras = PreferenciasSeguras(appContext)

    val database: AppDatabase = AppDatabase.obtenerInstancia(
        context = appContext,
        passphraseBytes = passphrase
    )

    val diarioRepository: DiarioRepository = DiarioRepository(database.notaDao())
    val contactoRepository: ContactoRepository = ContactoRepository(database.contactoDao())
    val ayudaRepository: AyudaRepository = AyudaRepository(database.lineaAyudaDao())
    val patronesAnalyzer: PatronesAnalyzer = PatronesAnalyzer(database.notaDao())

    // TODO: Reemplazar cuerpo por ContencionChatEngine de Carlos al hacer merge
    val motorChatAsistente: MotorChatAsistente = MotorChatAsistente { mensaje, _ ->
        val textoMin = mensaje.lowercase()
        val hayRiesgo = listOf("suicid", "matarme", "no quiero vivir", "hacerme daño")
            .any { textoMin.contains(it) }

        if (hayRiesgo) {
            RespuestaMotorChat(
                texto = "Tu bienestar es lo más importante. Por favor acude a tu red de apoyo o llama de inmediato a la Línea de la Vida (800 911 2000).",
                esAlertaCrisis = true,
                sugerirRedAyuda = true
            )
        } else {
            RespuestaMotorChat(
                texto = "Te escucho. Vamos paso a paso: inhala profundo 4 segundos, sostén 4 y exhala despacio. ¿Qué es lo que más pesa ahorita?"
            )
        }
    }
}