package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.asistente.PersonalidadAsistente.Tema
import com.upiicsa.pasoapaso.seguridad.CrisisFilter
import com.upiicsa.pasoapaso.seguridad.Tratamiento

/**
 * Motor conversacional local (HU-07, CU-05).
 *
 * Decide QUÉ tema trae la persona y en QUÉ punto va la conversación; el contenido de las
 * respuestas vive en PersonalidadAsistente. Corre entero en el teléfono, sin red y sin
 * llamar a ningún servicio externo: lo que la persona escribe aquí no sale del aparato.
 *
 * Tres decisiones que lo separan de un árbol de palabras clave común:
 *
 *  1. **Normaliza antes de comparar.** Reutiliza CrisisFilter, así que "ansiedád",
 *     "ANSIEDAD" y "ansiedad," caen en el mismo lugar, y las frases se buscan como
 *     palabras completas: "sola" ya no se activa dentro de "solamente".
 *
 *  2. **Clasifica por puntaje, no por la primera coincidencia.** Un mensaje como
 *     "reprobé y me dieron ganas de tomar" menciona escuela y consumo; gana el que suma
 *     más peso, y en empate el que está más arriba en el enum Tema, donde el consumo va
 *     primero por ser la razón de ser de la app.
 *
 *  3. **Avanza por etapas.** Cada vez que la persona vuelve al mismo tema en la misma
 *     conversación, sube de etapa: primero pregunta, después profundiza, después ofrece
 *     algo concreto. Es lo que evita la queja de "siempre contesta lo mismo": un motor
 *     que solo rota sinónimos se siente repetitivo porque la plática no avanza.
 *
 * El riesgo suicida no se atiende aquí: ContencionChatEngine lo intercepta con CrisisFilter
 * antes de que este motor vea el mensaje.
 */
class MotorChatLocal : MotorChatAsistente {

    private var ultimoTema: Tema = Tema.GENERAL
    private val vecesPorTema = mutableMapOf<Tema, Int>()

    override fun procesarMensaje(
        mensajeUsuario: String,
        tratamiento: Tratamiento
    ): RespuestaMotorChat {
        val tema = clasificar(mensajeUsuario)
        val etapa = (vecesPorTema[tema] ?: 0) + 1
        vecesPorTema[tema] = etapa
        ultimoTema = tema

        val eco = PersonalidadAsistente.ECO[tema]
            ?: PersonalidadAsistente.ECO[Tema.GENERAL]
            ?: "lo que me cuentas"

        val respuesta = PersonalidadAsistente.responder(tema, etapa, tratamiento, eco)
        return RespuestaMotorChat(
            texto = respuesta.texto,
            sugerirRedAyuda = respuesta.sugerirRedAyuda
        )
    }

    override fun reiniciarConversacion() {
        ultimoTema = Tema.GENERAL
        vecesPorTema.clear()
    }

    /** Expuesto para las pruebas: permite comprobar la clasificación sin leer el texto. */
    fun clasificar(mensaje: String): Tema {
        val texto = " " + CrisisFilter.normalizarManteniendoPalabras(mensaje) + " "

        val puntajes = mutableMapOf<Tema, Int>()
        for (tema in Tema.entries) {
            val claves = PersonalidadAsistente.CLAVES[tema] ?: continue
            var puntaje = 0
            for (clave in claves) {
                if (texto.contains(" ${clave.frase} ")) puntaje += clave.peso
            }
            if (puntaje > 0) puntajes[tema] = puntaje
        }

        // El consumo gana aunque sume menos puntos. "Reprobe el examen y me dieron ganas de
        // tomar" menciona mas la escuela, pero lo que hay que atender es el antojo: esta app
        // existe por eso. Sin esta regla el motor contestaria sobre la tarea.
        TEMAS_DE_CONSUMO.firstOrNull { puntajes.containsKey(it) }?.let { return it }

        // Para el resto gana el puntaje mas alto, y en empate el tema declarado antes en
        // el enum, que esta ordenado por prioridad.
        var mejorTema: Tema? = null
        var mejorPuntaje = 0
        for (tema in Tema.entries) {
            val puntaje = puntajes[tema] ?: continue
            if (puntaje > mejorPuntaje) {
                mejorPuntaje = puntaje
                mejorTema = tema
            }
        }

        if (mejorTema != null) return mejorTema

        // Nada coincidió. Si la persona viene de un tema y acaba de contestar algo corto
        // ("sí", "no sé", "más o menos"), se mantiene el hilo en vez de caer en genérico:
        // esas respuestas cortas son la continuación de la pregunta anterior.
        val palabras = texto.trim().split(" ").filter { it.isNotBlank() }
        return if (ultimoTema != Tema.GENERAL && palabras.size <= PALABRAS_RESPUESTA_CORTA) {
            ultimoTema
        } else {
            Tema.GENERAL
        }
    }

    companion object {
        /** Hasta cuántas palabras se considera que un mensaje contesta a lo anterior. */
        private const val PALABRAS_RESPUESTA_CORTA = 4

        /**
         * Temas que ganan en cuanto aparecen, sin importar el puntaje de los demás.
         * El orden entre ellos sí cuenta: una recaída ya ocurrida y un antojo en curso
         * pueden venir en el mismo mensaje, y se atiende primero el antojo porque es el
         * que todavía se puede acompañar en tiempo real.
         */
        private val TEMAS_DE_CONSUMO = listOf(Tema.ANTOJO, Tema.RECAIDA)
    }
}