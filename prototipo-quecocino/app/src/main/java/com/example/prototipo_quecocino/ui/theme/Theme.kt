package com.example.prototipo_quecocino.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val QueCocinoColorScheme = lightColorScheme(
    primary = VerdePrincipal,
    onPrimary = Blanco,
    primaryContainer = VerdeClaro,
    onPrimaryContainer = VerdeOscuro,
    secondary = Naranja,
    onSecondary = Blanco,
    tertiary = Amarillo,
    background = FondoPantalla,
    onBackground = TextoPrincipal,
    surface = Blanco,
    onSurface = TextoPrincipal,
    surfaceVariant = FondoPrincipal,
    onSurfaceVariant = TextoSecundario,
    outline = Separador,
    error = RojoAlerta
)

@Composable
fun Prototipo_quecocinoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = QueCocinoColorScheme,
        typography = Typography,
        content = content
    )
}
