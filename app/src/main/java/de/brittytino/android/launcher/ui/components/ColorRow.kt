package de.brittytino.android.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import de.brittytino.android.launcher.R

private val PALETTE = listOf(
    0xFFFFFFFF, 0xFFFFF1DC, 0xFFFFC857, 0xFFFF9A4D, 0xFFFF8F9C, 0xFFB9CBFF, 0xFF7FE0D6, 0xFFA8E08A, 0xFF14233A, 0xFF000000
).map { it.toInt() }

private fun Int.hex() = "#%08X".format(this)

@Composable
fun ColorRow(title: String, color: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    FoxRow(
        title, Modifier.clickable { open = true }, color.hex(),
        trailing = {
            Box(Modifier.size(32.dp).background(Color(color), CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
        }
    )
    if (open) ColorDialog(color, { open = false }) {
        open = false
        onChange(it)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorDialog(initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var color by remember { mutableIntStateOf(initial) }
    var text by remember { mutableStateOf(initial.hex()) }
    fun choose(value: Int) {
        color = value
        text = value.hex()
    }
    FoxDialog(
        stringResource(R.string.dialog_choose_color_title), onDismiss, fox = false,
        onConfirm = { onConfirm(color) }
    ) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).background(Color(color), RoundedCornerShape(18.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PALETTE.forEach {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color(it))
                        .border(if (it == color) 3.dp else 1.dp, if (it == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { choose(it) }
                        .semantics { contentDescription = it.hex() }
                )
            }
        }
        Column(Modifier.fillMaxWidth()) {
            Channel(R.string.dialog_select_color_red, color, 16) { choose(it) }
            Channel(R.string.dialog_select_color_green, color, 8) { choose(it) }
            Channel(R.string.dialog_select_color_blue, color, 0) { choose(it) }
            Channel(R.string.dialog_select_color_alpha, color, 24) { choose(it) }
        }
        val valid = runCatching { text.trim().toColorInt() }.isSuccess
        FoxTextField(
            text,
            {
                text = it
                runCatching { it.trim().toColorInt() }.onSuccess { parsed -> color = parsed }
            },
            label = stringResource(R.string.dialog_select_color_color_hex),
            error = if (valid) null else stringResource(R.string.color_invalid)
        )
    }
}

@Composable
private fun Channel(label: Int, color: Int, shift: Int, onChange: (Int) -> Unit) {
    Text(
        stringResource(label), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Slider(
        (color ushr shift and 0xFF).toFloat(),
        { onChange(color and (0xFF shl shift).inv() or (it.toInt() shl shift)) },
        valueRange = 0f..255f
    )
}
