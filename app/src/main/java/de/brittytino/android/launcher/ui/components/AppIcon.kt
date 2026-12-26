package de.brittytino.android.launcher.ui.components

import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.preferences.LauncherPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Icons are immutable, an updated app has a new one. */
private val icons = LruCache<Pair<Drawable, Int>, ImageBitmap>(128)

private val GRAY = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Drawing an icon takes a few milliseconds, too long for a list which is being scrolled. */
@Composable
fun DrawableIcon(drawable: Drawable?, modifier: Modifier = Modifier, size: Dp = 44.dp, tinted: Boolean = false) {
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val bitmap by produceState(drawable?.let { icons.get(it to pixels) }, drawable, pixels) {
        if (drawable == null) {
            value = null
            return@produceState
        }
        val key = drawable to pixels
        value = icons.get(key) ?: withContext(Dispatchers.Default) {
            // the original may be drawn by somebody else at the same time
            (drawable.constantState?.newDrawable()?.mutate() ?: drawable)
                .toBitmap(pixels, pixels).asImageBitmap()
        }.also { icons.put(key, it) }
    }
    val monochrome by preference { LauncherPreferences.theme().monochromeIcons() }
    Box(modifier.size(size)) {
        bitmap?.let { Image(it, null, Modifier.size(size), colorFilter = if (monochrome && !tinted) GRAY else null) }
    }
}

@Composable
fun AppIcon(app: AbstractDetailedAppInfo, modifier: Modifier = Modifier, size: Dp = 44.dp) =
    DrawableIcon(app.getIcon(LocalContext.current), modifier, size)

/** A symbol of the launcher, in the color of the theme. */
@Composable
fun TintedDrawable(drawable: Drawable?, size: Dp = 24.dp, color: Color = MaterialTheme.colorScheme.primary) {
    if (drawable == null) return
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val bitmap = remember(drawable, pixels) { drawable.toBitmap(pixels, pixels).asImageBitmap() }
    Icon(bitmap, null, Modifier.size(size), tint = color)
}
