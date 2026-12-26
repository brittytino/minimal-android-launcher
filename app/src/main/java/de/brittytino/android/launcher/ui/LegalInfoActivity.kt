package de.brittytino.android.launcher.ui

import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.HtmlText

class LegalInfoActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen {
            FoxScrollScreen(
                stringResource(R.string.legal_info_title), ::finish, stringResource(R.string.fox_legal), R.drawable.mascot_wave
            ) {
                FoxCard { HtmlText(getString(R.string.legal_info_text), Modifier.fillMaxWidth().padding(18.dp)) }
            }
        }
    }
}
