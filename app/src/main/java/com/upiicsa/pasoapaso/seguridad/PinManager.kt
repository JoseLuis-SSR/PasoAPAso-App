package com.upiicsa.pasoapaso.seguridad

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Única puerta de entrada al código de 4 a 6 dígitos (HU-02, CU-01, PS-02, PS-03).
 *
 * Existe por tres razones que DatabaseKeyProvider no cubre:
 *  1. El conteo de intentos vive aquí y se persiste, no en el estado de Compose:
 *     con `remember` el contador se reinicia al rotar el teléfono o al recrear el proceso,
 *     así que quien tuviera el teléfono podría probar códigos sin límite y sin dejar rastro.
 *  2. El retardo progresivo tras varios fallos (PS-02) necesita sobrevivir a que la app se cierre.
 *  3. PBKDF2 con 100 000 iteraciones no puede correr en el hilo principal: todos los métodos
 *     que lo invocan son `suspend` y saltan a Dispatchers.Default.
 *
 * No guarda el código ni su hash: la verificación consiste en intentar descifrar la copia B
 * de la contraseña maestra. Si descifra, el código era correcto.
 */
class PinManager(
    private val preferenciasSeguras: PreferenciasSeguras,
    private val databaseKeyProvider: DatabaseKeyProvider
) {

    private val prefs = preferenciasSeguras.prefs

    sealed interface Resultado {
        /** El código era correcto: estos son los 32 bytes para abrir SQLCipher. */
        data class Correcto(val passphrase: ByteArray) : Resultado

        /** Código incorrecto. [mostrarPista] se enciende al tercer fallo (PS-03). */
        data class Incorrecto(val intentosFallidos: Int, val mostrarPista: Boolean) : Resultado

        /** Demasiados intentos seguidos: hay que esperar antes de volver a probar. */
        data class EsperaRequerida(val segundosRestantes: Long) : Resultado

        /** El código no tiene entre 4 y 6 dígitos; no se gasta un intento. */
        data object FormatoInvalido : Resultado
    }

    val intentosFallidos: Int
        get() = prefs.getInt(KEY_INTENTOS, 0)

    val debeMostrarPista: Boolean
        get() = intentosFallidos >= INTENTOS_PARA_PISTA && !preferenciasSeguras.pistaCodigo.isNullOrBlank()

    /** Formato aceptado en el registro y en el bloqueo: solo dígitos, de 4 a 6. */
    fun formatoValido(codigo: String): Boolean =
        codigo.length in LONGITUD_MINIMA..LONGITUD_MAXIMA && codigo.all { it.isDigit() }

    /**
     * Crea el código por primera vez (paso 1 del registro) y devuelve la contraseña maestra.
     * Limpia cualquier conteo previo.
     */
    suspend fun registrarCodigoInicial(codigo: String): Resultado {
        if (!formatoValido(codigo)) return Resultado.FormatoInvalido
        val passphrase = withContext(Dispatchers.Default) {
            databaseKeyProvider.inicializarConCodigo(codigo)
        }
        limpiarIntentos()
        return Resultado.Correcto(passphrase)
    }

    /**
     * Verifica el código en la pantalla de bloqueo. Nunca revela si existen entradas
     * ni cuántas: un código equivocado solo devuelve Incorrecto (PS-02).
     */
    suspend fun verificar(codigo: String): Resultado {
        val esperaPendiente = segundosDeEsperaRestantes()
        if (esperaPendiente > 0) return Resultado.EsperaRequerida(esperaPendiente)

        if (!formatoValido(codigo)) return Resultado.FormatoInvalido

        val passphrase = withContext(Dispatchers.Default) {
            databaseKeyProvider.desbloquearConCodigo(codigo)
        }

        return if (passphrase != null) {
            limpiarIntentos()
            Resultado.Correcto(passphrase)
        } else {
            val intentos = intentosFallidos + 1
            prefs.edit().putInt(KEY_INTENTOS, intentos).commit()
            if (intentos >= INTENTOS_PARA_ESPERA) programarEspera(intentos)
            Resultado.Incorrecto(
                intentosFallidos = intentos,
                mostrarPista = intentos >= INTENTOS_PARA_PISTA &&
                        !preferenciasSeguras.pistaCodigo.isNullOrBlank()
            )
        }
    }

    /**
     * Cambia el código después de que BiometricAuthHelper haya autorizado la operación (PS-04).
     * No toca la base: re-cifra la copia B.
     */
    suspend fun cambiarCodigo(nuevoCodigo: String, passphraseActual: ByteArray): Resultado {
        if (!formatoValido(nuevoCodigo)) return Resultado.FormatoInvalido
        withContext(Dispatchers.Default) {
            databaseKeyProvider.cambiarCodigo(nuevoCodigo, passphraseActual)
        }
        limpiarIntentos()
        return Resultado.Correcto(passphraseActual)
    }

    fun limpiarIntentos() {
        prefs.edit()
            .remove(KEY_INTENTOS)
            .remove(KEY_ESPERA_HASTA)
            .commit()
    }

    /**
     * Segundos que faltan para poder reintentar, o 0 si se puede probar ya.
     *
     * Se apoya en elapsedRealtime (tiempo desde el arranque del teléfono) y no en
     * currentTimeMillis, para que mover el reloj del sistema no salte la espera.
     * Reiniciar el teléfono sí la cancela; es el límite conocido de este enfoque y
     * basta para el MVP, donde la defensa real es el cifrado, no el contador.
     */
    fun segundosDeEsperaRestantes(): Long {
        val hasta = prefs.getLong(KEY_ESPERA_HASTA, 0L)
        if (hasta == 0L) return 0L
        val restanteMs = hasta - SystemClock.elapsedRealtime()
        if (restanteMs <= 0L) {
            prefs.edit().remove(KEY_ESPERA_HASTA).apply()
            return 0L
        }
        return (restanteMs + 999L) / 1000L
    }

    private fun programarEspera(intentos: Int) {
        val pasos = intentos - INTENTOS_PARA_ESPERA
        val segundos = ESPERA_BASE_SEGUNDOS shl pasos.coerceAtMost(4)
        prefs.edit()
            .putLong(KEY_ESPERA_HASTA, SystemClock.elapsedRealtime() + segundos * 1000L)
            .commit()
    }

    companion object {
        const val LONGITUD_MINIMA = 4
        const val LONGITUD_MAXIMA = 6

        private const val INTENTOS_PARA_PISTA = 3
        private const val INTENTOS_PARA_ESPERA = 5
        private const val ESPERA_BASE_SEGUNDOS = 30L

        private const val KEY_INTENTOS = "pin_intentos_fallidos"
        private const val KEY_ESPERA_HASTA = "pin_espera_hasta"
    }
}