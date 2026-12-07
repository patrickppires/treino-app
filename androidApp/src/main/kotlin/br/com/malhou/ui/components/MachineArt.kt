package br.com.malhou.ui.components

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource

/** Android resource name for a mockup: `machine_leg_press45_pl`. See docs/MOCKUPS.md. */
fun mockupResourceName(
    prefix: String,
    id: String,
): String = "${prefix}_${id.lowercase().replace('-', '_')}"

@SuppressLint("DiscouragedApi")
internal fun mockupDrawableId(
    context: Context,
    prefix: String,
    id: String,
): Int = context.resources.getIdentifier(mockupResourceName(prefix, id), "drawable", context.packageName)

/** Shows the machine mockup when it is bundled; otherwise the group glyph. */
@Composable
fun MachineArt(
    machineId: String,
    group: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resId = remember(machineId) { mockupDrawableId(context, "machine", machineId) }
    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    } else {
        MachineGlyph(group = group, modifier = modifier)
    }
}
