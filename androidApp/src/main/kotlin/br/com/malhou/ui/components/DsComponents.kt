package br.com.malhou.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.malhou.R
import br.com.malhou.ui.theme.MalhouShape
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.ui.theme.MalhouTheme
import br.com.malhou.ui.theme.Space
import br.com.malhou.ui.theme.malhou

/* ============================================================
 * TEXTURA E FAIXA
 * ============================================================ */

/** Fundo de borracha: cor base + grão WebP (128x128, 6 KB) em tile. Use 1x por tela, no nível da raiz. */
fun Modifier.rubberFloor(): Modifier =
    composed {
        val grain = ImageBitmap.imageResource(R.drawable.tex_borracha)
        val brush = remember(grain) { ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated)) }
        background(MaterialTheme.malhou.borracha).drawBehind { drawRect(brush) }
    }

/**
 * Faixa zebrada decorativa (VectorDrawable, 1,5 KB). Altura 9dp.
 * PROIBIDA em telas de sintoma, SAMU e bloqueio de menor.
 */
@Composable
fun ZebraStripe(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.faixa_zebrada),
        contentDescription = null,
        modifier = modifier.fillMaxWidth().height(9.dp),
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopStart,
    )
}

/** Anel de foco do teclado/D-pad: 2dp osso. */
@Composable
private fun Modifier.focusRing(
    source: MutableInteractionSource,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier {
    val focused by source.collectIsFocusedAsState()
    return if (focused) border(2.dp, MaterialTheme.malhou.osso, shape) else this
}

/* ============================================================
 * CTA / PLACA VERDE CHANFRADA
 * Estados: normal=primary | pressionado=primaryPressed | desabilitado=surfaceContainerHighest + 38% | foco=anel osso 2dp
 * ============================================================ */

@Composable
fun PlateCta(
    kicker: String,
    title: String,
    subtitle: String,
    letter: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val container =
        when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
            pressed -> MaterialTheme.malhou.primaryPressed
            else -> MaterialTheme.colorScheme.primary
        }
    val content =
        if (enabled) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface.copy(
                alpha = 0.38f,
            )
        }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 170.dp)
            .clip(MalhouShape.Plate)
            .background(container)
            .focusRing(source, MalhouShape.Plate)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        // Letra do treino em contorno (decorativa)
        Text(
            letter,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 120.sp, lineHeight = 120.sp),
            color = content.copy(alpha = 0.25f),
            modifier = Modifier.align(Alignment.TopEnd).semantics { contentDescription = "" },
        )
        // Coluna (não posições fixas): título em 2 linhas ou fonte grande empurram o subtítulo para baixo.
        Column(Modifier.fillMaxWidth()) {
            Text(kicker.uppercase(), style = MalhouText.Eyebrow, color = content.copy(alpha = 0.9f))
            Spacer(Modifier.height(8.dp))
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, lineHeight = 50.sp),
                color = content,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "→",
                    style = MaterialTheme.typography.titleLarge,
                    color = content,
                    modifier = Modifier.padding(start = 12.dp, end = 14.dp),
                )
            }
        }
    }
}

/* ============================================================
 * CARD DE PRÓXIMO TREINO e CARD DE ÚLTIMO REGISTRO
 * Sem fundo de card branco: filete + tipografia sobre a borracha.
 * Estados: normal | pressionado=surfaceContainer | desabilitado=38% | foco=anel osso
 * ============================================================ */

