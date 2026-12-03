package br.com.malhou.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import br.com.malhou.R

/*
 * Fontes empacotadas em res/font (offline, sem Play Services). Todas OFL 1.1.
 *  - Anton: display/headline. Peso único. Use SEMPRE em CAIXA ALTA (`.uppercase()`): o Compose não tem text-transform.
 *  - Barlow Condensed: títulos e NÚMEROS (kg, reps, timer). Algarismos tabulares via "tnum".
 *  - Inter (subconjunto latino, instâncias estáticas): corpo e rótulos.
 */
val Anton = FontFamily(Font(R.font.anton_regular, FontWeight.Normal))

val BarlowCondensed =
    FontFamily(
        Font(R.font.barlow_condensed_medium, FontWeight.Medium),
        Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
        Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    )

val Inter =
    FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
    )

val MalhouTypography =
    Typography(
        // Display e headline: Anton, caixa alta, sem tracking
        displayLarge =
            TextStyle(
                fontFamily = Anton,
                fontWeight = FontWeight.Normal,
                fontSize = 57.sp,
                lineHeight = 56.sp,
                letterSpacing = 0.sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = Anton,
                fontWeight = FontWeight.Normal,
                fontSize = 45.sp,
                lineHeight = 46.sp,
                letterSpacing = 0.sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = Anton,
                fontWeight = FontWeight.Normal,
                fontSize = 36.sp,
                lineHeight = 38.sp,
                letterSpacing = 0.sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = Anton,
                fontWeight = FontWeight.Normal,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                letterSpacing = 0.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = Anton,
                fontWeight = FontWeight.Normal,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                letterSpacing = 0.sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = Anton,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
            ),
        // Title: Barlow Condensed
        titleLarge =
            TextStyle(
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                letterSpacing = 0.2.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.1.sp,
            ),
        // Body: Inter
        bodyLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.3.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.2.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.3.sp,
            ),
        // Label: Inter SemiBold/Medium
        labelLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
    )

/** Estilos extras de treino (números grandes, tabulares). */
object MalhouText {
    /** Eyebrow/legenda de seção. Escreva em caixa alta. */
    val Eyebrow =
        TextStyle(
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.8.sp,
        )

    /** Número-herói (ex.: 6.100 KG). */
    val NumberHero =
        TextStyle(
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 64.sp,
            lineHeight = 56.sp,
            fontFeatureSettings = "tnum",
        )
    val NumberLarge =
        TextStyle(
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 40.sp,
            fontFeatureSettings = "tnum",
        )
    val Timer =
        TextStyle(
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 72.sp,
            lineHeight = 64.sp,
            fontFeatureSettings = "tnum",
        )
    val SetValue =
        TextStyle(
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 30.sp,
            fontFeatureSettings = "tnum",
        )
}
