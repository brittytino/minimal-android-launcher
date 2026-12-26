package de.brittytino.android.launcher.data

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.room.withTransaction
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.AppActivityEntity
import de.brittytino.android.launcher.game.FocusSessionEntity
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.PREFERENCE_VERSION
import de.brittytino.android.launcher.preferences.migratePreferencesToNewVersion
import de.brittytino.android.launcher.widgets.AppWidget
import de.brittytino.android.launcher.widgets.getAppWidgetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

/**
 * Everything the user has set up and achieved, as a file which belongs to them.
 *
 * It doesn't contain the password of the focus mode or a running session: the file isn't encrypted,
 * and restoring a backup must not be a way to end a session.
 */
object Backup {
    const val FILE_NAME = "fox-backup.json"
    const val MIME_TYPE = "application/json"
    private const val FORMAT = 1
    private const val MAX_SIZE = 16 * 1024 * 1024

    class InvalidBackupException(cause: Throwable? = null) : IOException("not a valid backup", cause)

    suspend fun write(context: Context, target: Uri) {
        val content = create(context)
        withContext(Dispatchers.IO) {
            // "wt": an existing file may be longer
            val stream = context.contentResolver.openOutputStream(target, "wt")
                ?: throw IOException("unable to open the file")
            stream.bufferedWriter().use { it.write(content) }
        }
    }

    suspend fun read(context: Context, source: Uri) {
        val content = withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openInputStream(source)
                ?: throw IOException("unable to open the file")
            stream.bufferedReader().use {
                val buffer = CharArray(8192)
                val text = StringBuilder()
                while (true) {
                    val count = it.read(buffer)
                    if (count < 0) break
                    text.append(buffer, 0, count)
                    if (text.length > MAX_SIZE) throw InvalidBackupException()
                }
                text.toString()
            }
        }
        restore(context, content)
    }

    internal suspend fun create(context: Context): String = withContext(Dispatchers.IO) {
        val database = AppDatabase.getDatabase(context)
        val preferences = JSONObject()
        LauncherPreferences.getSharedPreferences().all.forEach { (key, value) ->
            if (key !in FocusModeRepository.PRIVATE_KEYS && value != null) {
                preferences.put(key, encode(value))
            }
        }
        JSONObject()
            .put("format", FORMAT)
            .put("preferences", preferences)
            .put("delays", JSONArray(database.appLaunchDelayDao().getAll().map {
                JSONObject().put("app", it.packageName).put("seconds", it.delaySeconds).put("enabled", it.enabled)
            }))
            .put("sessions", JSONArray(database.progressDao().getSessions().map {
                JSONObject().put("day", it.epochDay).put("start", it.startMinuteOfDay)
                    .put("planned", it.plannedMinutes).put("focused", it.focusedMinutes).put("completed", it.completed)
            }))
            .put("activity", JSONArray(database.progressDao().getActivities().map {
                JSONObject().put("day", it.epochDay).put("app", it.packageName)
                    .put("opens", it.opens).put("resisted", it.resisted)
            }))
            .toString(2)
    }

    /** Reads everything before anything is changed. */
    internal suspend fun restore(context: Context, content: String) {
        val preferences: Map<String, Any>
        val delays: List<AppLaunchDelayEntity>
        val sessions: List<FocusSessionEntity>
        val activities: List<AppActivityEntity>
        try {
            val root = JSONObject(content)
            if (root.getInt("format") > FORMAT) throw InvalidBackupException()
            val stored = root.getJSONObject("preferences")
            preferences = stored.keys().asSequence()
                .filter { it !in FocusModeRepository.PRIVATE_KEYS }
                .associateWith { decode(stored.getJSONObject(it)) }
            val versionKey = context.getString(R.string.settings_internal_version_code_key)
            if ((preferences[versionKey] as? Int ?: -1) !in 1..PREFERENCE_VERSION) throw InvalidBackupException()
            delays = root.getJSONArray("delays").objects().map {
                AppLaunchDelayEntity(it.getString("app"), it.getInt("seconds"), it.getBoolean("enabled"))
            }
            sessions = root.getJSONArray("sessions").objects().map {
                FocusSessionEntity(
                    epochDay = it.getLong("day"), startMinuteOfDay = it.getInt("start"),
                    plannedMinutes = it.getInt("planned"), focusedMinutes = it.getInt("focused"),
                    completed = it.getBoolean("completed")
                )
            }
            activities = root.getJSONArray("activity").objects().map {
                AppActivityEntity(it.getLong("day"), it.getString("app"), it.getInt("opens"), it.getInt("resisted"))
            }
        } catch (e: JSONException) {
            throw InvalidBackupException(e)
        }

        withContext(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(context)
            database.withTransaction {
                database.appLaunchDelayDao().run { deleteAll(); insertAll(delays) }
                database.progressDao().run {
                    deleteSessions(); deleteActivities()
                    insertSessions(sessions); insertActivities(activities)
                }
            }
        }
        withContext(Dispatchers.Main) {
            LauncherPreferences.getSharedPreferences().let { current ->
                current.edit {
                    current.all.keys.filter { it !in FocusModeRepository.PRIVATE_KEYS && it !in preferences }
                        .forEach { remove(it) }
                    preferences.forEach { (key, value) ->
                        when (value) {
                            is Boolean -> putBoolean(key, value)
                            is Int -> putInt(key, value)
                            is Long -> putLong(key, value)
                            is Float -> putFloat(key, value)
                            is String -> putString(key, value)
                            is Set<*> -> putStringSet(key, value.map { it.toString() }.toSet())
                        }
                    }
                }
            }
            migratePreferencesToNewVersion(context)
            LauncherPreferences.internal().started(true)
            // The widgets of other apps are bound to one installation of the launcher.
            LauncherPreferences.widgets().widgets(
                LauncherPreferences.widgets().widgets().orEmpty().filter {
                    it !is AppWidget || context.getAppWidgetManager().getAppWidgetInfo(it.id) != null
                }.toSet()
            )
        }
    }

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }

    private fun encode(value: Any): JSONObject = when (value) {
        is Boolean -> entry("boolean", value)
        is Int -> entry("int", value)
        is Long -> entry("long", value)
        is Float -> entry("float", value.toDouble())
        is Set<*> -> entry("set", JSONArray(value))
        else -> entry("string", value.toString())
    }

    private fun entry(type: String, value: Any) = JSONObject().put("type", type).put("value", value)

    private fun decode(entry: JSONObject): Any = when (val type = entry.getString("type")) {
        "boolean" -> entry.getBoolean("value")
        "int" -> entry.getInt("value")
        "long" -> entry.getLong("value")
        "float" -> entry.getDouble("value").toFloat()
        "set" -> entry.getJSONArray("value").let { array -> (0 until array.length()).map { array.getString(it) }.toSet() }
        "string" -> entry.getString("value")
        else -> throw JSONException("unknown type $type")
    }
}
