package br.com.malhou.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun MachineGlyph(
    group: String,
    modifier: Modifier = Modifier,
) {
    val accent = groupColor(group)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = accent.copy(alpha = 0.16f), radius = w * 0.46f, center = Offset(w / 2f, h / 2f))
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.22f, h * 0.38f),
            size = Size(w * 0.56f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        drawLine(
            color = accent,
            start = Offset(w * 0.18f, h * 0.49f),
            end = Offset(w * 0.82f, h * 0.49f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = accent, radius = w * 0.07f, center = Offset(w * 0.2f, h * 0.49f))
        drawCircle(color = accent, radius = w * 0.07f, center = Offset(w * 0.8f, h * 0.49f))
    }
}

fun groupColor(group: String): Color =
    when (group) {
        "Peito" -> Color(0xFFC65A2E)
        "Costas" -> Color(0xFF2F6F8F)
        "Pernas" -> Color(0xFF1F6B45)
        "Ombros" -> Color(0xFFB8860B)
        "Braços" -> Color(0xFF7A4E8A)
        "Cardio" -> Color(0xFF9F2D2D)
        "Core e lombar" -> Color(0xFF3E6B4F)
        "Glúteos e panturrilha" -> Color(0xFF8A5A44)
        "Peso livre e bancos" -> Color(0xFF4E5B66)
        else -> Color(0xFF5C6B63)
    }