@Composable
fun NextWorkoutCard(
    eyebrow: String,
    title: String,
    stats: List<Pair<String, String>>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Column(
        modifier
            .fillMaxWidth()
            .background(if (pressed) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
            .focusRing(source, MalhouShape.Card)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .drawBehind {
                drawLine(
                    Color(0xFFF1EFE6),
                    start = androidx.compose.ui.geometry.Offset.Zero,
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 3.dp.toPx(),
                )
            }
            .padding(top = 8.dp, bottom = 8.dp),
    ) {
        Text(eyebrow.uppercase(), style = MalhouText.Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 42.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            stats.forEach { (n, label) ->
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(n, style = MalhouText.SetValue, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Último registro: número-herói em AMARELO (destaque de marca, nunca alerta). */
@Composable
fun LastRecordCard(
    eyebrow: String,
    value: String,
    unit: String,
    detail: List<String>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column {
            Text(eyebrow.uppercase(), style = MalhouText.Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MalhouText.NumberHero, color = MaterialTheme.malhou.fita)
                Spacer(Modifier.width(4.dp))
                Text(unit, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            detail.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/* ============================================================
 * ETIQUETA DA IA (amarelo de marca, chanfro embaixo à esquerda)
 * Texto fixo: "Sugestão de treino gerada por IA" / "De caráter geral".
 * Sem promessa de resultado e sem os termos proibidos da interface.
 * ============================================================ */

@Composable
fun AiTag(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val container =
        when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
            pressed -> Color(0xFFD9AC00) // fita 10% mais escura
            else -> MaterialTheme.malhou.fita
        }
    val content = if (enabled) MaterialTheme.malhou.onFita else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Box(
        modifier
            .fillMaxWidth()
            .clip(MalhouShape.Tag)
            .background(container)
            .focusRing(source, MalhouShape.Tag)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
    ) {
        Column(Modifier.padding(end = 52.dp)) {
            Text(
                "SUGESTÃO DE TREINO · IA",
                style = MalhouText.Eyebrow.copy(fontWeight = FontWeight.Bold),
                color = content,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Sugestão de treino gerada por IA".uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 31.sp),
                color = content,
            )
            Spacer(Modifier.height(6.dp))
            Text("De caráter geral. Toque para começar.", style = MaterialTheme.typography.labelLarge, color = content)
        }
        Box(
            Modifier.align(Alignment.BottomEnd).size(40.dp).background(MaterialTheme.malhou.borracha),
            contentAlignment = Alignment.Center,
        ) { Text("→", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.malhou.fita) }
    }
}

/* ============================================================
 * BOTTOM NAV (Treino, Histórico, Máquinas, Perfil)
 * Item ativo: barra verde de 6dp + rótulo osso. Inativo: barra cinza de 4dp.
 * ============================================================ */

data class NavItem(val label: String, val route: String)

@Composable
fun MalhouBottomNav(
    items: List<NavItem>,
    selectedRoute: String,
    onSelect: (NavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest).navigationBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.malhou.osso))
        Row(Modifier.fillMaxWidth().height(66.dp)) {
            items.forEach { item ->
                val on = item.route == selectedRoute
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(item) })
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(if (on) 34.dp else 22.dp)
                            .height(if (on) 6.dp else 4.dp)
                            .background(
                                if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        item.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color =
                            if (on) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
            }
        }
    }
}

/* ============================================================
 * BOTÃO SINTOMA / SAMU 192
 * ÚNICO componente com forma de pílula e ícone de telefone. Vermelho próprio (samu).
 * Não compartilha bloco, linha ou cartão com amarelo. Alvo de 48dp.
 * Estados: normal=samu | pressionado=samu 85% + anel osso | desabilitado: não existe (sempre ativo) | foco=anel osso 2dp
 * ============================================================ */

@Composable
fun SamuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    compact: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val container = if (pressed) MaterialTheme.malhou.samu.copy(alpha = 0.85f) else MaterialTheme.malhou.samu
    Row(
        modifier
            .defaultMinSize(minHeight = if (large) 56.dp else 48.dp)
            .clip(MalhouShape.Samu)
            .background(container)
            .focusRing(source, MalhouShape.Samu)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Ligar para o SAMU, telefone 192" }
            .padding(horizontal = if (large) 24.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            Icons.Filled.Call,
            contentDescription = null,
            tint = MaterialTheme.malhou.onSamu,
            modifier = Modifier.size(if (large) 24.dp else 18.dp),
        )
        Text(
            when {
                large -> "Ligar 192"
                compact -> "192"
                else -> "SAMU 192"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.malhou.onSamu,
        )
    }
}

/* ============================================================
 * SELO CONSERVADOR (neutro: osso sobre cinza escuro, ícone de escudo; sem amarelo, sem vermelho)
 * ============================================================ */

@Composable
fun ConservadorBadge(modifier: Modifier = Modifier) {
    Row(
        modifier
            .border(1.dp, MaterialTheme.malhou.osso, MalhouShape.Card)
            .background(MaterialTheme.colorScheme.secondaryContainer, MalhouShape.Card)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            Icons.Filled.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(14.dp),
        )
        Text("CONSERVADOR", style = MalhouText.Eyebrow, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/* ============================================================
 * CHIP FÁCIL / OK / DIFÍCIL (FilterChip M3, 48dp de toque, selecionado = osso sobre cinza + ✓)
 * Sem cor semântica: "Difícil" NÃO é vermelho.
 * ============================================================ */

enum class Effort(val label: String) { Facil("Fácil"), Ok("Ok"), Dificil("Difícil") }

@Composable
fun EffortChips(
    selected: Effort?,
    onSelect: (Effort) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Effort.values().forEach { e ->
            FilterChip(
                selected = selected == e,
                onClick = { onSelect(e) },
                label = {
                    Text(
                        e.label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                shape = MalhouShape.Card,
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected == e,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.malhou.osso,
                        borderWidth = 1.dp,
                        selectedBorderWidth = 2.dp,
                    ),
            )
        }
    }
}

/* ============================================================
 * TIMER DE DESCANSO
 * Número Barlow 72sp tabular em osso; nunca amarelo nem vermelho (não é alerta).
 * Ações: −15 s, +15 s, Pular (TextButton de 48dp). Leitor de tela: anunciar a cada 15 s, não a cada segundo.
 * ============================================================ */

@Composable
fun RestTimer(
    secondsLeft: Int,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mm = secondsLeft / 60
    val ss = secondsLeft % 60
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("DESCANSO", style = MalhouText.Eyebrow, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(
            "%d:%02d".format(mm, ss),
            style = MalhouText.Timer,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.semantics { contentDescription = "Descanso, faltam $mm minutos e $ss segundos" },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { onAdjust(-15) },
            ) { Text("−15 s", color = MaterialTheme.colorScheme.onPrimaryContainer) }
            TextButton(
                onClick = { onAdjust(15) },
            ) { Text("+15 s", color = MaterialTheme.colorScheme.onPrimaryContainer) }
            TextButton(onClick = onSkip) { Text("Pular", color = MaterialTheme.colorScheme.onPrimaryContainer) }
        }
    }
}

/* ============================================================
 * EXEMPLO DE HOME (use como referência de composição; dados de exemplo)
 * ============================================================ */

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun HomePreview() {
    MalhouTheme {
        Column(Modifier.fillMaxSize().rubberFloor()) {
            ZebraStripe()
            Column(
                Modifier.weight(1f).padding(horizontal = Space.screen),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            "QUARTA, 2 DE DEZEMBRO",
                            style = MalhouText.Eyebrow,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "BORA, USUÁRIO",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "DADOS DE EXEMPLO",
                            style = MalhouText.Eyebrow,
                            color = MaterialTheme.malhou.borracha,
                            modifier =
                                Modifier.background(
                                    MaterialTheme.malhou.cinza,
                                ).padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    SamuButton(onClick = {})
                }
                PlateCta("Superior B em andamento", "Continuar\ntreino", "Remada sentada · série 2 de 3", "B", {})
                NextWorkoutCard(
                    "Próximo treino",
                    "Inferior A · Qui",
                    listOf("4" to "exercícios", "50" to "min", "12" to "séries"),
                    {},
                )
                LastRecordCard(
                    "Último registro · exemplo",
                    "6.100",
                    "KG",
                    listOf("Superior A", "Ontem · 48 min", "13 séries"),
                )
                AiTag({})
            }
            MalhouBottomNav(
                listOf(
                    NavItem("Treino", "t"),
                    NavItem("Histórico", "h"),
                    NavItem("Máquinas", "m"),
                    NavItem("Perfil", "p"),
                ),
                "t",
                {
                },
            )
        }
    }
}
