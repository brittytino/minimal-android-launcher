package de.brittytino.android.launcher.ui.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

private val EDGE = 6.dp
private val SHAPE = RoundedCornerShape(22.dp)

/** A solid button with a visible edge, which is pressed into the screen. */
@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = contentColorFor(color),
    content: @Composable BoxScope.() -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    Box(
        modifier
            .widthIn(max = 420.dp)
            // two lines fit if the text is large
            .height(62.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f))
            .clip(SHAPE)
            .clickable(interactions, indication = null, enabled, role = Role.Button, onClick = onClick)
    ) {
        TactileSurface(pressed || !enabled, if (enabled) color else MaterialTheme.colorScheme.surfaceVariant) {
            CompositionLocalProvider(
                LocalContentColor provides
                        if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                ProvideTextStyle(
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                ) { content() }
            }
        }
    }
}

/** The look of [TactileButton], fills the available space. */
@Composable
fun TactileSurface(pressed: Boolean, color: Color, content: @Composable BoxScope.() -> Unit) {
    val depth by animateDpAsState(
        if (pressed) EDGE - 1.dp else 0.dp,
        spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "depth"
    )
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().padding(top = EDGE)
                .background(lerp(color, Color(0xFF0A1020), 0.42f), SHAPE)
        )
        Box(
            Modifier.fillMaxSize().padding(bottom = EDGE)
                .offset { IntOffset(0, depth.roundToPx()) }
                .background(
                    Brush.verticalGradient(listOf(lerp(color, Color.White, 0.16f), color)), SHAPE
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/** A chunky progress bar, it glows in the color of things which were earned. */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900), label = "progress")
    val color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) MaterialTheme.colorScheme.tertiary else Color(0xFFF2A900)
    val track = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        if (animated > 0f) {
            drawRoundRect(
                Brush.verticalGradient(listOf(lerp(color, Color.White, 0.35f), color)),
                size = Size((size.width * animated).coerceAtLeast(size.height), size.height),
                cornerRadius = radius
            )
        }
    }
}
