package de.brittytino.android.launcher

import de.brittytino.android.launcher.mindful.FocusPlan
import de.brittytino.android.launcher.mindful.FoxNotes
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Build
import android.os.Build.VERSION_CODES
import android.os.UserHandle
import androidx.core.content.ContextCompat
import androidx.lifecycle.MutableLiveData
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.preference.PreferenceManager
import de.brittytino.android.launcher.actions.TorchManager
import de.brittytino.android.launcher.apps.AbstractAppInfo
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.apps.isPrivateSpaceLocked
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.PREFERENCE_VERSION
import de.brittytino.android.launcher.preferences.migratePreferencesToNewVersion
import de.brittytino.android.launcher.preferences.resetPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.system.exitProcess
import kotlinx.coroutines.SupervisorJob
import de.brittytino.android.launcher.data.AppDatabase
import de.brittytino.android.launcher.data.FocusModeRepository
import de.brittytino.android.launcher.data.FocusSessionController
import de.brittytino.android.launcher.game.ProgressRepository
import de.brittytino.android.launcher.leetcode.api.LeetCodeApi
import de.brittytino.android.launcher.leetcode.data.LeetCodeRepository
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor


const val APP_WIDGET_HOST_ID = 42


private const val RELOAD_DELAY_MS = 300L

class Application : android.app.Application() {
    val apps = MutableLiveData<List<AbstractDetailedAppInfo>>()
    val privateSpaceLocked = MutableLiveData<Boolean>()
    lateinit var appWidgetHost: AppWidgetHost
    lateinit var appWidgetManager: AppWidgetManager
    lateinit var leetCodeRepository: LeetCodeRepository
    val progressRepository: ProgressRepository by lazy {
        ProgressRepository(
            AppDatabase.getDatabase(this).progressDao(),
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }
    val focusController: FocusSessionController by lazy {
        FocusSessionController(FocusModeRepository(this), progressRepository::recordSession)
    }

    private val profileAvailabilityBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // TODO: only update specific apps
            // use Intent.EXTRA_USER
            loadApps()
        }
    }

    // TODO: only update specific apps
    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(p0: String?, p1: UserHandle?) {
            loadApps()
        }

        override fun onPackageAdded(p0: String?, p1: UserHandle?) {
            loadApps()
        }

        override fun onPackageChanged(p0: String?, p1: UserHandle?) {
            loadApps()
        }

        override fun onPackagesAvailable(p0: Array<out String>?, p1: UserHandle?, p2: Boolean) {
            // TODO
        }

        override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) {
            // TODO
        }

        override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) {
            // TODO
        }

        override fun onPackagesUnavailable(p0: Array<out String>?, p1: UserHandle?, p2: Boolean) {
            // TODO
        }

        override fun onPackageLoadingProgressChanged(
            packageName: String,
            user: UserHandle,
            progress: Float
        ) {
            // TODO
        }

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle
        ) {
            // TODO
        }
    }

    var torchManager: TorchManager? = null
    private var customAppNames: HashMap<AbstractAppInfo, String>? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, pref ->
        if (pref == getString(R.string.settings_apps_custom_names_key)) {
            customAppNames = LauncherPreferences.apps().customNames()
        } else if (pref == LauncherPreferences.apps().keys().pinnedShortcuts()) {
            loadApps()
        } else if (pref == FocusModeRepository.KEY_FOCUS_STATE) {
            FoxNotes.scheduleSessionEnd(this, focusController)
        } else if (pref == LauncherPreferences.mindful().keys().eveningNote()) {
            FoxNotes.scheduleEvening(this)
        } else if (pref?.startsWith("mindful.plan_") == true) {
            FocusPlan.schedule(this)
        }
    }

    override fun onCreate() {
        super.onCreate()
        // TODO  Error: Invalid resource ID 0x00000000.
        // DynamicColors.applyToActivitiesIfAvailable(this)

        val existingHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            sendCrashNotification(this@Application, throwable)
            existingHandler?.uncaughtException(thread, throwable)
            exitProcess(1)
        }


        // minSdk is 23 (M), so this is always satisfied — initialise unconditionally.
        torchManager = TorchManager(this)
        
        // Init LeetCode Repository
        val db = AppDatabase.getDatabase(this)
        val interceptor = HttpLoggingInterceptor().apply {
             level = if(BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val retrofit = Retrofit.Builder()
            .baseUrl("https://leetcode.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val api = retrofit.create(LeetCodeApi::class.java)
        leetCodeRepository = LeetCodeRepository(api, db.leetCodeDao())

        appWidgetHost = AppWidgetHost(this.applicationContext, APP_WIDGET_HOST_ID)
        appWidgetManager = AppWidgetManager.getInstance(this.applicationContext)


        val preferences = PreferenceManager.getDefaultSharedPreferences(this)
        LauncherPreferences.init(preferences, this.resources)

        // The setup may be interrupted, for example while the user chooses a wallpaper.
        val isSetUp = LauncherPreferences.internal().versionCode() == PREFERENCE_VERSION

        // Try to restore old preferences
        migratePreferencesToNewVersion(this)

        // First time opening the app: set defaults
        // The tutorial is started from HomeActivity#onStart, as starting it here is blocked by android
        if (!LauncherPreferences.internal().started() && !isSetUp) {
            resetPreferences(this)
        }


        LauncherPreferences.getSharedPreferences()
            .registerOnSharedPreferenceChangeListener(listener)


        val launcherApps = getSystemService(LAUNCHER_APPS_SERVICE) as LauncherApps
        launcherApps.registerCallback(launcherAppsCallback)

        if (Build.VERSION.SDK_INT >= VERSION_CODES.N) {
            val filter = IntentFilter().also {
                if (Build.VERSION.SDK_INT >= VERSION_CODES.VANILLA_ICE_CREAM) {
                    it.addAction(Intent.ACTION_PROFILE_AVAILABLE)
                    it.addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                } else {
                    it.addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                    it.addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                }
            }
            ContextCompat.registerReceiver(
                this, profileAvailabilityBroadcastReceiver, filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }

        if (Build.VERSION.SDK_INT >= VERSION_CODES.N_MR1) {
            removeUnusedShortcuts(this)
        }
        loadApps()

        createNotificationChannels(this)
        // alarms don't survive a restart of the device, but the launcher is always started then
        FoxNotes.scheduleSessionEnd(this, focusController)
        FoxNotes.scheduleEvening(this)
        FocusPlan.schedule(this)
    }

    fun getCustomAppNames(): HashMap<AbstractAppInfo, String> {
        return (customAppNames ?: LauncherPreferences.apps().customNames() ?: HashMap())
            .also { customAppNames = it }
    }

    private var loadingApps: Job? = null

    @Synchronized
    private fun loadApps() {
        privateSpaceLocked.postValue(isPrivateSpaceLocked(this))
        // Android reports many changes at once, for example while the apps are being updated
        val delay = if (loadingApps == null) 0L else RELOAD_DELAY_MS
        loadingApps?.cancel()
        loadingApps = CoroutineScope(Dispatchers.Default).launch {
            delay(delay)
            val loaded = getApps(packageManager, applicationContext)
            ensureActive()
            apps.postValue(loaded)
        }
    }
}
