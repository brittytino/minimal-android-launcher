package de.brittytino.android.launcher.ui.mascot

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R

/** The companion explains a screen, looks like [FoxHintView]. */
@Composable
fun FoxHint(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes pose: Int = R.drawable.mascot_idle
) {
    if (!booleanResource(R.bool.fox_hint_visible)) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        // The pictures have a wide margin, hence the scale.
        Image(painterResource(pose), null, Modifier.size(72.dp, 80.dp).scale(1.3f))
        Image(painterResource(R.drawable.fox_bubble_tail), null, Modifier.offset(x = 2.dp))
        Text(
            text,
            Modifier
                .weight(1f)
                .background(colorResource(R.color.fox_cream), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = colorResource(R.color.fox_brown)
        )
    }
}
