package com.upiicsa.pasoapaso.principal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.upiicsa.pasoapaso.core.AppContainer
import com.upiicsa.pasoapaso.diario.PatronDetectado
import com.upiicsa.pasoapaso.seguridad.Tratamiento

/** Siete días en milisegundos: la ventana que anuncia la tarjeta de seguimiento. */
private const val MILISEGUNDOS_SIETE_DIAS = 7L * 24 * 60 * 60 * 1000

@Composable
fun InicioScreen(
    appContainer: AppContainer,
    onIrADiario: () -> Unit,
    onIrAAyuda: () -> Unit
) {
    val notas by appContainer.diarioRepository.observarNotas().collectAsState(initial = emptyList())
    val preferencias = appContainer.preferenciasSeguras
    val tratamiento = preferencias.tratamiento

    // Se leen en cada composición a propósito: si el usuario cambia el interruptor en
    // Ajustes y regresa, la pantalla tiene que reflejarlo sin reiniciar la app (PS-08).
    val ocultarDetalles = preferencias.ocultarDetallesInicio
    val modoAnonimo = preferencias.modoAnonimoActivo

    var patronDetectado by remember { mutableStateOf<PatronDetectado?>(null) }

    LaunchedEffect(notas.size, tratamiento) {
        patronDetectado = appContainer.patronesAnalyzer.analizarUltimosSieteDias(
            tratamiento = tratamiento
        )
    }

    // El título de la tarjeta promete siete días, así que el número tiene que ser de
    // siete días. Antes mostraba el total histórico de entradas.
    val limiteSemana = System.currentTimeMillis() - MILISEGUNDOS_SIETE_DIAS
    val registrosDeLaSemana = notas.count { it.nota.fechaHora >= limiteSemana }

    val saludo = when {
        ocultarDetalles -> "Hola de nuevo"
        tratamiento == Tratamiento.MASCULINO -> "Bienvenido a tu espacio seguro"
        tratamiento == Tratamiento.FEMENINO -> "Bienvenida a tu espacio seguro"
        else -> "Te damos la bienvenida a tu espacio seguro"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            // Mismo criterio que la pantalla de bloqueo: en modo anónimo, ni el nombre
            text = if (modoAnonimo) "Mis Notas" else "Paso a Paso",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = saludo,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Tarjeta de auxilio inmediato.
        // No se oculta ni se suaviza con ocultarDetalles: no revela nada de lo que el
        // usuario escribió, y esconder la ruta de ayuda para ganar discreción cambiaría
        // una molestia de privacidad por un riesgo real cuando hace falta rápido.
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "¿Necesitas apoyo ahora mismo?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Accede de inmediato a tus contactos de confianza y líneas gratuitas de atención 24/7.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Button(
                    onClick = onIrAAyuda,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Abrir Red de Ayuda")
                }
            }
        }

        // Tarjeta de seguimiento semanal (PatronesAnalyzer)
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (ocultarDetalles) "Tu seguimiento" else "Tu seguimiento (últimos 7 días)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                if (ocultarDetalles) {
                    // PS-08: nada de cifras ni de patrones a la vista de quien pase por ahí
                    Text(
                        text = "Tus registros están guardados en este teléfono.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = if (registrosDeLaSemana == 0) {
                            "Aún no tienes entradas de esta semana."
                        } else {
                            "Entradas registradas esta semana: $registrosDeLaSemana"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    val patron = patronDetectado
                    if (patron != null) {
                        Text(
                            text = patron.mensajePreventivo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "Escribir cómo te sientes ayuda a identificar qué momentos o detonantes requieren más cuidado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onIrADiario) {
                        Text("Registrar cómo me siento")
                    }
                }
            }
        }
    }
}