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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import de.brittytino.android.launcher.preferences.theme.Font as SelectedFont
import android.app.Activity
import androidx.core.os.ConfigurationCompat
import androidx.core.view.WindowCompat

/** Default theme: a clear night, lit by a warm fox. Keep in sync with colorThemeDefault in styles.xml. */
private val NightColors = darkColorScheme(
    primary = Color(0xFFFF9D5C),
    onPrimary = Color(0xFF351400),
    primaryContainer = Color(0xFF5B2D10),
    onPrimaryContainer = Color(0xFFFFDCC5),
    secondary = Color(0xFF6FD3DC),
    onSecondary = Color(0xFF00363B),
    secondaryContainer = Color(0xFF22496A),
    onSecondaryContainer = Color(0xFFDDEEFF),
    // everything that was earned is golden
    tertiary = Color(0xFFFFD05A),
    onTertiary = Color(0xFF3A2B00),
    tertiaryContainer = Color(0xFF6B5216),
    onTertiaryContainer = Color(0xFFFFF1CC),
    background = Color(0xFF101B30),
    onBackground = Color(0xFFF3F6FC),
    surface = Color(0xFF1A2946),
    onSurface = Color(0xFFF3F6FC),
    surfaceVariant = Color(0xFF243659),
    onSurfaceVariant = Color(0xFFB1C0DA),
    surfaceContainerHigh = Color(0xFF243659),
    surfaceContainerHighest = Color(0xFF2B3F66),
    outline = Color(0xFF6379A3),
    outlineVariant = Color(0xFF2F436B),
    error = Color(0xFFFF9196),
    onError = Color(0xFF4A0008)
)

/** Pure black for OLED screens. */
private val BlackColors = NightColors.copy(
    background = Color.Black,
    surface = Color(0xFF0F1828)
)

private val DayColors = lightColorScheme(
    primary = Color(0xFFB8470B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC5),
    onPrimaryContainer = Color(0xFF351400),
    secondary = Color(0xFF006D77),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCBE4FA),
    onSecondaryContainer = Color(0xFF0B2A45),
    tertiary = Color(0xFF7F5B00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE3A0),
    onTertiaryContainer = Color(0xFF2B1F00),
    background = Color(0xFFE6F1FB),
    onBackground = Color(0xFF14233A),
    surface = Color.White,
    onSurface = Color(0xFF14233A),
    surfaceVariant = Color(0xFFD7E6F5),
    onSurfaceVariant = Color(0xFF475B7A),
    surfaceContainerHigh = Color(0xFFD7E6F5),
    surfaceContainerHighest = Color(0xFFCBDDF0),
    outline = Color(0xFF7288A8),
    outlineVariant = Color(0xFFC3D5E8),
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
        !effectiveDarkTheme -> DayColors
        themePreference == ColorTheme.DARK -> BlackColors
        else -> NightColors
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
    MaterialTheme(colorScheme = NightColors, typography = launcherTypography(), content = content)
}

private val NUNITO = FontFamily(
    Font(R.font.nunito_medium, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_extrabold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold)
)
private val FREDOKA = FontFamily(Font(R.font.fredoka_semibold, FontWeight.ExtraBold))

/** The other languages have letters which Fredoka doesn't contain. */
private val FREDOKA_LANGUAGES = setOf("en", "de", "es", "fr", "it", "nl", "pt")

@Composable
private fun launcherTypography(): Typography {
    // Map selected launcher font to a Compose FontFamily so Compose UI reflects the chosen font
    val selected = LauncherPreferences.theme().font()
    val fontFamily = when (selected) {
        SelectedFont.INTER -> FontFamily(Font(R.font.inter))
        SelectedFont.MONTSERRAT -> FontFamily(Font(R.font.montserrat))
        SelectedFont.LATO -> FontFamily(Font(R.font.lato))
        SelectedFont.NOTO_SANS -> FontFamily(Font(R.font.noto_sans))
        SelectedFont.FOX, SelectedFont.NUNITO -> NUNITO
        else -> FontFamily.Default
    }
    val headings = if (selected == SelectedFont.FOX &&
        LocalConfiguration.current.let(ConfigurationCompat::getLocales)[0]?.language in FREDOKA_LANGUAGES
    ) FREDOKA else fontFamily

    // Build a typography that uses the selected family for main text styles
    val baseTypo = Typography()
    return baseTypo.copy(
        displayLarge = baseTypo.displayLarge.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
        displayMedium = baseTypo.displayMedium.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
        displaySmall = baseTypo.displaySmall.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
        headlineLarge = baseTypo.headlineLarge.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
        headlineMedium = baseTypo.headlineMedium.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
        headlineSmall = baseTypo.headlineSmall.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
        titleLarge = baseTypo.titleLarge.copy(fontFamily = headings, fontWeight = FontWeight.ExtraBold),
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
        shape = RoundedCornerShape(24.dp)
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
