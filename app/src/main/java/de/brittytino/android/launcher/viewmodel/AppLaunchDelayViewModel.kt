package de.brittytino.android.launcher.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.brittytino.android.launcher.data.AppDatabase
import de.brittytino.android.launcher.data.AppLaunchDelayEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class AppLaunchDelayViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).appLaunchDelayDao()

    val delays: Flow<List<AppLaunchDelayEntity>> = dao.getAllDelays()

    fun updateDelay(packageName: String, delay: Int, enabled: Boolean) {
        viewModelScope.launch { dao.insertOrUpdate(AppLaunchDelayEntity(packageName, delay, enabled)) }
    }
}
