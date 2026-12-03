package br.com.malhou.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Praticamente reto: a identidade vem do canto chanfrado, não do raio. */
val MalhouShapes =
    Shapes(
        extraSmall = RoundedCornerShape(0.dp),
        small = RoundedCornerShape(2.dp),
        medium = RoundedCornerShape(2.dp),
        large = RoundedCornerShape(4.dp),
        extraLarge = RoundedCornerShape(4.dp),
    )

/** Canto chanfrado (placa de anilha / chapa cortada). Só em um canto por componente. */
class ChamferShape(
    private val bottomRight: Dp = 0.dp,
    private val bottomLeft: Dp = 0.dp,
    private val topRight: Dp = 0.dp,
    private val topLeft: Dp = 0.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val br = with(density) { bottomRight.toPx() }
        val bl = with(density) { bottomLeft.toPx() }
        val tr = with(density) { topRight.toPx() }
        val tl = with(density) { topLeft.toPx() }
        val path =
            Path().apply {
                moveTo(tl, 0f)
                lineTo(size.width - tr, 0f)
                lineTo(size.width, tr)
                lineTo(size.width, size.height - br)
                lineTo(size.width - br, size.height)
                lineTo(bl, size.height)
                lineTo(0f, size.height - bl)
                lineTo(0f, tl)
                close()
            }
        return Outline.Generic(path)
    }
}

object MalhouShape {
    /** CTA verde: chanfro de 22dp embaixo à direita. */
    val Plate = ChamferShape(bottomRight = 22.dp)

    /** Etiqueta da IA: chanfro de 14dp embaixo à esquerda. */
    val Tag = ChamferShape(bottomLeft = 14.dp)

    /** Cards de treino e registro: reto, só 2dp. */
    val Card = RoundedCornerShape(2.dp)

    /** ÚNICO elemento arredondado do app: o botão SAMU (forma distinta do amarelo e das placas). */
    val Samu = CircleShape
}

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val screen = 18.dp // margem lateral da tela (como na home A)
    val xl = 24.dp
    val xxl = 32.dp
}

object Size {
    val minTouch = 48.dp
    val plateCta = 170.dp
    val bottomNav = 66.dp
    val stripe = 9.dp
}

/** Elevação tonal: sem sombras. Hierarquia por surfaceContainer* e bordas. */
object Border {
    val hair = 1.dp // divisores e cards
    val strong = 2.dp // foco, filetes de seção
    val rule = 3.dp // filete grosso (ex.: topo do próximo treino)
}
