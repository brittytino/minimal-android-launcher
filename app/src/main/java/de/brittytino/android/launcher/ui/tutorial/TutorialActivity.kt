package de.brittytino.android.launcher.ui.tutorial

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.Gesture
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.isDefaultHomeScreen
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.setDefaultHomeScreen
import de.brittytino.android.launcher.ui.components.AppIcon
import de.brittytino.android.launcher.ui.components.BottomArea
import de.brittytino.android.launcher.ui.components.CONTENT_WIDTH
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxRow
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.QuietButton
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.RowIcon
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.TopBarButton
import de.brittytino.android.launcher.ui.components.WallpaperPicker
import de.brittytino.android.launcher.ui.components.preference
import de.brittytino.android.launcher.ui.list.SelectActionActivity
import de.brittytino.android.launcher.ui.mascot.Mascot
import de.brittytino.android.launcher.ui.mascot.MascotMood
import de.brittytino.android.launcher.ui.settings.GestureRow
import de.brittytino.android.launcher.ui.settings.TactileButton
import de.brittytino.android.launcher.ui.settings.delay.AppLaunchDelayActivity
import de.brittytino.android.launcher.ui.settings.open
import de.brittytino.android.launcher.ui.settings.openWallpaperPicker
import de.brittytino.android.launcher.ui.settings.rememberRestoreBackup
import de.brittytino.android.launcher.viewmodel.AppLaunchDelayViewModel
import kotlinx.coroutines.launch

/**
 * The [TutorialActivity] is displayed automatically on new installations.
 * It can also be opened from the settings.
 *
 * The user meets the fox and settles everything which matters, each step can be skipped.
 */
class TutorialActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen {
            TutorialScreen({
                markAsFinished()
                finish()
            })
        }
    }
}

private fun markAsFinished() {
    if (!LauncherPreferences.internal().started()) {
        LauncherPreferences.internal().started(true)
        LauncherPreferences.internal().startedTime(System.currentTimeMillis() / 1000L)
    }
}

enum class TutorialStep(val title: Int, val text: Int) {
    WELCOME(R.string.tutorial_title, R.string.tutorial_start_text),
    CONCEPT(R.string.tutorial_concept_title, R.string.tutorial_concept_text),
    WALLPAPER(R.string.wallpaper_title, R.string.tutorial_wallpaper_text),
    GESTURES(R.string.tutorial_usage_title, R.string.tutorial_gestures_text),
    TEMPTING(R.string.tutorial_tempting_title, R.string.tutorial_tempting_text),
    NOTES(R.string.tutorial_notes_title, R.string.tutorial_notes_text),
    FINISH(R.string.tutorial_finish_title, R.string.tutorial_finish_text)
}

@Composable
fun TutorialScreen(onFinish: () -> Unit, start: TutorialStep = TutorialStep.WELCOME) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(start.ordinal) { TutorialStep.entries.size }
    val firstTime = remember { !LauncherPreferences.internal().started() }
    fun go(page: Int) = scope.launch { pager.animateScrollToPage(page) }

    // Nobody gets lost during the setup: back is one step back, but never out of it.
    BackHandler(enabled = pager.currentPage > 0 || firstTime) {
        if (pager.currentPage > 0) go(pager.currentPage - 1)
    }
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onFinish() }
    val restore = rememberRestoreBackup { go(TutorialStep.FINISH.ordinal) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp)) {
            if (pager.currentPage > 0) Box(Modifier.align(Alignment.CenterStart)) {
                TopBarButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.content_description_back)) {
                    go(pager.currentPage - 1)
                }
            }
            Dots(pager.currentPage, Modifier.align(Alignment.Center))
            if (pager.currentPage < TutorialStep.FINISH.ordinal) {
                QuietButton(stringResource(R.string.tutorial_skip), Modifier.align(Alignment.CenterEnd)) {
                    go(TutorialStep.FINISH.ordinal)
                }
            }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            Step(TutorialStep.entries[page], active = page == pager.settledPage)
        }
        BottomArea {
            val last = pager.currentPage == TutorialStep.FINISH.ordinal
            val isDefault = remember(last) { last && isDefaultHomeScreen(context) }
            TactileButton(
                {
                    when {
                        !last -> go(pager.currentPage + 1)
                        isDefault -> onFinish()
                        else -> {
                            // Android opens the new home screen before it returns to this one,
                            // which would start the tutorial again
                            markAsFinished()
                            val roles = roleManager(context)
                            if (roles != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                role.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                            } else {
                                setDefaultHomeScreen(context)
                                onFinish()
                            }
                        }
                    }
                },
                Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(
                        when {
                            !last -> R.string.tutorial_next
                            isDefault -> R.string.tutorial_finish_button
                            else -> R.string.tutorial_make_home
                        }
                    )
                )
            }
            // The place is always reserved, so the button doesn't jump.
            Box(Modifier.heightIn(min = 48.dp)) {
                when {
                    pager.currentPage == 0 -> QuietButton(stringResource(R.string.tutorial_restore), onClick = restore)
                    last && !isDefault -> QuietButton(stringResource(R.string.tutorial_later), onClick = onFinish)
                }
            }
        }
    }
}

