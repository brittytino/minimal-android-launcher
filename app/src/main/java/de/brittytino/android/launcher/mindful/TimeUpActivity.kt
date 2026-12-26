package de.brittytino.android.launcher.mindful

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.ui.scene3d.Core3D
import de.brittytino.android.launcher.ui.scene3d.CoreModel
import de.brittytino.android.launcher.ui.settings.SettingsTheme

/**
 * Shown on top of an app when the time the user allotted for it is over.
 */
class TimeUpActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)
        if (packageName == null) {
            finish()
            return
        }

        setContent {
            SettingsTheme {
                TimeUpScreen(
                    minutes = intent.getIntExtra(EXTRA_MINUTES, 0),
                    onLeave = {
                        LaunchGuard.onAppResisted(this, packageName)
                        startActivity(
                            Intent(Intent.ACTION_MAIN)
                                .addCategory(Intent.CATEGORY_HOME)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        finish()
                    },
                    onExtend = {
                        VisitTimer.start(this, packageName, EXTENSION_MINUTES)
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "packageName"
        const val EXTRA_MINUTES = "minutes"
        const val EXTENSION_MINUTES = 5

        fun createIntent(context: Context, packageName: String, minutes: Int): Intent =
            Intent(context, TimeUpActivity::class.java)
                .putExtra(EXTRA_PACKAGE_NAME, packageName)
                .putExtra(EXTRA_MINUTES, minutes)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

@Composable
fun TimeUpScreen(minutes: Int, onLeave: () -> Unit, onExtend: () -> Unit) {
    BackHandler(onBack = onLeave)
    InterruptionLayout(
        scene = {
            Core3D(CoreModel(progress = 1f), it, breath = rememberBreath().scale)
        }
    ) {
        Text(
            stringResource(R.string.time_up_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            pluralStringResource(R.plurals.time_up_message, minutes, minutes),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onLeave, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.time_up_leave))
        }
        TextButton(onClick = onExtend, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(R.string.time_up_extend, TimeUpActivity.EXTENSION_MINUTES))
        }
    }
}
