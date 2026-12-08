package com.upiicsa.pasoapaso.principal

import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.upiicsa.pasoapaso.core.AppContainer
import com.upiicsa.pasoapaso.seguridad.BiometricAuthHelper
import com.upiicsa.pasoapaso.seguridad.Tratamiento

@Composable
fun AjustesScreen(
    appContainer: AppContainer,
    onCerrarSesion: () -> Unit
) {
    val prefs = appContainer.preferenciasSeguras

    var tratamientoActual by remember { mutableStateOf(prefs.tratamiento) }
    var huellaActiva by remember { mutableStateOf(prefs.huellaActiva) }
    var ocultarDetalles by remember { mutableStateOf(prefs.ocultarDetallesInicio) }
    var modoAnonimo by remember { mutableStateOf(prefs.modoAnonimoActivo) }

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val databaseKeyProvider = appContainer.databaseKeyProvider
    val sensorDisponible = remember { BiometricAuthHelper.puedeUsarHuella(context) }
    var mensajeHuella by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Ajustes y Privacidad",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Personalización de trato
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "¿Cómo prefieres que te hable la app?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Tratamiento.entries.forEach { opcion ->
                        val etiqueta = when (opcion) {
                            Tratamiento.MASCULINO -> "Él"
                            Tratamiento.FEMENINO -> "Ella"
                            Tratamiento.NEUTRO -> "Neutro"
                        }
                        FilterChip(
                            selected = tratamientoActual == opcion,
                            onClick = {
                                tratamientoActual = opcion
                                prefs.tratamiento = opcion
                            },
                            label = { Text(etiqueta) }
                        )
                    }
                }
            }
        }

        // Seguridad y disfraz
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Seguridad y discreción",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                // El interruptor no puede limitarse a mover la bandera: la bandera y la copia
                // de la contraseña envuelta por el Keystore tienen que viajar juntas.
                //
                // Antes solo se guardaba la bandera. Al encenderlo, la pantalla de bloqueo
                // ofrecía la huella y al tocarla no pasaba nada, porque lanzarHuella() hace
                // obtenerCipherDescifradoHuella() ?: return y no había copia que descifrar.
                // Al apagarlo, la copia envuelta se quedaba guardada aunque el usuario
                // creyera haber revocado el acceso.
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Desbloqueo con huella", fontWeight = FontWeight.Medium)
                            Text(
                                if (sensorDisponible) {
                                    "Permite entrar usando biometría además de tu código."
                                } else {
                                    "Este teléfono no tiene sensor biométrico o no tiene ninguna huella registrada."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = huellaActiva,
                            // Si el sensor dejó de estar disponible pero la huella quedó
                            // activa, hay que poder apagarla. Lo que no se puede es encenderla.
                            enabled = sensorDisponible || huellaActiva,
                            onCheckedChange = { activar ->
                                val passphrase = databaseKeyProvider.obtenerPassphraseActiva()
                                when {
                                    !activar -> {
                                        // invalidarCopiaHuella borra la copia envuelta y baja
                                        // la bandera: las dos cosas, en un solo lugar.
                                        databaseKeyProvider.invalidarCopiaHuella()
                                        huellaActiva = false
                                        mensajeHuella = null
                                    }

                                    activity != null && passphrase != null -> {
                                        val cipher = databaseKeyProvider.prepararKeystoreParaHuella()
                                        BiometricAuthHelper.autenticarConHuella(
                                            activity = activity,
                                            modoAnonimo = modoAnonimo,
                                            cryptoObject = BiometricPrompt.CryptoObject(cipher),
                                            onExito = { resultado ->
                                                val cipherAutenticado =
                                                    resultado.cryptoObject?.cipher ?: cipher
                                                // Envuelve la contraseña con la llave del
                                                // Keystore y deja la bandera en true
                                                databaseKeyProvider.completarEnvolturaHuella(
                                                    cipherAutenticado,
                                                    passphrase
                                                )
                                                huellaActiva = true
                                                mensajeHuella = null
                                            },
                                            onUsarCodigo = { huellaActiva = false },
                                            onError = { error ->
                                                huellaActiva = false
                                                mensajeHuella = error
                                            }
                                        )
                                    }

                                    else -> {
                                        huellaActiva = false
                                        mensajeHuella = "No se pudo activar la huella ahora mismo. " +
                                                "Bloquea la app, entra con tu código e inténtalo de nuevo."
                                    }
                                }
                            }
                        )
                    }

                    mensajeHuella?.let { aviso ->
                        Text(
                            text = aviso,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ocultar detalles en inicio", fontWeight = FontWeight.Medium)
                        Text(
                            "Muestra mensajes más discretos en la pantalla principal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = ocultarDetalles,
                        onCheckedChange = {
                            ocultarDetalles = it
                            prefs.ocultarDetallesInicio = it
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Modo discreto (\"Mis Notas\")", fontWeight = FontWeight.Medium)
                        Text(
                            "Cambia el ícono y nombre de la app en tu teléfono.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = modoAnonimo,
                        onCheckedChange = {
                            modoAnonimo = it
                            prefs.setModoAnonimo(it)
                        }
                    )
                }
            }
        }

        // Botón de bloqueo rápido
        Button(
            onClick = onCerrarSesion,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text("Bloquear aplicación ahora")
        }
    }
}