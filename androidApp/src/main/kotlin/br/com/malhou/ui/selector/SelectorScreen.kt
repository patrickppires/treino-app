package br.com.malhou.ui.selector

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Machine
import br.com.malhou.ui.components.MachineArt
import kotlinx.coroutines.launch

@Composable
fun SelectorScreen(
    gymName: String,
    state: SelectorUiState?,
    onSwipe: (Machine, Boolean) -> Unit,
    onUndo: () -> Unit,
    onReview: () -> Unit,
    onSamu: () -> Unit = {},
) {
    if (state == null) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Button(
            onClick = onSamu,
            colors =
                androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
        ) { Text(stringResource(R.string.samu_chip)) }
        Text(
            stringResource(R.string.progress_count, state.decided, state.total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(gymName, style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.selector_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val current = state.pending.firstOrNull()
            if (current == null) {
                Text(
                    stringResource(R.string.selector_done),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
            } else {
                SwipeCard(machine = current, onSwiped = { has -> onSwipe(current, has) })
            }
        }
        Spacer(Modifier.height(12.dp))
        val current = state.pending.firstOrNull()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { current?.let { onSwipe(it, false) } },
                enabled = current != null,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.nao_tenho)) }
            Button(
                onClick = { current?.let { onSwipe(it, true) } },
                enabled = current != null,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.tenho)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onUndo, enabled = state.canUndo) {
                Text(stringResource(R.string.desfazer))
            }
            TextButton(onClick = onReview) {
                Text(stringResource(R.string.ver_lista))
            }
        }
    }
}

@Composable
private fun SwipeCard(
    machine: Machine,
    onSwiped: (Boolean) -> Unit,
) {
    val offset = remember(machine.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val threshold = with(LocalDensity.current) { 96.dp.toPx() }
    val travel = with(LocalDensity.current) { 520.dp.toPx() }
    var flying by remember(machine.id) { mutableStateOf(false) }

    fun fling(hasMachine: Boolean) {
        if (flying) return
        flying = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            offset.animateTo(if (hasMachine) travel else -travel, tween(180))
            onSwiped(hasMachine)
        }
    }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offset.value
                    rotationZ = (offset.value / 36f).coerceIn(-12f, 12f)
                }
                .pointerInput(machine.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offset.value > threshold -> fling(true)
                                    offset.value < -threshold -> fling(false)
                                    else -> offset.animateTo(0f)
                                }
                            }
                        },
                        onHorizontalDrag = { change, drag ->
                            if (change.positionChange() != androidx.compose.ui.geometry.Offset.Zero) {
                                change.consume()
                            }
                            scope.launch { offset.snapTo(offset.value + drag) }
                        },
                    )
                },
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
    ) {
        Box(Modifier.padding(24.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                MachineArt(
                    machineId = machine.id,
                    group = machine.grupoSeletor,
                    contentDescription = machine.nome,
                    modifier = Modifier.size(180.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    machine.grupoSeletor,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    machine.nome,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    machine.categoria,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val label =
                when {
                    offset.value > 24f -> stringResource(R.string.tenho)
                    offset.value < -24f -> stringResource(R.string.nao_tenho)
                    else -> null
                }
            if (label != null) {
                Text(
                    label,
                    modifier =
                        Modifier
                            .align(if (offset.value > 0f) Alignment.TopStart else Alignment.TopEnd)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
