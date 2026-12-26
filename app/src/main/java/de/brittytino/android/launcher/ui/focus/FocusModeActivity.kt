package de.brittytino.android.launcher.ui.focus

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.lazy.itemsIndexed
import de.brittytino.android.launcher.ui.components.listCard
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.ui.components.SearchField
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.RadioRow
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.FoxTextField
import de.brittytino.android.launcher.ui.components.FoxScreen
import de.brittytino.android.launcher.ui.components.FoxListScreen
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxChip
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.AppIcon
import de.brittytino.android.launcher.data.FocusKind
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.ui.mascot.Mascot
import de.brittytino.android.launcher.ui.mascot.MascotMood
import de.brittytino.android.launcher.ui.settings.ProgressBar
import de.brittytino.android.launcher.ui.settings.TactileButton
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.apps.PinnedShortcutInfo
import de.brittytino.android.launcher.data.FocusModeRepository
import de.brittytino.android.launcher.viewmodel.FocusModeViewModel
import androidx.activity.compose.BackHandler
import android.content.Intent
import de.brittytino.android.launcher.ui.HomeActivity
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.data.FocusSessionController
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.game.Rank
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import java.util.concurrent.TimeUnit

class FocusModeActivity : FoxActivity() {
    private val viewModel: FocusModeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen { FocusModeScreen(viewModel, onBack = { finish() }) }
    }
}

