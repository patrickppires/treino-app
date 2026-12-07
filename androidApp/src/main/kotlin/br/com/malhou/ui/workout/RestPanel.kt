package br.com.malhou.ui.workout

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.malhou.R
import br.com.malhou.ui.components.MalhouOutlinedButton
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.workout.SetPlanning

/** What comes after the rest: the exercise and the set suggested for it. */
data class UpNext(
    val label: String?,
    val name: String,
    val setNumber: Int,
    val detail: String,
)

/** Full screen rest: big countdown, ±15 s, skip, what comes next and music controls. */
@Composable
fun RestPanel(
    secondsLeft: Int,
    totalSeconds: Int,
    inBiset: Boolean,
    savedLine: String?,
    upNext: UpNext?,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit,
    onMinimize: () -> Unit,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val accent = MaterialTheme.colorScheme.tertiary
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (savedLine != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(12.dp),
            ) {
                Text(
                    stringResource(R.string.set_saved).uppercase(),
                    style = MalhouText.Eyebrow,
                    color = MaterialTheme.colorScheme.inversePrimary,
                )
                Text(
                    savedLine,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            stringResource(if (inBiset) R.string.rest_title_biset else R.string.rest_title).uppercase(),
            style = MalhouText.Eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
            val fraction = if (totalSeconds > 0) secondsLeft.toFloat() / totalSeconds else 0f
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
                drawArc(track, 0f, 360f, false, style = stroke)
                drawArc(accent, -90f, 360f * fraction.coerceIn(0f, 1f), false, style = stroke)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatClock(secondsLeft),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 64.sp),
                )
                Text(
                    stringResource(R.string.rest_of, formatClock(totalSeconds)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MalhouOutlinedButton(
                onClick = { onAdjust(-SetPlanning.REST_STEP_SECONDS) },
                modifier = Modifier.height(52.dp),
            ) {
                Text(stringResource(R.string.rest_minus), maxLines = 1)
            }
            MalhouOutlinedButton(
                onClick = { onAdjust(SetPlanning.REST_STEP_SECONDS) },
                modifier = Modifier.height(52.dp),
            ) {
                Text(stringResource(R.string.rest_plus), maxLines = 1)
            }
            Button(
                onClick = onSkip,
                modifier = Modifier.height(52.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
            ) { Text(stringResource(R.string.rest_skip), maxLines = 1) }
        }
        Text(
            stringResource(R.string.rest_vibrate_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (upNext != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.up_next_label).uppercase(), style = MalhouText.Eyebrow, color = accent)
                Text(
                    listOfNotNull(upNext.label, upNext.name).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.up_next_detail, upNext.setNumber, upNext.detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        MusicControls()
        MalhouOutlinedButton(onClick = onMinimize, modifier = Modifier.fillMaxWidth().height(PrimaryButtonHeight)) {
            Text(stringResource(R.string.see_whole_workout), maxLines = 1)
        }
    }
}

/**
 * Controls whatever music app is playing, like the buttons on a headset.
 * Needs no permission and no login; it does not know the song name.
 */
@Composable
fun MusicControls(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        Column(Modifier.weight(1f).padding(start = 6.dp)) {
            Text(stringResource(R.string.music_label), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.music_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
        IconButton(onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.music_previous))
        }
        FilledIconButton(onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.music_play_pause))
        }
        IconButton(onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) {
            Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.music_next))
        }
    }
}

private fun sendMediaKey(
    context: Context,
    code: Int,
) {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val time = SystemClock.uptimeMillis()
    audio.dispatchMediaKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0))
    audio.dispatchMediaKeyEvent(KeyEvent(time, time, KeyEvent.ACTION_UP, code, 0))
}
