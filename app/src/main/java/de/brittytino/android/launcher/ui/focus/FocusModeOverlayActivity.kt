package de.brittytino.android.launcher.ui.focus

import androidx.compose.ui.res.stringResource
import de.brittytino.android.launcher.R
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.brittytino.android.launcher.ui.mascot.Mascot
import de.brittytino.android.launcher.ui.mascot.MascotMood
import de.brittytino.android.launcher.ui.settings.ProgressBar
import de.brittytino.android.launcher.ui.settings.TactileButton
import de.brittytino.android.launcher.data.FocusModeRepository
import de.brittytino.android.launcher.viewmodel.FocusModeViewModel
import de.brittytino.android.launcher.ui.settings.SettingsTheme

class FocusModeOverlayActivity : ComponentActivity() {
    private val viewModel: FocusModeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Full screen setup - allow drawing behind bars to ensure solid color covers everything
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Block back button
            }
        })

        setContent {
            SettingsTheme {
                FocusOverlayScreen(
                    viewModel = viewModel,
                    onUnlockSuccess = {
                        viewModel.stopFocus()
                        finish()
                    },
                    onCancel = {
                        // Go back to home (which is filtered) instead of staying on overlay?
                        // Or just minimize?
                        // For strictness, if they launched a blocked app, we stay here until they go home.
                        // But we can just launch Home.
                        val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                        homeIntent.addCategory(android.content.Intent.CATEGORY_HOME)
                        homeIntent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(homeIntent)
                    }
                )
            }
        }
    }
}

@Composable
fun FocusOverlayScreen(
    viewModel: FocusModeViewModel,
    onUnlockSuccess: () -> Unit,
    onCancel: () -> Unit // Used if user cancels UNLOCK_PENDING
) {
    val focusState by viewModel.focusState.collectAsStateWithLifecycle()
    val unlockPhrase by viewModel.unlockPhrase.collectAsStateWithLifecycle()
    
    // Auto-finish if inactive
    LaunchedEffect(focusState.state) {
        if (focusState.state == FocusModeRepository.FocusState.INACTIVE) {
            onUnlockSuccess()
        }
    }

    // Main Content
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        when (focusState.state) {
            FocusModeRepository.FocusState.ACTIVE -> {
                val planned = focusState.plannedMinutes * 60_000L
                FocusActiveScreen(
                    progress = if (planned > 0) focusState.focusedMillis / planned.toFloat() else 1f,
                    onHome = onCancel,
                    onUnlockRequest = { viewModel.requestUnlock() }
                )
            }
            FocusModeRepository.FocusState.UNLOCK_PENDING -> {
                FocusUnlockScreen(
                    lockType = focusState.lockType,
                    requiredPhrase = unlockPhrase,
                    customPassword = focusState.customPassword,
                    onUnlock = { viewModel.stopFocus() },
                    onCancel = { viewModel.cancelUnlock() }
                )
            }
            else -> {
                // Should not happen here ideally, or showing spinner waiting for finish
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun FocusActiveScreen(progress: Float, onUnlockRequest: () -> Unit, onHome: () -> Unit) {
    Column(
        modifier = Modifier.safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Mascot(
            MascotMood.CALM,
            Modifier.weight(1f, fill = false).widthIn(max = 360.dp).aspectRatio(1f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        ProgressBar(progress, Modifier.widthIn(max = 260.dp))
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            stringResource(R.string.focus_blocked_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            stringResource(R.string.focus_blocked_text),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(32.dp))
        // Going back to work is the easy choice.
        TactileButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.focus_blocked_home))
        }
        TextButton(onClick = onUnlockRequest, modifier = Modifier.height(48.dp)) {
            Text(stringResource(R.string.focus_blocked_unlock), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun FocusUnlockScreen(
    lockType: FocusModeRepository.LockType,
    requiredPhrase: String,
    customPassword: String?,
    onUnlock: () -> Unit,
    onCancel: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.focus_unlock_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (lockType == FocusModeRepository.LockType.RANDOM_STRING) {
            Text(
                stringResource(R.string.focus_unlock_phrase),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                requiredPhrase,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        } else if (lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD) {
            Text(
                stringResource(R.string.focus_unlock_password),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = input,
            onValueChange = { 
                input = it
                error = false
            },
            singleLine = true,
            isError = error,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                errorBorderColor = MaterialTheme.colorScheme.error,
                errorLabelColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier.fillMaxWidth()
        )
        
        if (error) {
            Text(
                text = stringResource(R.string.focus_unlock_wrong), 
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row {
            TextButton(onClick = onCancel) {
                Text(stringResource(android.R.string.cancel), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(
                onClick = {
                    val isValid = when (lockType) {
                        FocusModeRepository.LockType.RANDOM_STRING -> input.trim() == requiredPhrase.trim()
                        FocusModeRepository.LockType.CUSTOM_PASSWORD -> input == customPassword
                        else -> false
                    }
                    if (isValid) {
                        onUnlock()
                    } else {
                        error = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.focus_unlock_confirm), color = MaterialTheme.colorScheme.onError)
            }
        }
    }
}
