package com.upiicsa.pasoapaso.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = AzulSerenoDark,
    onPrimary = OnAzulSerenoDark,
    primaryContainer = AzulContainerDark,
    onPrimaryContainer = OnAzulContainerDark,
    secondary = TerracotaDark,
    onSecondary = OnTerracotaDark,
    secondaryContainer = TerracotaContainerDark,
    onSecondaryContainer = OnTerracotaContainerDark,
    tertiary = AzulPizarraDark,
    background = ArenaFondoDark,
    onBackground = TextoArenaClaro,
    surface = ArenaSuperficieDark,
    onSurface = TextoArenaClaro,
    surfaceVariant = ArenaVarianteDark,
    onSurfaceVariant = TextoArenaSecundarioDark,
    outline = BordeArenaDark
)

private val LightColorScheme = lightColorScheme(
    primary = AzulSerenoLight,
    onPrimary = OnAzulSerenoLight,
    primaryContainer = AzulContainerLight,
    onPrimaryContainer = OnAzulContainerLight,
    secondary = TerracotaLight,
    onSecondary = OnTerracotaLight,
    secondaryContainer = TerracotaContainerLight,
    onSecondaryContainer = OnTerracotaContainerLight,
    tertiary = AzulPizarraLight,
    background = ArenaFondoLight,
    onBackground = TextoArenaOscuro,
    surface = ArenaSuperficieLight,
    onSurface = TextoArenaOscuro,
    surfaceVariant = ArenaVarianteLight,
    onSurfaceVariant = TextoArenaSecundarioLight,
    outline = BordeArenaLight
)

@Composable
fun PasoAPasoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}