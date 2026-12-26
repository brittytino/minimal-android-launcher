package de.brittytino.android.launcher.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.mindful.FocusPlan
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.Chips
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.preference
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val DURATIONS = listOf(15, 25, 45, 60, 90, 120, 180)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val mindful = LauncherPreferences.mindful()
    val enabled by preference { mindful.planEnabled() }
    val plan by preference { FocusPlan.load() }
    var choosingTime by remember { mutableStateOf(false) }

    fun change(block: () -> Unit) {
        block()
        FocusPlan.skipCurrent()
    }

    FoxScrollScreen(
        stringResource(R.string.plan_title), onBack, stringResource(R.string.fox_plan), R.drawable.mascot_calm
    ) {
        FoxCard {
            SwitchRow(stringResource(R.string.plan_enable), enabled, stringResource(R.string.plan_enable_summary)) {
                change { mindful.planEnabled(it) }
            }
        }
        if (enabled) {
            SectionTitle(stringResource(R.string.plan_days))
            Chips(
                DayOfWeek.entries.map { it to it.getDisplayName(TextStyle.SHORT, locale) },
                { it in plan.days }
            ) { day ->
                change { mindful.planDays(FocusPlan.toMask(if (day in plan.days) plan.days - day else plan.days + day)) }
            }
            SectionTitle(stringResource(R.string.plan_start))
            FoxCard {
                val time = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, plan.startMinute / 60)
                    set(Calendar.MINUTE, plan.startMinute % 60)
                }.timeInMillis
                LinkRow(DateFormat.getTimeFormat(context).format(Date(time)), stringResource(R.string.plan_start_change)) {
                    choosingTime = true
                }
            }
            SectionTitle(stringResource(R.string.focus_duration))
            Chips(DURATIONS.map { it to stringResource(R.string.focus_minutes, it) }, { it == plan.minutes }) {
                change { mindful.planMinutes(it) }
            }
        }
    }
    if (choosingTime) {
        val state = rememberTimePickerState(plan.startMinute / 60, plan.startMinute % 60, DateFormat.is24HourFormat(context))
        FoxDialog(
            stringResource(R.string.plan_start), { choosingTime = false }, fox = false,
            onConfirm = {
                choosingTime = false
                change { mindful.planStart(state.hour * 60 + state.minute) }
            }
        ) { TimePicker(state, Modifier.padding(top = 8.dp)) }
    }
}
