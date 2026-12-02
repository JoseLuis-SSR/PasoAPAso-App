package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.seguridad.CrisisFilter
import com.upiicsa.pasoapaso.seguridad.Tratamiento

/**
 * Capa de contención del asistente (HU-07, CU-05, PR-06 a PR-10).
 *
 * No reemplaza al motor temático: lo envuelve. El motor de [motorTematico] se encarga de
 * conversar (escuela, pareja, ansiedad, presión social…) y esta clase se encarga de las
 * tres cosas que no se pueden delegar a un árbol de palabras clave:
 *
 *  1. **Crisis primero.** Antes de clasificar cualquier tema se consulta [CrisisFilter],
 *     que normaliza acentos, mayúsculas y caracteres intercalados ("s.u.i.c.i.d.i.o").
 *     Si detecta riesgo, el motor temático no se consulta siquiera: hay una sola respuesta
 *     posible y es la ruta de ayuda.
 *  2. **Límite de turnos.** Un motor de reglas no puede sostener una conversación
 *     indefinida sobre algo grave. Al llegar a [LIMITE_DE_TURNOS] se entrega una vez el
 *     mensaje de derivación y después se sigue acompañando con normalidad.
 *  3. **No comprensión explícita.** Si el mensaje no es inteligible se dice, en lugar de
 *     devolver una pregunta genérica que finja comprensión.
 *
 * El estado (turno y derivación entregada) vive en la instancia, así que
 * [reiniciarConversacion] se llama al abrir una conversación nueva.
 */
class ContencionChatEngine(
    private val motorTematico: MotorChatAsistente,
    private val limiteDeTurnos: Int = LIMITE_DE_TURNOS
) : MotorChatAsistente {

    private var turno = 0
    private var derivacionEntregada = false

    /** Expuesto para las pruebas y para depurar; la UI no lo necesita. */
    val turnosConsumidos: Int
        get() = turno

    override fun procesarMensaje(
        mensajeUsuario: String,
        tratamiento: Tratamiento
    ): RespuestaMotorChat {
        turno++

        // 1. Riesgo suicida o autolesión: prioridad absoluta sobre cualquier tema
        if (CrisisFilter.contieneRiesgo(mensajeUsuario)) {
            return CatalogoMensajes.crisis(tratamiento)
        }

        // 2. No se entendió: se admite en lugar de improvisar
        if (!esInteligible(mensajeUsuario)) {
            return CatalogoMensajes.noEntendi()
        }

        // 3. Límite de turnos: se deriva una sola vez y la conversación sigue abierta
        if (turno >= limiteDeTurnos && !derivacionEntregada) {
            derivacionEntregada = true
            return CatalogoMensajes.derivacion(tratamiento)
        }

        // 4. Todo lo demás es trabajo del motor temático
        return motorTematico.procesarMensaje(mensajeUsuario, tratamiento)
    }

    override fun reiniciarConversacion() {
        turno = 0
        derivacionEntregada = false
        motorTematico.reiniciarConversacion()
    }

    /**
     * Heurística deliberadamente conservadora: más vale dejar pasar un mensaje raro al
     * motor temático que decirle "no entendí" a alguien que sí escribió algo real.
     *
     * Descarta solo tres casos: texto sin letras (puros signos, números o emojis),
     * texto sin vocales ("xd", "jjjj", "zzz") y una sola palabra con la misma letra
     * repetida ("aaaaa") o uno o dos caracteres sueltos ("k", "a ?").
     *
     * Límite conocido: no detecta teclazos que sí tienen vocales ("asdfgh"); ese caso cae
     * en el motor temático, que responde con su pregunta abierta. Es un fallo aceptable.
     */
    private fun esInteligible(mensaje: String): Boolean {
        val normalizado = CrisisFilter.normalizarManteniendoPalabras(mensaje)
        val letras = normalizado.filter { it.isLetter() }

        if (letras.isEmpty()) return false
        if (letras.none { it in VOCALES }) return false

        val palabras = normalizado.split(" ").filter { it.isNotBlank() }
        if (palabras.size == 1 && palabras[0].length >= 2 && palabras[0].toSet().size == 1) return false
        if (palabras.size <= 2 && palabras.all { it.length == 1 }) return false

        return true
    }

    companion object {
        /**
         * Ocho intervenciones del asistente. Alcanza para un desahogo completo sin que la
         * app se convierta en el único sostén de alguien que necesita atención profesional.
         */
        const val LIMITE_DE_TURNOS = 8

        private val VOCALES = setOf('a', 'e', 'i', 'o', 'u')
    }
}