package de.brittytino.android.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.isSystemInDarkTheme
import de.brittytino.android.launcher.preferences.theme.ColorTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import android.app.Activity
import androidx.core.view.WindowCompat

/** Default theme. Keep in sync with colorThemeDefault in styles.xml. */
private val InkColors = darkColorScheme(
    primary = Color(0xFF7DF0D0),
    onPrimary = Color(0xFF03231B),
    primaryContainer = Color(0xFF16453A),
    onPrimaryContainer = Color(0xFFB9FBE8),
    secondary = Color(0xFF93A7C4),
    onSecondary = Color(0xFF0C1420),
    secondaryContainer = Color(0xFF1D2637),
    onSecondaryContainer = Color(0xFFD5DFF0),
    // everything that was earned glows in the tertiary color
    tertiary = Color(0xFFFFB664),
    onTertiary = Color(0xFF2E1800),
    background = Color(0xFF080B12),
    onBackground = Color(0xFFEEF2F8),
    surface = Color(0xFF11161F),
    onSurface = Color(0xFFEEF2F8),
    surfaceVariant = Color(0xFF1A212E),
    onSurfaceVariant = Color(0xFFA9B4C6),
    surfaceContainerHigh = Color(0xFF1A212E),
    outline = Color(0xFF465268),
    outlineVariant = Color(0xFF29323F),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF3A0309)
)

/** Pure black for OLED screens. */
private val BlackColors = InkColors.copy(
    background = Color.Black,
    surface = Color(0xFF0C0F14)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF00705A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBDF3E3),
    onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF4C5D78),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE5F2),
    onSecondaryContainer = Color(0xFF0C1420),
    tertiary = Color(0xFFA85800),
    onTertiary = Color.White,
    background = Color(0xFFF2F5F9),
    onBackground = Color(0xFF10151E),
    surface = Color.White,
    onSurface = Color(0xFF10151E),
    surfaceVariant = Color(0xFFE4EAF2),
    onSurfaceVariant = Color(0xFF4A5568),
    surfaceContainerHigh = Color(0xFFE4EAF2),
    outline = Color(0xFF8592A6),
    outlineVariant = Color(0xFFCBD4E0),
    error = Color(0xFFB3202E),
    onError = Color.White
)

@Composable
fun SettingsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val themePreference = LauncherPreferences.theme().colorTheme()
    val effectiveDarkTheme = when (themePreference) {
        ColorTheme.LIGHT -> false
        ColorTheme.DARK -> true
        ColorTheme.DEFAULT -> true
        else -> darkTheme
    }

    val colorScheme = when {
        !effectiveDarkTheme -> LightColors
        themePreference == ColorTheme.DARK -> BlackColors
        else -> InkColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.let {
                val insetsController = WindowCompat.getInsetsController(it, view)
                insetsController.isAppearanceLightStatusBars = !effectiveDarkTheme
                insetsController.isAppearanceLightNavigationBars = !effectiveDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = launcherTypography(),
        content = content
    )
}

/** Always dark, for content which floats on top of the scene or the wallpaper. */
@Composable
fun SceneTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = InkColors, typography = launcherTypography(), content = content)
}

@Composable
private fun launcherTypography(): Typography {
    // Map selected launcher font to a Compose FontFamily so Compose UI reflects the chosen font
    val selected = LauncherPreferences.theme().font()
    val fontFamily = when (selected) {
        de.brittytino.android.launcher.preferences.theme.Font.INTER -> FontFamily(Font(R.font.inter))
        de.brittytino.android.launcher.preferences.theme.Font.MONTSERRAT -> FontFamily(Font(R.font.montserrat))
        de.brittytino.android.launcher.preferences.theme.Font.LATO -> FontFamily(Font(R.font.lato))
        de.brittytino.android.launcher.preferences.theme.Font.NOTO_SANS -> FontFamily(Font(R.font.noto_sans))
        else -> FontFamily.Default
    }

    // Build a typography that uses the selected family for main text styles
    val baseTypo = Typography()
    return baseTypo.copy(
        displayLarge = baseTypo.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = baseTypo.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = baseTypo.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = baseTypo.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = baseTypo.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = baseTypo.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = baseTypo.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = baseTypo.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = baseTypo.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = baseTypo.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = baseTypo.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = baseTypo.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = baseTypo.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = baseTypo.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = baseTypo.labelSmall.copy(fontFamily = fontFamily)
    )
}

@Composable
fun SettingsScaffold(content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(0.dp), // Items handle their own padding usually, or add here
            content = content
        )
    }
}

@Composable
fun SettingsItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = textColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (action != null) {
            action()
        } else if (onClick != null) {
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange
    )
}

@Composable
fun IconArrow() {
    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}
