package de.brittytino.android.launcher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.ui.mascot.FoxHint

/** Lines of text get hard to read when they are wider, e.g. on tablets. */
val CONTENT_WIDTH = 640.dp
val SCREEN_PADDING = 16.dp

/** The top of every screen: back is always at the start, everything else at the end. */
@Composable
fun FoxTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            TopBarButton(
                Icons.AutoMirrored.Rounded.ArrowBack,
                stringResource(R.string.content_description_back), onBack
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack == null) 16.dp else 4.dp, end = 8.dp)
                .semantics { heading() }
        )
        actions()
    }
}

@Composable
fun TopBarButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick) {
        Icon(icon, description, tint = MaterialTheme.colorScheme.onBackground)
    }
}

/** Background, top bar and the space for system bars and the keyboard. */
@Composable
fun FoxScreen(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FoxTopBar(title, onBack, Modifier.widthIn(max = CONTENT_WIDTH + 32.dp), actions)
        content()
    }
}

/** A [FoxScreen] whose content is short enough to be laid out at once. */
@Composable
fun FoxScrollScreen(
    title: String,
    onBack: (() -> Unit)?,
    hint: String? = null,
    @DrawableRes pose: Int = R.drawable.mascot_idle,
    actions: @Composable RowScope.() -> Unit = {},
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    FoxScreen(title, onBack, actions) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SCREEN_PADDING)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    Modifier.widthIn(max = CONTENT_WIDTH).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (hint != null) FoxHint(hint, pose = pose)
                    content()
                }
            }
        }
        if (bottom != null) BottomArea(bottom)
    }
}

/** Buttons which stay at the bottom while the content is scrolled. */
@Composable
fun BottomArea(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .widthIn(max = CONTENT_WIDTH)
            .fillMaxWidth()
            .padding(horizontal = SCREEN_PADDING, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

/** A [FoxScreen] with a long list. */
@Composable
fun FoxListScreen(
    title: String,
    onBack: (() -> Unit)?,
    hint: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    header: (@Composable () -> Unit)? = null,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    FoxScreen(title, onBack, actions) {
        LazyColumn(
            Modifier.weight(1f).widthIn(max = CONTENT_WIDTH + 32.dp).fillMaxWidth(),
            contentPadding = PaddingValues(start = SCREEN_PADDING, end = SCREEN_PADDING, bottom = 24.dp)
        ) {
            if (hint != null) item { FoxHint(hint, Modifier.padding(bottom = 12.dp)) }
            if (header != null) item { Box(Modifier.padding(bottom = 12.dp)) { header() } }
            content()
        }
        if (bottom != null) BottomArea(bottom)
    }
}
