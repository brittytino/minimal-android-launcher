package de.brittytino.android.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import kotlin.math.roundToInt

private val CARD = RoundedCornerShape(24.dp)

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 6.dp, top = 12.dp).semantics { heading() }
    )
}

/** Rows which belong together share a card. */
@Composable
fun FoxCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(CARD).background(MaterialTheme.colorScheme.surface),
        content = content
    )
}

@Composable
fun RowDivider() {
    HorizontalDivider(
        Modifier.padding(horizontal = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}

/** The icon in front of a row, on a colored tile. */
@Composable
fun RowIcon(icon: ImageVector, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier.size(40.dp).background(color.copy(alpha = 0.16f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, Modifier.size(22.dp), tint = color) }
}

/** The base of all rows. Titles are never cut off, large text gets more lines. */
@Composable
fun FoxRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(
                title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = titleColor
            )
            if (!summary.isNullOrEmpty()) {
                Text(
                    summary, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

/** Opens another screen or a dialog. */
@Composable
fun LinkRow(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    FoxRow(
        title, Modifier.clickable(role = Role.Button, onClick = onClick), summary, titleColor,
        leading = icon?.let { { RowIcon(it, iconColor) } },
        trailing = {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    summary: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onChange: (Boolean) -> Unit
) {
    FoxRow(
        title, Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange), summary,
        leading = leading,
        trailing = { FoxSwitch(checked) }
    )
}

/** @param onChange null if the whole row is clickable */
@Composable
fun FoxSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Switch(
        checked, onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.primary,
            checkedThumbColor = colors.onPrimary,
            uncheckedTrackColor = colors.surfaceVariant,
            uncheckedThumbColor = colors.outline,
            uncheckedBorderColor = colors.outline
        )
    )
}

@Composable
fun RadioRow(title: String, selected: Boolean, summary: String? = null, onClick: () -> Unit) {
    FoxRow(
        title, Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick), summary,
        trailing = {
            RadioButton(
                selected, null,
                colors = RadioButtonDefaults.colors(unselectedColor = MaterialTheme.colorScheme.outline)
            )
        }
    )
}

/** Shows the current choice, the others are in a dialog. */
@Composable
fun <T> ChoiceRow(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    LinkRow(title, options.firstOrNull { it.first == selected }?.second) { open = true }
    if (open) {
        FoxDialog(title, onDismiss = { open = false }, fox = false, confirm = null) {
            FoxCard {
                options.forEach { (value, label) ->
                    RadioRow(label, value == selected) {
                        open = false
                        onSelect(value)
                    }
                }
            }
        }
    }
}

/** The value is only stored when the finger is lifted. */
@Composable
fun SliderRow(
    title: String,
    value: Int,
    range: IntRange,
    label: @Composable (Int) -> String,
    onChange: (Int) -> Unit
) {
    var current by remember(value) { mutableStateOf(value.toFloat()) }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                label(current.roundToInt()), style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            current, { current = it },
            onValueChangeFinished = { onChange(current.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Chips(
    options: List<Pair<T, String>>,
    selected: (T) -> Boolean,
    modifier: Modifier = Modifier,
    onClick: (T) -> Unit
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) -> FoxChip(label, selected(value)) { onClick(value) } }
    }
}

@Composable
fun FoxChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected, onClick,
        label = { Text(text, Modifier.padding(vertical = 8.dp), fontWeight = FontWeight.Bold) },
        shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(
            labelColor = colors.onSurface,
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary
        ),
        border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = colors.outline)
    )
}

@Composable
fun FoxTextField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    error: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(),
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let {
            { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        leadingIcon = leading,
        trailingIcon = trailing,
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            focusedTextColor = colors.onSurface, unfocusedTextColor = colors.onSurface,
            unfocusedBorderColor = colors.outlineVariant,
            unfocusedPlaceholderColor = colors.onSurfaceVariant,
            focusedPlaceholderColor = colors.onSurfaceVariant
        )
    )
}

@Composable
fun SearchField(query: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    FoxTextField(
        query, onChange, modifier, placeholder = placeholder,
        leading = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailing = if (query.isEmpty()) null else {
            {
                IconButton({ onChange("") }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.search_clear))
                }
            }
        }
    )
}

/** Lets the rows of a lazy list look like a [FoxCard]. */
@Composable
fun Modifier.listCard(index: Int, count: Int): Modifier {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == count - 1) 24.dp else 0.dp
    return clip(RoundedCornerShape(top, top, bottom, bottom)).background(MaterialTheme.colorScheme.surface)
}

@Composable
fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Checkbox(checked, null)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
