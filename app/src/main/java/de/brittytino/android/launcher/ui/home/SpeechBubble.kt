package de.brittytino.android.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CREAM = Color(0xFFFFF4E3)
private val BROWN = Color(0xFF4A2814)

private val TAIL = GenericShape { size, _ ->
    lineTo(size.width, 0f)
    quadraticTo(size.width * 0.55f, size.height * 0.35f, size.width * 0.3f, size.height)
    quadraticTo(size.width * 0.25f, size.height * 0.35f, 0f, 0f)
    close()
}

/**
 * The companion says something. The colors of its fur work in front of every sky.
 *
 * @param tail whether the companion is right below the bubble
 */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, tail: Boolean = true) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text,
            modifier = Modifier
                .widthIn(max = 344.dp)
                .background(CREAM, RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleMedium.copy(
                letterSpacing = 0.sp, lineBreak = LineBreak.Heading
            ),
            fontWeight = FontWeight.Bold,
            color = BROWN,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (tail) Box(Modifier.offset(y = (-1).dp).size(20.dp, 12.dp).background(CREAM, TAIL))
    }
}
