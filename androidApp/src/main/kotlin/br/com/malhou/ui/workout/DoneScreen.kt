package br.com.malhou.ui.workout

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import br.com.malhou.R
import br.com.malhou.ui.components.MalhouOutlinedButton
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.components.ZebraStripe
import java.io.File
import java.text.NumberFormat
import java.util.Locale

/** What the end-of-workout screen and the share card show. */
data class DoneUi(
    val routineLabel: String?,
    val dateLabel: String,
    val minutes: Int,
    val volumeKg: Double,
    val setCount: Int,
    val exerciseCount: Int,
    val gymName: String,
    val nextLabel: String?,
)

@Composable
fun DoneScreen(
    done: DoneUi,
    onHome: () -> Unit,
) {
    val context = LocalContext.current
    var hideLoads by remember { mutableStateOf(false) }
    val texts = ShareTexts.from(context, done)
    val card = remember(done, hideLoads) { renderShareCard(done, texts, hideLoads) }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        ZebraStripe()
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.done_title).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            if (done.nextLabel != null) {
                Text(
                    done.nextLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.inversePrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Image(
                bitmap = card.asImageBitmap(),
                contentDescription = texts.summary(hideLoads),
                modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(9f / 16f),
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = hideLoads, onCheckedChange = { hideLoads = it })
                Text(stringResource(R.string.share_hide_loads), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MalhouOutlinedButton(onClick = onHome, modifier = Modifier.weight(1f).height(PrimaryButtonHeight)) {
                Text(stringResource(R.string.done_home), maxLines = 1)
            }
            Button(
                onClick = { shareCard(context, card, texts.summary(hideLoads)) },
                modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
            ) { Text(stringResource(R.string.done_share), maxLines = 1) }
        }
    }
}

/** Labels resolved once, so the card can be drawn without Compose. */
class ShareTexts(
    val title: String,
    val minutes: String,
    val duration: String,
    val volume: String,
    val volumeUnit: String,
    val sets: String,
    val exercises: String,
    val date: String,
    val gym: String,
) {
    fun summary(hideLoads: Boolean): String =
        listOfNotNull(
            title,
            "$minutes $duration",
            if (hideLoads) null else "$volume $volumeUnit",
            "$sets séries",
        ).joinToString(" · ")

    companion object {
        fun from(
            context: Context,
            done: DoneUi,
        ): ShareTexts =
            ShareTexts(
                title = done.routineLabel ?: context.getString(R.string.share_free_workout),
                minutes = context.getString(R.string.done_minutes, done.minutes),
                duration = context.getString(R.string.done_duration),
                volume = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR")).format(done.volumeKg.toLong()),
                volumeUnit = context.getString(R.string.done_volume),
                sets = done.setCount.toString(),
                exercises = done.exerciseCount.toString(),
                date = done.dateLabel,
                gym = done.gymName,
            )
    }
}

/** Story-sized (9:16) card drawn with the brand colors. */
fun renderShareCard(
    done: DoneUi,
    texts: ShareTexts,
    hideLoads: Boolean,
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(0xFF0D0D0C.toInt())
    val stripe = Paint().apply { color = 0xFFF2C200.toInt() }
    var x = -40f
    while (x < w) {
        val path = android.graphics.Path()
        path.moveTo(x, 36f)
        path.lineTo(x + 36f, 0f)
        path.lineTo(x + 72f, 0f)
        path.lineTo(x + 36f, 36f)
        path.close()
        c.drawPath(path, stripe)
        x += 72f
    }
    val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

    fun paint(
        size: Float,
        color: Long,
        face: Typeface = bold,
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color.toInt()
        typeface = face
    }
    val bone = 0xFFF1EFE6
    val gray = 0xFFBDB9AB
    val yellow = 0xFFF2C200
    c.drawText("MALHOU · ${texts.date.uppercase()}", 90f, 200f, paint(44f, yellow))
    var y = 360f
    wrap(texts.title.uppercase(), paint(140f, bone), w - 180f).forEach { line ->
        c.drawText(line, 90f, y, paint(140f, bone))
        y += 150f
    }
    y += 80f
    val stats =
        listOfNotNull(
            texts.minutes to texts.duration,
            if (hideLoads) null else texts.volume to texts.volumeUnit,
            texts.sets to "séries",
            texts.exercises to "exercícios",
        )
    stats.chunked(2).forEach { row ->
        row.forEachIndexed { i, (value, label) ->
            val left = 90f + i * 460f
            c.drawText(value, left, y, paint(110f, bone))
            c.drawText(label, left, y + 60f, paint(40f, gray, Typeface.DEFAULT))
        }
        y += 260f
    }
    val green = Paint().apply { color = 0xFF2F2F2C.toInt() }
    c.drawRect(90f, h - 230f, w - 90f, h - 228f, green)
    c.drawText(texts.gym, 90f, h - 150f, paint(44f, gray, Typeface.DEFAULT))
    return bmp
}

private fun wrap(
    text: String,
    paint: Paint,
    max: Float,
): List<String> {
    val lines = mutableListOf<String>()
    var current = ""
    text.split(" ").forEach { word ->
        val next = if (current.isEmpty()) word else "$current $word"
        if (paint.measureText(next) <= max || current.isEmpty()) {
            current = next
        } else {
            lines += current
            current = word
        }
    }
    if (current.isNotEmpty()) lines += current
    return lines.take(3)
}

private fun shareCard(
    context: Context,
    card: Bitmap,
    text: String,
) {
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "malhou-treino.png")
    file.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser)))
}