@Composable
fun FocusModeScreen(viewModel: FocusModeViewModel, onBack: () -> Unit) {
    var showAppSelector by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var showStartConfirmation by remember { mutableStateOf(false) }
    
    val focusState by viewModel.focusState.collectAsStateWithLifecycle()
    val allApps by viewModel.appList.observeAsState(emptyList())
    val unlockPhrase by viewModel.unlockPhrase.collectAsState()
    val context = LocalContext.current

    // Navigation Flow: Active/Paused state should route Back to Home (Launcher)
    // Not settings.
    BackHandler(enabled = true) {
        if (showAppSelector) {
            showAppSelector = false
        } else if (focusState.state != FocusModeRepository.FocusState.INACTIVE) {
            // "Pressing back should never reveal launcher settings until Focus is fully turned off"
            // We launch HomeActivity which is our launcher surface.
            val intent = Intent(context, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            context.startActivity(intent)
        } else {
           // Inactive: Exit to caller (Settings)
           onBack()
        }
    }

    // Handle UNLOCK_PENDING state
    if (focusState.state == FocusModeRepository.FocusState.UNLOCK_PENDING) {
        UnlockDialog(
            lockType = focusState.lockType,
            requiredPhrase = unlockPhrase,
            customPassword = focusState.customPassword,
            onUnlock = { viewModel.stopFocus() },
            onCancel = { viewModel.cancelUnlock() }
        )
    }

    if (showAppSelector) {
        FocusAppSelector(
            allApps = allApps,
            selectedApps = focusState.focusApps,
            onToggleApp = { pkg, selected -> viewModel.updateFocusApps(pkg, selected) },
            onBack = { showAppSelector = false }
        )
    } else {
        val player by remember { (context.applicationContext as Application).progressRepository.player }
            .collectAsStateWithLifecycle(PlayerState())
        FocusModeDashboard(
            focusState = focusState,
            rank = player.rank,
            appsCount = focusState.focusApps.size,
            onOpenAppSelector = { showAppSelector = true },
            onToggleQuietMode = { viewModel.setQuietMode(it) },
            onSetDuration = { viewModel.setPlannedMinutes(it) },
            onSetKind = { viewModel.setKind(it) },
            onSetLockType = { 
                viewModel.setLockType(it) 
                if (it == FocusModeRepository.LockType.CUSTOM_PASSWORD && focusState.customPassword.isNullOrEmpty()) {
                    showPasswordDialog = true
                }
            },
            onStartFocus = { 
                when (focusState.state) {
                    FocusModeRepository.FocusState.INACTIVE -> {
                         // Check prerequisites first
                         if (focusState.lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD && focusState.customPassword.isNullOrEmpty()) {
                             showPasswordDialog = true
                         } else {
                             showStartConfirmation = true
                         }
                    }
                    FocusModeRepository.FocusState.ACTIVE -> {
                        val cooldown = viewModel.getPauseCooldownCallback()
                        if (cooldown == 0L) {
                             showPauseDialog = true
                        } else {
                             // "Inline message"
                             // We don't have a snackbar host here easily, so we rely on UI status text 
                             // which we will add to dashboard or show a quick Toast?
                             // Request says "Show an inline message".
                             // Let's rely on dashboard text update but also Toast for feedback.
                             android.widget.Toast.makeText(context, context.getString(R.string.focus_pause_cooldown, TimeUnit.MILLISECONDS.toMinutes(cooldown) + 1), android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    FocusModeRepository.FocusState.PAUSED -> viewModel.resumeFocus()
                    else -> {}
                }
            },
            onStopFocus = { viewModel.requestUnlock() },
            onBack = {
                // If active, go Home. If inactive, finish.
                if (focusState.state != FocusModeRepository.FocusState.INACTIVE) {
                    val intent = Intent(context, HomeActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    context.startActivity(intent)
                } else {
                    onBack()
                }
            }
        )
        
        if (showStartConfirmation) {
            StartFocusConfirmationDialog(
                focusState = focusState,
                onConfirm = {
                    val result = viewModel.confirmStartFocus()
                    if (result == null) {
                         showStartConfirmation = false
                         // Transition to Home immediately? "Focus Mode panel remains the primary surface"
                         // Actually "Start Focus" usually launches the mode.
                         // But the requirements say "Focus Mode panel remains the primary surface...".
                         // So we stay here.
                    } else {
                         // Error (e.g. password lost)
                         showStartConfirmation = false
                    }
                },
                onDismiss = { showStartConfirmation = false }
            )
        }

        if (showPasswordDialog) {
            SetPasswordDialog(
                onConfirm = { 
                    viewModel.setCustomPassword(it)
                    showPasswordDialog = false
                },
                onDismiss = { showPasswordDialog = false }
            )
        }
        
        if (showPauseDialog) {
            PauseConfirmationDialog(
                onConfirm = {
                    viewModel.pauseFocus()
                    showPauseDialog = false
                },
                onDismiss = { showPauseDialog = false }
            )
        }
    }
}

@Composable
fun StartFocusConfirmationDialog(focusState: FocusModeViewModel.FocusStateModel, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    FoxDialog(
        stringResource(R.string.focus_confirm_title), onDismiss, pose = R.drawable.mascot_calm,
        confirm = stringResource(R.string.focus_confirm_start), onConfirm = onConfirm
    ) {
        val facts = listOfNotNull(
            if (focusState.plannedMinutes > 0) {
                stringResource(R.string.focus_confirm_ends, focusState.plannedMinutes)
            } else {
                stringResource(R.string.focus_confirm_open)
            },
            pluralStringResource(R.plurals.focus_apps_count, focusState.focusApps.size, focusState.focusApps.size),
            stringResource(R.string.focus_confirm_blocked),
            if (focusState.isQuietMode) stringResource(R.string.focus_confirm_quiet) else null,
            stringResource(R.string.focus_confirm_pause),
            stringResource(R.string.focus_confirm_stop)
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            facts.forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun UnlockDialog(
    lockType: FocusModeRepository.LockType,
    requiredPhrase: String,
    customPassword: String?,
    onUnlock: () -> Unit,
    onCancel: () -> Unit
) {
    val usesPassword = lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD
    var text by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val confirm = {
        val valid = if (usesPassword) text == customPassword else text.trim() == requiredPhrase.trim()
        if (valid) onUnlock() else wrong = true
    }
    FoxDialog(
        stringResource(R.string.focus_unlock_title), onCancel,
        stringResource(if (usesPassword) R.string.focus_unlock_password else R.string.focus_unlock_phrase),
        pose = R.drawable.mascot_worried, confirm = stringResource(R.string.focus_unlock_confirm), onConfirm = confirm
    ) {
        if (!usesPassword) {
            Text(
                requiredPhrase, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }
        SecretField(
            text, { text = it; wrong = false },
            stringResource(if (usesPassword) R.string.focus_unlock_hint_password else R.string.focus_unlock_hint_phrase),
            secret = usesPassword, error = if (wrong) stringResource(R.string.focus_unlock_wrong) else null, onDone = confirm
        )
    }
}

/** @param secret whether the text is hidden until the user wants to see it */
@Composable
private fun SecretField(
    value: String, onChange: (String) -> Unit, label: String, secret: Boolean, error: String? = null, onDone: () -> Unit = {}
) {
    var visible by remember { mutableStateOf(false) }
    FoxTextField(
        value, onChange, label = label, error = error,
        visualTransformation = if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        // the phrase has to be typed exactly, no help from the keyboard
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailing = if (!secret) null else {
            {
                IconButton({ visible = !visible }) {
                    Icon(
                        if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        stringResource(if (visible) R.string.focus_hide else R.string.focus_show)
                    )
                }
            }
        }
    )
}

@Composable
fun SetPasswordDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val tooShort = password.length < MIN_PASSWORD_LENGTH
    FoxDialog(
        stringResource(R.string.focus_password_title), onDismiss, confirm = stringResource(R.string.focus_password_save),
        onConfirm = {
            submitted = true
            if (!tooShort && password == repeated) onConfirm(password)
        }
    ) {
        SecretField(
            password, { password = it }, stringResource(R.string.focus_password_label), true,
            if (submitted && tooShort) stringResource(R.string.focus_password_too_short) else null
        )
        SecretField(
            repeated, { repeated = it }, stringResource(R.string.focus_password_repeat), true,
            if (submitted && !tooShort && password != repeated) stringResource(R.string.focus_password_mismatch) else null
        )
    }
}

private const val MIN_PASSWORD_LENGTH = 8

private val DURATIONS = listOf(15, 25, 45, 60, 90, 0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusModeDashboard(
    focusState: FocusModeViewModel.FocusStateModel,
    rank: Rank,
    appsCount: Int,
    onOpenAppSelector: () -> Unit,
    onToggleQuietMode: (Boolean) -> Unit,
    onSetDuration: (Int) -> Unit,
    onSetKind: (FocusKind) -> Unit,
    onSetLockType: (FocusModeRepository.LockType) -> Unit,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    onBack: () -> Unit
) {
    val inactive = focusState.state == FocusModeRepository.FocusState.INACTIVE
    FoxScreen(stringResource(R.string.settings_mindful_focus_mode), onBack) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val twoPane = maxWidth >= 720.dp
            val hero: @Composable ColumnScope.(Modifier) -> Unit = { modifier ->
                FocusHero(focusState, rank, onStartFocus, onStopFocus, modifier)
            }
            val configuration: @Composable ColumnScope.() -> Unit = {
                // Everything is settled before the session starts, otherwise there is always
                // one more app that could be allowed.
                if (inactive) {
                    SectionTitle(stringResource(R.string.focus_kind))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocusKind.entries.forEach { kind ->
                            FoxChip(
                                text = stringResource(kind.label),
                                selected = focusState.kind == kind,
                                onClick = { onSetKind(kind) }
                            )
                        }
                    }

                    SectionTitle(stringResource(R.string.focus_duration))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DURATIONS.forEach { minutes ->
                            FoxChip(
                                text = if (minutes == 0) {
                                    stringResource(R.string.focus_open_ended)
                                } else {
                                    stringResource(R.string.focus_minutes, minutes)
                                },
                                selected = focusState.plannedMinutes == minutes,
                                onClick = { onSetDuration(minutes) }
                            )
                        }
                    }

                    SectionTitle(stringResource(R.string.focus_setup))
                    FoxCard {
                        LinkRow(
                            stringResource(R.string.focus_apps),
                            pluralStringResource(R.plurals.focus_apps_count, appsCount, appsCount),
                            onClick = onOpenAppSelector
                        )
                        RowDivider()
                        SwitchRow(
                            stringResource(R.string.focus_quiet_mode), focusState.isQuietMode,
                            stringResource(R.string.focus_quiet_mode_summary), onChange = onToggleQuietMode
                        )
                    }

                    SectionTitle(stringResource(R.string.focus_lock))
                    FoxCard {
                        RadioRow(
                            stringResource(R.string.focus_lock_phrase),
                            focusState.lockType == FocusModeRepository.LockType.RANDOM_STRING
                        ) { onSetLockType(FocusModeRepository.LockType.RANDOM_STRING) }
                        RowDivider()
                        val usesPassword = focusState.lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD
                        RadioRow(
                            stringResource(R.string.focus_lock_password), usesPassword,
                            stringResource(
                                if (usesPassword && !focusState.customPassword.isNullOrEmpty()) R.string.focus_password_set
                                else R.string.focus_password_missing
                            )
                        ) { onSetLockType(FocusModeRepository.LockType.CUSTOM_PASSWORD) }
                    }
                }
            }

            if (twoPane) {
                Row(Modifier.fillMaxSize().padding(24.dp)) {
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { hero(Modifier.weight(1f, fill = false)) }
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 24.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        content = configuration
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        hero(Modifier.widthIn(max = 280.dp))
                    }
                    configuration()
                }
            }
        }
    }
}

/** The companion sits down and stays calm while the session is running. */
@Composable
private fun ColumnScope.FocusHero(
    focusState: FocusModeViewModel.FocusStateModel,
    rank: Rank,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val planned = TimeUnit.MINUTES.toMillis(focusState.plannedMinutes.toLong())
    val progress = when {
        !focusState.isActive -> 0f
        planned > 0 -> focusState.focusedMillis / planned.toFloat()
        // an open-ended session fills the ring once per hour
        else -> focusState.focusedMillis % HOUR_MS / HOUR_MS.toFloat()
    }

    Mascot(
        mood = if (focusState.state == FocusModeRepository.FocusState.ACTIVE) {
            MascotMood.CALM
        } else {
            MascotMood.IDLE
        },
        modifier = modifier.aspectRatio(1f),
        rank = rank,
        interactive = true
    )
    Text(
        stringResource(focusState.kind?.label ?: R.string.focus_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = colors.onBackground
    )
    Spacer(Modifier.height(4.dp))
    Text(
        when {
            focusState.state == FocusModeRepository.FocusState.PAUSED ->
                stringResource(R.string.focus_resuming, formatDuration(focusState.pauseTimeRemaining))
            focusState.remainingMillis != null ->
                stringResource(R.string.focus_remaining, formatDuration(focusState.remainingMillis))
            focusState.isActive ->
                stringResource(R.string.focus_elapsed, formatDuration(focusState.focusedMillis))
            else -> stringResource(focusState.kind?.line ?: R.string.focus_tagline)
        },
        style = MaterialTheme.typography.titleMedium,
        color = if (focusState.isActive) colors.tertiary else colors.onSurfaceVariant
    )
    if (focusState.isActive) {
        Spacer(Modifier.height(14.dp))
        ProgressBar(progress, Modifier.widthIn(max = 260.dp))
    }
    Spacer(Modifier.height(20.dp))
    TactileButton(
        onClick = onStartFocus,
        modifier = Modifier.fillMaxWidth(),
        color = when (focusState.state) {
            FocusModeRepository.FocusState.PAUSED -> colors.tertiary
            FocusModeRepository.FocusState.ACTIVE -> colors.secondaryContainer
            else -> colors.primary
        }
    ) {
        Text(
            when (focusState.state) {
                FocusModeRepository.FocusState.ACTIVE -> stringResource(R.string.focus_pause)
                FocusModeRepository.FocusState.PAUSED -> stringResource(R.string.focus_resume)
                else -> stringResource(R.string.focus_start)
            }
        )
    }
    if (focusState.state == FocusModeRepository.FocusState.ACTIVE) {
        val cooldown = FocusSessionController.PAUSE_COOLDOWN_MS -
                (System.currentTimeMillis() - focusState.lastPauseTimestamp)
        Text(
            if (cooldown > 0) {
                stringResource(R.string.focus_pause_cooldown, TimeUnit.MILLISECONDS.toMinutes(cooldown) + 1)
            } else {
                stringResource(R.string.focus_pause_available)
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    if (focusState.isActive) {
        TextButton(onClick = onStopFocus, modifier = Modifier.height(48.dp)) {
            Text(stringResource(R.string.focus_stop), color = colors.error)
        }
    }
}

private const val HOUR_MS = 60 * 60 * 1000L

/** Rounds up, a countdown should not show zero before it is over. */
internal fun formatDuration(millis: Long): String {
    val seconds = (millis + 999) / 1000
    val hours = seconds / 3600
    val rest = String.format(Locale.getDefault(), "%02d:%02d", seconds / 60 % 60, seconds % 60)
    return if (hours > 0) "$hours:$rest" else rest
}

@Composable
fun PauseConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = FoxDialog(
    stringResource(R.string.focus_pause_title), onDismiss, stringResource(R.string.focus_pause_text),
    confirm = stringResource(R.string.focus_pause_start), onConfirm = onConfirm
)

@Composable
fun FocusAppSelector(
    allApps: List<AbstractDetailedAppInfo>,
    selectedApps: Set<String>,
    onToggleApp: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    // The chosen ones are on top, but the list doesn't change while it is used.
    val initial = remember { selectedApps }
    val apps = remember(allApps, query) {
        allApps.mapNotNull { app -> getPackageName(app)?.let { it to app } }.distinctBy { it.first }
            .filter { it.second.getCustomLabel(context).contains(query.trim(), ignoreCase = true) }
            .sortedBy { it.first !in initial }
    }
    FoxListScreen(
        stringResource(R.string.focus_select_apps), onBack, stringResource(R.string.fox_focus_apps),
        header = { SearchField(query, { query = it }, stringResource(R.string.delay_search)) }
    ) {
        itemsIndexed(apps, key = { _, app -> app.first }) { index, (packageName, app) ->
            Box(Modifier.listCard(index, apps.size)) {
                SwitchRow(app.getCustomLabel(context), packageName in selectedApps, leading = { AppIcon(app) }) {
                    onToggleApp(packageName, it)
                }
            }
        }
    }
}

fun getPackageName(info: AbstractDetailedAppInfo): String? {
    val raw = info.getRawInfo()
    return when (raw) {
        is AppInfo -> raw.packageName
        is PinnedShortcutInfo -> raw.packageName
        else -> null
    }
}
