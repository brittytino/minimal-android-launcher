package de.brittytino.android.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import de.brittytino.android.launcher.ui.home.Landscape

/** Small versions of the home screen to choose from. */
@Composable
fun WallpaperPicker(selected: FoxWallpaper, onSelect: (FoxWallpaper) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // the names have to fit below the pictures
        FoxWallpaper.entries.chunked(if (LocalDensity.current.fontScale > 1.2f) 2 else 3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { WallpaperPreview(it, it == selected, Modifier.weight(1f)) { onSelect(it) } }
            }
        }
    }
}

@Composable
private fun WallpaperPreview(wallpaper: FoxWallpaper, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.clip(shape).selectable(selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.62f)
                .clip(shape)
                .background(colors.surfaceVariant)
                .border(if (selected) 3.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, shape)
                .padding(if (selected) 3.dp else 1.dp)
                .clip(shape)
        ) {
            if (wallpaper == FoxWallpaper.PHONE) {
                Icon(
                    Icons.Rounded.Wallpaper, null, Modifier.align(Alignment.Center).size(34.dp).offset(y = (-14).dp),
                    tint = colors.onSurfaceVariant
                )
            } else {
                Landscape(wallpaper, 0.82f)
            }
            Image(
                painterResource(R.drawable.mascot_idle), null,
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.62f).aspectRatio(0.9f).padding(bottom = 6.dp)
            )
            if (selected) {
                Icon(
                    Icons.Rounded.Check, null,
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp)
                        .background(colors.primary, CircleShape).padding(3.dp),
                    tint = colors.onPrimary
                )
            }
        }
        Text(
            stringResource(wallpaper.label),
            Modifier.padding(vertical = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center
        )
    }
}
