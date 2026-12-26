package de.brittytino.android.launcher.ui.components

import android.text.method.LinkMovementMethod
import android.util.TypedValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.HtmlCompat
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.theme.Font
import androidx.appcompat.widget.AppCompatTextView

/** Long texts with links and headings. */
@Composable
fun HtmlText(html: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface.toArgb()
    val link = MaterialTheme.colorScheme.primary.toArgb()
    AndroidView(
        factory = {
            AppCompatTextView(it).apply {
                movementMethod = LinkMovementMethod.getInstance()
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setLineSpacing(0f, 1.15f)
                // the activity may use the font of the clock
                if (LauncherPreferences.theme().font() == Font.FOX) {
                    typeface = ResourcesCompat.getFont(it, R.font.nunito_medium)
                }
                text = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT)
            }
        },
        modifier,
        update = {
            it.setTextColor(color)
            it.setLinkTextColor(link)
        }
    )
}
