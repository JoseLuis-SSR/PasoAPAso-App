package com.upiicsa.pasoapaso.seguridad

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricAuthHelper {

    private const val AUTENTICADORES_FUERTES = BiometricManager.Authenticators.BIOMETRIC_STRONG

    /**
     * Devuelve true solo si el dispositivo cuenta con sensor biométrico fuerte
     * y al menos una huella registrada en Android (HU-02, CU-01 A2).
     */
    fun puedeUsarHuella(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        return biometricManager.canAuthenticate(AUTENTICADORES_FUERTES) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Para «Olvidé mi código» (PS-04) hace falta algo con qué probar que el teléfono es suyo:
     * una huella registrada, o el PIN, patrón o contraseña del propio teléfono.
     *
     * Si no hay ninguno de los dos, conviene decirlo antes de abrir el diálogo, porque el
     * sistema lo cerraría con ERROR_NO_DEVICE_CREDENTIAL y el usuario no sabría qué hacer.
     */
    fun puedeRestablecerCodigo(context: Context): Boolean {
        val keyguardManager = ContextCompat.getSystemService(context, KeyguardManager::class.java)
        val telefonoConBloqueo = keyguardManager?.isDeviceSecure == true
        return telefonoConBloqueo || puedeUsarHuella(context)
    }

    /**
     * Lanza el diálogo nativo de huella digital.
     * Si el modo anónimo está activo, el título dice "Mis Notas" sin revelar "Paso a Paso".
     */
    fun autenticarConHuella(
        activity: FragmentActivity,
        modoAnonimo: Boolean,
        cryptoObject: BiometricPrompt.CryptoObject? = null,
        onExito: (BiometricPrompt.AuthenticationResult) -> Unit,
        onUsarCodigo: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onExito(result)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_USER_CANCELED
                ) {
                    onUsarCodigo()
                } else {
                    onError(traducirErrorBiometrico(errorCode, errString))
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // Android maneja los reintentos automáticamente en el diálogo del sistema
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(if (modoAnonimo) "Mis Notas" else "Paso a Paso")
            .setSubtitle("Confirma tu identidad para abrir tu espacio")
            .setNegativeButtonText("Usar código")
            .setAllowedAuthenticators(AUTENTICADORES_FUERTES)
            .build()

        val biometricPrompt = BiometricPrompt(activity, executor, callback)
        if (cryptoObject != null) {
            biometricPrompt.authenticate(promptInfo, cryptoObject)
        } else {
            biometricPrompt.authenticate(promptInfo)
        }
    }

    /**
     * Exige huella o PIN/patrón del teléfono antes de restablecer un código olvidado (PS-04).
     */
    fun autenticarParaRestablecerCodigo(
        activity: FragmentActivity,
        onAutorizado: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onAutorizado()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                ) {
                    onError(traducirErrorBiometrico(errorCode, errString))
                }
            }
        }

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Verificar identidad")
            .setSubtitle("Usa la huella o el bloqueo de tu teléfono para crear un código nuevo")

        // La combinación BIOMETRIC_STRONG or DEVICE_CREDENTIAL NO está soportada en Android 9
        // y 10 (API 28 y 29): ahí androidx.biometric lanza IllegalArgumentException al construir
        // el PromptInfo y la aplicación se cierra en cuanto el usuario toca «Olvidé mi código».
        // Para esas dos versiones el camino compatible es setDeviceCredentialAllowed, que está
        // deprecado pero es justo la ruta que la biblioteca conserva para ellas.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        BiometricPrompt(activity, executor, callback).authenticate(builder.build())
    }

    private fun traducirErrorBiometrico(errorCode: Int, errString: CharSequence): String {
        return when (errorCode) {
            BiometricPrompt.ERROR_NO_BIOMETRICS ->
                "Aún no tienes una huella registrada en este dispositivo. Configúrala en Ajustes del teléfono o ingresa con tu código."
            BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL ->
                "Este dispositivo no tiene huella ni bloqueo de pantalla configurado. Configura un PIN o huella en los ajustes de tu teléfono para restablecer tu código."
            BiometricPrompt.ERROR_HW_NOT_PRESENT,
            BiometricPrompt.ERROR_HW_UNAVAILABLE ->
                "El sensor de huella no está disponible en este momento. Ingresa usando tu código."
            BiometricPrompt.ERROR_LOCKOUT ->
                "Demasiados intentos seguidos. Espera 30 segundos o ingresa con tu código."
            BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                "El sensor biométrico se bloqueó por seguridad. Desbloquea tu teléfono primero o ingresa con tu código."
            BiometricPrompt.ERROR_TIMEOUT ->
                "Se agotó el tiempo de espera. Intenta colocar tu huella nuevamente."
            else ->
                "No fue posible verificar tu identidad en este momento (${errString})."
        }
    }
}