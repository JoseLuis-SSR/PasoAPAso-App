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
     * Si no hay ninguno de los dos no existe forma honesta de restablecer el código, y la
     * pantalla debe decirlo en lugar de abrir un diálogo que fallará con un error del sistema.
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
                // Todo lo que signifique "por aquí no se va a poder entrar ahora" termina en el
                // campo del código, que siempre funciona, y no en un mensaje de error sin salida.
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                    BiometricPrompt.ERROR_HW_NOT_PRESENT,
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> onUsarCodigo()

                    else -> onError(errString.toString())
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
     * Exige huella o credencial del teléfono antes de restablecer un código olvidado (PS-04).
     *
     * La combinación BIOMETRIC_STRONG or DEVICE_CREDENTIAL en setAllowedAuthenticators
     * NO está soportada en Android 9 y 10 (API 28 y 29): ahí androidx.biometric lanza
     * IllegalArgumentException y la app se cae. De 28 a 29 el camino compatible es
     * setDeviceCredentialAllowed(true), que está deprecado pero es justo la ruta que la
     * biblioteca conserva para esas versiones; de 30 en adelante se usa la forma nueva.
     *
     * Ninguna de las dos admite setNegativeButtonText: el botón de cancelar lo pone el sistema.
     *
     * Conviene preguntar antes por puedeRestablecerCodigo(): si devuelve false, este diálogo
     * terminará en ERROR_NO_DEVICE_CREDENTIAL y el usuario solo vería un mensaje del sistema.
     */
    fun autenticarParaRestablecerCodigo(
        activity: FragmentActivity,
        onAutorizado: () -> Unit,
        onCancelado: () -> Unit = {},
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
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onCancelado()

                    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> onError(
                        "Este teléfono no tiene bloqueo de pantalla ni huella registrada, " +
                                "así que no podemos comprobar que eres tú."
                    )

                    else -> onError(errString.toString())
                }
            }
        }

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Verificar identidad")
            .setSubtitle("Usa la huella o el bloqueo de tu teléfono para crear un código nuevo")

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
}