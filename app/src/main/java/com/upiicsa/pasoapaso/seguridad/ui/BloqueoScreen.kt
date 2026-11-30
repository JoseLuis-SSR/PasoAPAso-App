package com.upiicsa.pasoapaso.seguridad.ui

import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.upiicsa.pasoapaso.seguridad.BiometricAuthHelper
import com.upiicsa.pasoapaso.seguridad.DatabaseKeyProvider
import com.upiicsa.pasoapaso.seguridad.PinManager
import com.upiicsa.pasoapaso.seguridad.PreferenciasSeguras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Puerta de entrada de la app (HU-02, CU-01).
 *
 * El conteo de intentos y el retardo progresivo ya NO viven en el estado de Compose:
 * los administra PinManager, que los persiste en preferencias cifradas. Con `remember`
 * el contador se reiniciaba al rotar el teléfono, así que quien tuviera el aparato
 * podía probar códigos sin límite (PS-02).
 *
 * La verificación del código corre en Dispatchers.Default dentro de PinManager:
 * PBKDF2 con 100 000 iteraciones congelaba la pantalla casi un segundo.
 */
@Composable
fun BloqueoScreen(
    preferenciasSeguras: PreferenciasSeguras,
    databaseKeyProvider: DatabaseKeyProvider,
    pinManager: PinManager,
    onDesbloqueado: (ByteArray) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val modoAnonimo = remember { preferenciasSeguras.modoAnonimoActivo }
    val huellaActiva = remember {
        preferenciasSeguras.huellaActiva && BiometricAuthHelper.puedeUsarHuella(context)
    }
    val pistaGuardada = remember { preferenciasSeguras.pistaCodigo }

    var codigoIngresado by remember { mutableStateOf("") }
    // Arrancan leyendo lo que PinManager tenga guardado de la sesión anterior
    var mostrarPista by remember { mutableStateOf(pinManager.debeMostrarPista) }
    var segundosEspera by remember { mutableLongStateOf(pinManager.segundosDeEsperaRestantes()) }
    var verificando by remember { mutableStateOf(false) }
    var mensajeEstado by remember { mutableStateOf<String?>(null) }
    var mostrarDialogoNuevoCodigo by remember { mutableStateOf(false) }
    var nuevoCodigo by remember { mutableStateOf("") }
    var errorNuevoCodigo by remember { mutableStateOf<String?>(null) }
    var cambiandoCodigo by remember { mutableStateOf(false) }

    val enEspera = segundosEspera > 0L

    // Cuenta regresiva visible mientras dure el castigo por intentos fallidos (PS-02)
    LaunchedEffect(enEspera) {
        while (enEspera) {
            delay(1000)
            segundosEspera = pinManager.segundosDeEsperaRestantes()
            if (segundosEspera <= 0L) break
        }
    }

    fun lanzarHuella() {
        if (activity == null) return
        try {
            val cipher = databaseKeyProvider.obtenerCipherDescifradoHuella() ?: return
            BiometricAuthHelper.autenticarConHuella(
                activity = activity,
                modoAnonimo = modoAnonimo,
                cryptoObject = BiometricPrompt.CryptoObject(cipher),
                onExito = { result ->
                    val authCipher = result.cryptoObject?.cipher ?: cipher
                    val passphrase = databaseKeyProvider.desbloquearConCipherHuella(authCipher)
                    if (passphrase != null) {
                        // Entrar con huella también limpia el castigo: es el dueño del teléfono
                        pinManager.limpiarIntentos()
                        onDesbloqueado(passphrase)
                    } else {
                        mensajeEstado = "No se pudo verificar con tu huella. Intenta de nuevo o escribe tu código."
                    }
                },
                onUsarCodigo = { /* El usuario eligió escribir su código */ },
                onError = { err -> mensajeEstado = err }
            )
        } catch (e: KeyPermanentlyInvalidatedException) {
            // Escenario PS-10: se borraron huellas del dispositivo
            mensajeEstado = "Las huellas del teléfono cambiaron. Escribe tu código para reactivar el acceso."
        }
    }

    LaunchedEffect(huellaActiva) {
        if (huellaActiva) {
            lanzarHuella()
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Título neutro en modo anónimo ("Mis Notas") sin marcas de Paso a Paso (HU-02)
            Text(
                text = if (modoAnonimo) "Mis Notas" else "Paso a Paso",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (modoAnonimo) "Tus notas están protegidas." else "Tu espacio está protegido.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (huellaActiva) {
                Button(
                    onClick = { lanzarHuella() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = "Desbloquear con huella",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "o escribe tu código",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = codigoIngresado,
                onValueChange = { nuevo ->
                    if (nuevo.length <= PinManager.LONGITUD_MAXIMA && nuevo.all { it.isDigit() }) {
                        codigoIngresado = nuevo
                        mensajeEstado = null
                    }
                },
                label = { Text("Código") },
                enabled = !enEspera && !verificando,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (enEspera) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Demasiados intentos seguidos. Espera $segundosEspera s " +
                            "antes de volver a probar.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (mensajeEstado != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = mensajeEstado!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    mensajeEstado = null
                    verificando = true
                    scope.launch {
                        // PBKDF2 corre fuera del hilo principal dentro de verificar()
                        when (val resultado = pinManager.verificar(codigoIngresado)) {
                            is PinManager.Resultado.Correcto -> {
                                verificando = false
                                onDesbloqueado(resultado.passphrase)
                            }

                            is PinManager.Resultado.Incorrecto -> {
                                verificando = false
                                codigoIngresado = ""
                                mensajeEstado = "El código ingresado no es correcto."
                                // PS-03: la pista se ofrece al tercer fallo
                                if (resultado.mostrarPista) mostrarPista = true
                                segundosEspera = pinManager.segundosDeEsperaRestantes()
                            }

                            is PinManager.Resultado.EsperaRequerida -> {
                                verificando = false
                                codigoIngresado = ""
                                segundosEspera = resultado.segundosRestantes
                            }

                            PinManager.Resultado.FormatoInvalido -> {
                                verificando = false
                                mensajeEstado = "El código debe tener entre " +
                                        "${PinManager.LONGITUD_MINIMA} y " +
                                        "${PinManager.LONGITUD_MAXIMA} dígitos."
                            }
                        }
                    }
                },
                enabled = !verificando && !enEspera,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (verificando) "Verificando…" else "Entrar",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!pistaGuardada.isNullOrBlank()) {
                if (mostrarPista) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Pista: $pistaGuardada",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    TextButton(onClick = { mostrarPista = true }) {
                        Text("Ver pista")
                    }
                }
            }

            TextButton(
                onClick = {
                    if (activity != null) {
                        mensajeEstado = null
                        BiometricAuthHelper.autenticarParaRestablecerCodigo(
                            activity = activity,
                            onAutorizado = {
                                nuevoCodigo = ""
                                errorNuevoCodigo = null
                                mostrarDialogoNuevoCodigo = true
                            },
                            onError = { err ->
                                mensajeEstado = err
                            }
                        )
                    }
                }
            ) {
                Text("Olvidé mi código")
            }
        }
    }

    if (mostrarDialogoNuevoCodigo) {
        AlertDialog(
            onDismissRequest = { if (!cambiandoCodigo) mostrarDialogoNuevoCodigo = false },
            title = { Text("Crear código nuevo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tu diario cifrado se conservará intacto. Escribe un código nuevo de 4 a 6 dígitos:")
                    OutlinedTextField(
                        value = nuevoCodigo,
                        onValueChange = {
                            if (it.length <= PinManager.LONGITUD_MAXIMA && it.all { c -> c.isDigit() }) {
                                nuevoCodigo = it
                                errorNuevoCodigo = null
                            }
                        },
                        enabled = !cambiandoCodigo,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        label = { Text("Nuevo código") }
                    )
                    if (errorNuevoCodigo != null) {
                        Text(
                            text = errorNuevoCodigo!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !cambiandoCodigo,
                    onClick = {
                        if (!pinManager.formatoValido(nuevoCodigo)) {
                            errorNuevoCodigo = "Debe tener entre " +
                                    "${PinManager.LONGITUD_MINIMA} y " +
                                    "${PinManager.LONGITUD_MAXIMA} dígitos."
                            return@Button
                        }

                        // Caso A: la sesión está abierta, la llave ya está en memoria
                        val passphraseSesion = databaseKeyProvider.obtenerPassphraseActiva()
                        if (passphraseSesion != null) {
                            cambiandoCodigo = true
                            scope.launch {
                                pinManager.cambiarCodigo(nuevoCodigo, passphraseSesion)
                                cambiandoCodigo = false
                                mostrarDialogoNuevoCodigo = false
                                onDesbloqueado(passphraseSesion)
                            }
                            return@Button
                        }

                        // Caso B: hay que recuperar la llave con la copia envuelta por huella
                        val cipher = runCatching {
                            databaseKeyProvider.obtenerCipherDescifradoHuella()
                        }.getOrNull()

                        if (cipher != null && activity != null) {
                            BiometricAuthHelper.autenticarConHuella(
                                activity = activity,
                                modoAnonimo = modoAnonimo,
                                cryptoObject = BiometricPrompt.CryptoObject(cipher),
                                onExito = { res ->
                                    val authCipher = res.cryptoObject?.cipher ?: cipher
                                    val key = databaseKeyProvider.desbloquearConCipherHuella(authCipher)
                                    if (key != null) {
                                        cambiandoCodigo = true
                                        scope.launch {
                                            pinManager.cambiarCodigo(nuevoCodigo, key)
                                            cambiandoCodigo = false
                                            mostrarDialogoNuevoCodigo = false
                                            onDesbloqueado(key)
                                        }
                                    } else {
                                        errorNuevoCodigo = "No se pudo recuperar la llave de cifrado con tu huella."
                                    }
                                },
                                onUsarCodigo = {
                                    errorNuevoCodigo = "Se requiere confirmar tu huella para recuperar la llave cifrada."
                                },
                                onError = { err -> errorNuevoCodigo = err }
                            )
                        } else {
                            errorNuevoCodigo = "No hay una copia biométrica activa para recuperar el cifrado sin perder tus notas."
                        }
                    }
                ) {
                    Text(if (cambiandoCodigo) "Guardando…" else "Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !cambiandoCodigo,
                    onClick = { mostrarDialogoNuevoCodigo = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}