package br.com.malhou.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Só tema escuro no MVP (ignora o modo do sistema de propósito).
 * Na Activity: enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT.toArgb()),
 *                               navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT.toArgb()))
 */
@Composable
fun MalhouTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMalhouColors provides MalhouExtra) {
        MaterialTheme(
            colorScheme = MalhouDarkColors,
            typography = MalhouTypography,
            shapes = MalhouShapes,
            content = content,
        )
    }
}