private fun roleManager(context: Context): RoleManager? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        context.getSystemService(RoleManager::class.java)?.takeIf { it.isRoleAvailable(RoleManager.ROLE_HOME) }
    } else null

@Composable
private fun Dots(current: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TutorialStep.entries.indices.forEach {
            val width by animateDpAsState(if (it == current) 22.dp else 8.dp, label = "dot")
            Spacer(
                Modifier.height(8.dp).width(width).background(
                    if (it == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    CircleShape
                )
            )
        }
    }
}

@Composable
private fun Step(step: TutorialStep, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val large = step == TutorialStep.WELCOME || step == TutorialStep.FINISH || step == TutorialStep.CONCEPT
        // Only one fox is alive at a time.
        Box(Modifier.widthIn(max = if (large) 300.dp else 130.dp).aspectRatio(1f)) {
            if (active || LocalInspectionMode.current) Mascot(
                when (step) {
                    TutorialStep.CONCEPT -> MascotMood.CALM
                    TutorialStep.WELCOME, TutorialStep.FINISH -> MascotMood.HAPPY
                    else -> MascotMood.IDLE
                },
                Modifier.fillMaxSize(), interactive = true
            )
        }
        Text(
            stringResource(step.title), style = MaterialTheme.typography.headlineLarge, color = colors.onBackground,
            textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(step.text), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 480.dp).padding(top = 8.dp, bottom = 20.dp)
        )
        Column(
            Modifier.widthIn(max = CONTENT_WIDTH).fillMaxWidth().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = { StepContent(step) }
        )
    }
}

@Composable
private fun ColumnScope.StepContent(step: TutorialStep) {
    val context = LocalContext.current
    when (step) {
        TutorialStep.WELCOME -> {}
        TutorialStep.CONCEPT -> FoxCard {
            Fact(Icons.Rounded.Block, R.string.tutorial_fact_quiet, R.string.tutorial_fact_quiet_text)
            RowDivider()
            Fact(Icons.Rounded.Lock, R.string.tutorial_fact_private, R.string.tutorial_concept_text_2)
        }

        TutorialStep.WALLPAPER -> {
            val wallpaper by preference { LauncherPreferences.scene().wallpaper() }
            WallpaperPicker(wallpaper) { LauncherPreferences.scene().wallpaper(it) }
            FoxCard {
                LinkRow(stringResource(R.string.wallpaper_choose_phone), stringResource(R.string.wallpaper_choose_phone_summary)) {
                    context.openWallpaperPicker()
                }
            }
        }

        TutorialStep.GESTURES -> {
            FoxCard {
                listOf(
                    Gesture.SWIPE_UP, Gesture.SWIPE_DOWN, Gesture.SWIPE_LEFT, Gesture.SWIPE_RIGHT, Gesture.LONG_CLICK
                ).forEachIndexed { index, gesture ->
                    if (index > 0) RowDivider()
                    GestureRow(gesture) { SelectActionActivity.selectAction(context, gesture) }
                }
            }
            FoxCard {
                Fact(Icons.Rounded.Search, R.string.tutorial_app_list_title, R.string.tutorial_app_list_text)
                RowDivider()
                Fact(Icons.Rounded.TouchApp, R.string.tutorial_fact_fox, R.string.tutorial_fact_fox_text)
            }
        }

        TutorialStep.TEMPTING -> TemptingApps()
        TutorialStep.NOTES -> Notes()
        TutorialStep.FINISH -> {}
    }
}

