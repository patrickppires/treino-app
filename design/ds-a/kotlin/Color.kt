package br.com.malhou.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * Direção A (borracha de piso + fita de sinalização). SÓ TEMA ESCURO no MVP.
 * Hex fixos; sem cor dinâmica (Material You). Contraste AA conferido em contrast.md.
 *
 * REGRA DO AMARELO x SAMU (ver README):
 *  - `fita` (amarelo) = destaque e marca. NUNCA alerta, erro ou sintoma.
 *  - `samu` (vermelho) = SOMENTE sintoma/SAMU 192. Nunca em decoração.
 */
val MalhouDarkColors =
    darkColorScheme(
        primary = Color(0xFF1F6B45),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF0F3F28),
        onPrimaryContainer = Color(0xFFD7EFE3),
        inversePrimary = Color(0xFF8FCBAA),
        secondary = Color(0xFFF1EFE6),
        onSecondary = Color(0xFF141413),
        secondaryContainer = Color(0xFF2F2F2C),
        onSecondaryContainer = Color(0xFFF1EFE6),
        tertiary = Color(0xFFF2C200),
        onTertiary = Color(0xFF141413),
        tertiaryContainer = Color(0xFF3A3000),
        onTertiaryContainer = Color(0xFFF2C200),
        background = Color(0xFF141413),
        onBackground = Color(0xFFF1EFE6),
        surface = Color(0xFF141413),
        onSurface = Color(0xFFF1EFE6),
        surfaceVariant = Color(0xFF2A2A27),
        onSurfaceVariant = Color(0xFFBDB9AB),
        surfaceTint = Color(0xFF1F6B45),
        inverseSurface = Color(0xFFF1EFE6),
        inverseOnSurface = Color(0xFF141413),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF5C1A16),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF8D8A7F),
        outlineVariant = Color(0xFF55534B),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF34342F),
        surfaceDim = Color(0xFF0D0D0C),
        surfaceContainer = Color(0xFF1F1F1D),
        surfaceContainerHigh = Color(0xFF262624),
        surfaceContainerHighest = Color(0xFF2F2F2C),
        surfaceContainerLow = Color(0xFF191918),
        surfaceContainerLowest = Color(0xFF0D0D0C),
    )

/** Cores de domínio que o M3 não tem. */
@Immutable
data class MalhouExtraColors(
    val fita: Color,
    val onFita: Color,
    val fitaContainer: Color,
    val osso: Color,
    val cinza: Color,
    val borracha: Color,
    /** Verde claro para TEXTO e ÍCONE sobre o fundo escuro (o #1F6B45 só serve como preenchimento). */
    val verdeTexto: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    /** Vermelho exclusivo de sintoma/SAMU 192. Não é o `error` do M3 (erro de formulário). */
    val samu: Color,
    val onSamu: Color,
    val samuContainer: Color,
    val onSamuContainer: Color,
    /** Placa verde pressionada (primary escurecido 12%). */
    val primaryPressed: Color = Color(0xFF1B5E3D),
)

val MalhouExtra =
    MalhouExtraColors(
        fita = Color(0xFFF2C200),
        onFita = Color(0xFF141413),
        fitaContainer = Color(0xFF3A3000),
        osso = Color(0xFFF1EFE6),
        cinza = Color(0xFFBDB9AB),
        borracha = Color(0xFF141413),
        verdeTexto = Color(0xFF8FCBAA),
        success = Color(0xFF8ADBA8),
        onSuccess = Color(0xFF05321B),
        successContainer = Color(0xFF14502C),
        onSuccessContainer = Color(0xFFD3F0DE),
        samu = Color(0xFFC9281C),
        onSamu = Color(0xFFFFFFFF),
        samuContainer = Color(0xFF4A0F0C),
        onSamuContainer = Color(0xFFFFDAD6),
    )

val LocalMalhouColors = staticCompositionLocalOf { MalhouExtra }

val MaterialTheme.malhou: MalhouExtraColors
    @Composable
    @ReadOnlyComposable
    get() = LocalMalhouColors.current
