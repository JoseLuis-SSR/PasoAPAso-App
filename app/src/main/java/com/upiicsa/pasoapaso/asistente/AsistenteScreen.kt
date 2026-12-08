package com.upiicsa.pasoapaso.asistente

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.upiicsa.pasoapaso.core.AppContainer
import com.upiicsa.pasoapaso.seguridad.Tratamiento

@Composable
fun AsistenteScreen(
    appContainer: AppContainer,
    onIrAAyuda: () -> Unit
) {
    val viewModel: AsistenteViewModel = viewModel(
        factory = AsistenteViewModel.factory(
            preferenciasSeguras = appContainer.preferenciasSeguras,
            motorChat = appContainer.motorChatAsistente
        )
    )

    val tratamiento = remember(appContainer) {
        appContainer.preferenciasSeguras.tratamiento
    }
    val tituloBannerCrisis = remember(tratamiento) {
        when (tratamiento) {
            Tratamiento.MASCULINO -> "No tienes que cargar esto solo"
            Tratamiento.FEMENINO -> "No tienes que cargar esto sola"
            Tratamiento.NEUTRO -> "No tienes que cargar esto en soledad"
        }
    }

    val listState = rememberLazyListState()
    val sugerenciasRapidas = listOf(
        "Me siento abrumado",
        "Necesito respirar",
        "Tuve un mal día",
        "Quiero calmarme"
    )

    LaunchedEffect(viewModel.mensajes.size) {
        if (viewModel.mensajes.isNotEmpty()) {
            listState.animateScrollToItem(viewModel.mensajes.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Espacio de Contención",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Acompañamiento inmediato y confidencial",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (viewModel.mostrarBannerCrisis) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = tituloBannerCrisis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Si necesitas hablar con alguien ahora mismo, tu contacto de confianza y las líneas 24/7 están disponibles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onIrAAyuda,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Abrir Red de Ayuda")
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(viewModel.mensajes, key = { it.id }) { mensaje ->
                BurbujaChat(mensaje = mensaje)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            items(sugerenciasRapidas) { sugerencia ->
                AssistChip(
                    onClick = { viewModel.enviarMensaje(sugerencia) },
                    label = { Text(sugerencia) }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = viewModel.textoEntrada,
                onValueChange = viewModel::onTextoChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe cómo te sientes...") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 3
            )
            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
            IconButton(
                onClick = { viewModel.enviarMensaje() },
                enabled = viewModel.textoEntrada.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Enviar mensaje",
                    tint = if (viewModel.textoEntrada.isNotBlank())
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BurbujaChat(mensaje: MensajeChat) {
    val esUsuario = mensaje.autor == AutorMensaje.USUARIO
    val alineacion = if (esUsuario) Alignment.CenterEnd else Alignment.CenterStart

    val colorFondo = when {
        esUsuario -> MaterialTheme.colorScheme.primary
        mensaje.esAlertaCrisis -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val colorTexto = when {
        esUsuario -> MaterialTheme.colorScheme.onPrimary
        mensaje.esAlertaCrisis -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alineacion
    ) {
        Surface(
            color = colorFondo,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (esUsuario) 18.dp else 4.dp,
                bottomEnd = if (esUsuario) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Text(
                text = mensaje.texto,
                color = colorTexto,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}