@Composable
private fun Fact(icon: ImageVector, title: Int, text: Int) =
    FoxRow(stringResource(title), summary = stringResource(text), leading = { RowIcon(icon) })

/** Apps which are made to be opened again and again. */
private val TEMPTING = setOf(
    "com.instagram.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.google.android.youtube",
    "com.facebook.katana", "com.facebook.lite", "com.twitter.android", "com.instagram.barcelona", "com.snapchat.android",
    "com.reddit.frontpage", "com.netflix.mediaclient", "com.pinterest", "com.linkedin.android", "com.amazon.mShop.android.shopping",
    "tv.twitch.android.app", "in.mohalla.sharechat", "in.mohalla.video", "com.discord", "com.tinder", "com.king.candycrushsaga",
    "com.supercell.clashofclans", "com.dts.freefireth", "com.pubg.imobile", "com.flipkart.android", "com.shein.india"
)
private const val TEMPTING_DELAY = 10

@Composable
private fun TemptingApps(viewModel: AppLaunchDelayViewModel = viewModel()) {
    val context = LocalContext.current
    val installed by (context.applicationContext as Application).apps.observeAsState(emptyList())
    val delays by viewModel.delays.collectAsStateWithLifecycle(emptyList())
    val tempting = remember(installed) {
        installed.filter { (it.getRawInfo() as? AppInfo)?.packageName in TEMPTING }
            .distinctBy { (it.getRawInfo() as AppInfo).packageName }
    }
    FoxCard {
        tempting.forEach { app ->
            val packageName = (app.getRawInfo() as AppInfo).packageName
            val delay = delays.firstOrNull { it.packageName == packageName }
            SwitchRow(app.getCustomLabel(context), delay?.enabled == true, leading = { AppIcon(app) }) {
                viewModel.updateDelay(packageName, delay?.delaySeconds?.takeIf { s -> s > 0 } ?: TEMPTING_DELAY, it)
            }
            RowDivider()
        }
        LinkRow(
            stringResource(if (tempting.isEmpty()) R.string.tutorial_tempting_choose else R.string.tutorial_tempting_more)
        ) { context.open<AppLaunchDelayActivity>() }
    }
}

@Composable
private fun Notes() {
    val context = LocalContext.current
    fun isAllowed() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    var allowed by remember { mutableStateOf(isAllowed()) }
    LifecycleResumeEffect(Unit) {
        allowed = isAllowed()
        onPauseOrDispose { }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    FoxCard {
        if (!allowed) {
            LinkRow(
                stringResource(R.string.tutorial_notes_allow), stringResource(R.string.tutorial_notes_allow_text),
                Icons.Rounded.NotificationsActive
            ) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) request.launch(Manifest.permission.POST_NOTIFICATIONS) }
        } else {
            FoxRow(
                stringResource(R.string.tutorial_notes_allowed),
                leading = { RowIcon(Icons.Rounded.CheckCircle, MaterialTheme.colorScheme.secondary) }
            )
        }
        RowDivider()
        val note by preference { LauncherPreferences.mindful().eveningNote() }
        SwitchRow(
            stringResource(R.string.settings_mindful_evening_note), note,
            stringResource(R.string.settings_mindful_evening_note_summary)
        ) { LauncherPreferences.mindful().eveningNote(it) }
    }
}
