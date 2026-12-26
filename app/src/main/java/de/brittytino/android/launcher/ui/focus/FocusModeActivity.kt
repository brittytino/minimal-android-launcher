package de.brittytino.android.launcher.ui.focus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import de.brittytino.android.launcher.ui.settings.SettingsTheme
import de.brittytino.android.launcher.ui.settings.SettingsScaffold
import de.brittytino.android.launcher.ui.settings.SettingsSectionHeader
import de.brittytino.android.launcher.ui.settings.SettingsCard
import de.brittytino.android.launcher.ui.settings.SettingsItem
import de.brittytino.android.launcher.ui.settings.SettingsToggle
import de.brittytino.android.launcher.ui.settings.IconArrow
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.data.FocusSessionController
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.game.Rank
import de.brittytino.android.launcher.ui.settings.delay.TChip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import java.util.concurrent.TimeUnit

class FocusModeActivity : ComponentActivity() {
    private val viewModel: FocusModeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Full screen setup - allow drawing behind bars to ensure solid color covers everything
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        setContent {
            SettingsTheme {
                // Surface ensures background color fills the screen including behind bars
                // Using Box with background explicitly to guarantee coverage
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // Content is padded to avoid overlap with system bars, but background remains full
                    Box(modifier = Modifier.systemBarsPadding()) {
                        FocusModeScreen(viewModel, onBack = { finish() })
                    }
                }
            }
        }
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
    val context = androidx.compose.ui.platform.LocalContext.current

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
                             android.widget.Toast.makeText(context, "Pause available in ${TimeUnit.MILLISECONDS.toMinutes(cooldown) + 1}m", android.widget.Toast.LENGTH_SHORT).show()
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
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Turn On Focus Mode?", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                     Text(
                         if (focusState.plannedMinutes > 0) {
                             "• Ends by itself after ${focusState.plannedMinutes} minutes."
                         } else {
                             "• Runs until you turn it off."
                         },
                         color = MaterialTheme.colorScheme.onSurfaceVariant
                     )
                     Text("• ${focusState.focusApps.size} apps allowed.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                     Text("• Other apps will be blocked.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                     if (focusState.isQuietMode) Text("• Notifications from hidden apps silently blocked.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                     Text("• Pause allowed once every 15m (max 2m).", color = MaterialTheme.colorScheme.onSurfaceVariant)
                     Text("• Authentication required to exit early.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.primary) }
                    Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                        Text("Turn On Focus", color = MaterialTheme.colorScheme.onPrimary)
                    }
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
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onCancel) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Unlock Focus Mode", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                Spacer(Modifier.height(16.dp))
                if (lockType == FocusModeRepository.LockType.RANDOM_STRING) {
                    Text("Type this phrase:", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    Text(requiredPhrase, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = false },
                    placeholder = { 
                        Text(if (lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD) "Enter password" else "Enter phrase", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) 
                    },
                    singleLine = true,
                    visualTransformation = if (lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    trailingIcon = {
                        if (lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD) {
                            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                Text(if (passwordVisible) "Hide" else "Show", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    Text("Incorrect", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCancel) { Text("Cancel", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { 
                         val isValid = when(lockType) {
                             FocusModeRepository.LockType.CUSTOM_PASSWORD -> text == customPassword
                             FocusModeRepository.LockType.RANDOM_STRING -> text.trim() == requiredPhrase.trim() // Case sensitive
                             else -> true
                         }
                         if (isValid) onUnlock() else error = true
                    }) { Text("Unlock", color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}




@Composable
fun SetPasswordDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Set Password", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { 
                        password = it
                        if (error != null) error = null 
                    },
                    label = { Text("Password (min 8 chars)", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.7f)) },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                            Text(if (passwordVisible) "Hide" else "Show", color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { 
                        confirmPassword = it
                        if (error != null) error = null 
                    },
                    label = { Text("Confirm password", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)) },
                    singleLine = true,
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { confirmVisible = !confirmVisible }) {
                            Text(if (confirmVisible) "Hide" else "Show", color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { 
                        if (password.length < 8) {
                            error = "Password must be at least 8 characters"
                        } else if (password != confirmPassword) {
                            error = "Passwords do not match"
                        } else {
                            onConfirm(password)
                        }
                    }) { Text("Confirm", color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}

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
    onSetLockType: (FocusModeRepository.LockType) -> Unit,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    onBack: () -> Unit
) {
    val inactive = focusState.state == FocusModeRepository.FocusState.INACTIVE
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= 720.dp
        val hero: @Composable ColumnScope.(Modifier) -> Unit = { modifier ->
            FocusHero(focusState, rank, onStartFocus, onStopFocus, modifier)
        }
        val configuration: @Composable ColumnScope.() -> Unit = {
            // Everything is settled before the session starts, otherwise there is always
            // one more app that could be allowed.
            if (inactive) {
                SettingsSectionHeader(stringResource(R.string.focus_duration))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DURATIONS.forEach { minutes ->
                        TChip(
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

                SettingsSectionHeader("Configuration")
                SettingsCard {
                    SettingsItem(
                        title = "Focus Apps",
                        subtitle = "$appsCount apps allowed",
                        onClick = onOpenAppSelector,
                        action = { IconArrow() }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsItem(
                        title = "Quiet Mode",
                        subtitle = "Collapse notification shade",
                        action = {
                            SettingsToggle(
                                checked = focusState.isQuietMode,
                                onCheckedChange = onToggleQuietMode
                            )
                        }
                    )
                }

                SettingsSectionHeader("Lock Method")
                SettingsCard {
                    SettingsItem(
                        title = "Random Phrase",
                        onClick = { onSetLockType(FocusModeRepository.LockType.RANDOM_STRING) },
                        action = { SettingsToggle(checked = focusState.lockType == FocusModeRepository.LockType.RANDOM_STRING, onCheckedChange = { onSetLockType(FocusModeRepository.LockType.RANDOM_STRING) }) }
                    )
                    SettingsItem(
                        title = "Password",
                        subtitle = if (focusState.lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD && !focusState.customPassword.isNullOrEmpty()) "Password set" else "Setup required",
                        onClick = { onSetLockType(FocusModeRepository.LockType.CUSTOM_PASSWORD) },
                        action = { SettingsToggle(checked = focusState.lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD, onCheckedChange = { onSetLockType(FocusModeRepository.LockType.CUSTOM_PASSWORD) }) }
                    )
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
                        .padding(start = 24.dp, top = 48.dp),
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

        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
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
        modifier = modifier.fillMaxWidth().aspectRatio(1f),
        rank = rank,
        interactive = true
    )
    Text(
        "Focus Mode",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = colors.onBackground
    )
    Spacer(Modifier.height(4.dp))
    Text(
        when {
            focusState.state == FocusModeRepository.FocusState.PAUSED ->
                "Resuming in ${formatDuration(focusState.pauseTimeRemaining)}"
            focusState.remainingMillis != null ->
                stringResource(R.string.focus_remaining, formatDuration(focusState.remainingMillis))
            focusState.isActive ->
                stringResource(R.string.focus_elapsed, formatDuration(focusState.focusedMillis))
            else -> "Break the loop"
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
                FocusModeRepository.FocusState.ACTIVE -> "Pause Focus"
                FocusModeRepository.FocusState.PAUSED -> "Continue Focus"
                else -> "Start Focus"
            }
        )
    }
    if (focusState.state == FocusModeRepository.FocusState.ACTIVE) {
        val cooldown = FocusSessionController.PAUSE_COOLDOWN_MS -
                (System.currentTimeMillis() - focusState.lastPauseTimestamp)
        Text(
            if (cooldown > 0) {
                "Pause cooldown: ${TimeUnit.MILLISECONDS.toMinutes(cooldown) + 1}m"
            } else {
                "Pause available (2m)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    if (focusState.isActive) {
        TextButton(onClick = onStopFocus, modifier = Modifier.height(48.dp)) {
            Text("Stop Focus Mode", color = colors.error)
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
fun PauseConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Pause Focus Mode", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Focus will pause for a maximum of 2 minutes only. It will automatically resume afterwards.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                     "Duration: 02:00",
                     style = MaterialTheme.typography.titleMedium,
                     color = MaterialTheme.colorScheme.tertiary,
                     fontWeight = FontWeight.Bold
                )
                
                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.primary) }
                    Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)) {
                        Text("Start Pause (2m)", color = MaterialTheme.colorScheme.onTertiary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusAppSelector(
    allApps: List<AbstractDetailedAppInfo>,
    selectedApps: Set<String>,
    onToggleApp: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                "Select Apps",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Content
        Card(
             colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
             modifier = Modifier.weight(1f).fillMaxWidth(),
             shape = RoundedCornerShape(16.dp)
        ) {
            LazyColumn {
                items(allApps) { app ->
                    val packageName = getPackageName(app) ?: return@items
                    val isSelected = selectedApps.contains(packageName)
                    
                    SettingsItem(
                        title = app.getLabel(),
                        subtitle = null,
                        icon = null, 
                        action = {
                            SettingsToggle(
                                checked = isSelected,
                                onCheckedChange = { onToggleApp(packageName, it) }
                            )
                        },
                        onClick = { onToggleApp(packageName, !isSelected) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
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
