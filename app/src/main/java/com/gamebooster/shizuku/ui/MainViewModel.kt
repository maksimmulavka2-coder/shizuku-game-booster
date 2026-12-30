package com.gamebooster.shizuku.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.shizuku.R
import com.gamebooster.shizuku.apps.AppInfo
import com.gamebooster.shizuku.apps.AppsRepository
import com.gamebooster.shizuku.boost.BoostManager
import com.gamebooster.shizuku.shizuku.ShizukuManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val boostManager = BoostManager(app)

    val shizukuStatus: StateFlow<ShizukuManager.Status> = ShizukuManager.status
    val boostState: StateFlow<BoostManager.BoostState> = boostManager.state
    val enabledTweaks: StateFlow<Set<String>> = boostManager.enabledTweaks
    val tweaks = boostManager.tweaks

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        ShizukuManager.init()
        viewModelScope.launch {
            _apps.value = AppsRepository.loadLaunchableApps(app)
        }
    }

    fun refreshStatus() = ShizukuManager.refresh()

    fun requestShizukuPermission() = ShizukuManager.requestPermission()

    fun clearMessage() {
        _message.value = null
    }

    fun setTweakEnabled(id: String, enabled: Boolean) = boostManager.setTweakEnabled(id, enabled)

    fun toggleBoost() {
        if (_busy.value) return
        if (shizukuStatus.value != ShizukuManager.Status.READY) {
            _message.value = getString(R.string.boost_shizuku_not_ready)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                if (boostState.value.active) {
                    boostManager.restore()
                    _message.value = getString(R.string.boost_restored)
                } else {
                    boostManager.apply()
                    _message.value = getString(R.string.boost_applied)
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun launchGame(packageName: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                if (shizukuStatus.value == ShizukuManager.Status.READY && !boostState.value.active) {
                    boostManager.apply()
                }
                val app = getApplication<Application>()
                val intent = app.packageManager.getLaunchIntentForPackage(packageName)
                if (intent == null) {
                    _message.value = getString(R.string.game_launch_failed, packageName)
                } else {
                    app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    private fun getString(resId: Int, vararg args: Any): String =
        getApplication<Application>().getString(resId, *args)
}
