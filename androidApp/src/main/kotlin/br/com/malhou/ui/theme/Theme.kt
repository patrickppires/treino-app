package br.com.malhou.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Leaf = Color(0xFF1F6B45)
private val LeafDark = Color(0xFF8FCBAA)
private val Ink = Color(0xFF17211C)
private val Sand = Color(0xFFF4F1EA)
private val Clay = Color(0xFFC65A2E)
private val Paper = Color(0xFFFFFCF8)

private val LightColors =
    lightColorScheme(
        primary = Leaf,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD7EFE3),
        onPrimaryContainer = Color(0xFF083322),
        secondary = Clay,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF8E3D6),
        onSecondaryContainer = Color(0xFF4A220F),
        background = Sand,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = Color(0xFFE7E1D4),
        onSurfaceVariant = Color(0xFF3E4A43),
        error = Color(0xFF9F2D2D),
        onError = Color.White,
    )

private val DarkColors =
    darkColorScheme(
        primary = LeafDark,
        onPrimary = Color(0xFF083322),
        primaryContainer = Color(0xFF154832),
        onPrimaryContainer = Color(0xFFD7EFE3),
        secondary = Color(0xFFF0B089),
        onSecondary = Color(0xFF4A220F),
        background = Color(0xFF101714),
        onBackground = Color(0xFFE7EFE9),
        surface = Color(0xFF18211C),
        onSurface = Color(0xFFE7EFE9),
        surfaceVariant = Color(0xFF2A3530),
        onSurfaceVariant = Color(0xFFC5D0C9),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
    )

private val AppShapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
    )

private val AppType =
    Typography(
        headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
        titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    )

@Composable
fun MalhouTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppType,
        shapes = AppShapes,
        content = content,
    )
}
