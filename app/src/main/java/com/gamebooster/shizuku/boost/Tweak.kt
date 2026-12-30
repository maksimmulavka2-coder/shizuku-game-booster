package com.gamebooster.shizuku.boost

import android.os.Build
import androidx.annotation.StringRes
import com.gamebooster.shizuku.R
import com.gamebooster.shizuku.shizuku.Shell

sealed class Tweak(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val minApi: Int = Build.VERSION_CODES.O
) {
    val isSupported: Boolean get() = Build.VERSION.SDK_INT >= minApi

    abstract fun apply(): Map<String, String>

    abstract fun restore(saved: Map<String, String>)

    companion object {
        val all: List<Tweak> = listOf(
            KillBackgroundTweak,
            AnimationsTweak,
            PerformanceModeTweak,
            DoNotDisturbTweak,
            RefreshRateTweak,
            BatterySaverTweak
        )
    }
}

object KillBackgroundTweak : Tweak(
    id = "kill_background",
    titleRes = R.string.tweak_kill_title,
    descriptionRes = R.string.tweak_kill_desc
) {
    override fun apply(): Map<String, String> {
        Shell.execChecked("am kill-all")
        return emptyMap()
    }

    override fun restore(saved: Map<String, String>) = Unit
}

object AnimationsTweak : Tweak(
    id = "animations",
    titleRes = R.string.tweak_animations_title,
    descriptionRes = R.string.tweak_animations_desc
) {
    private val keys = listOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale"
    )

    override fun apply(): Map<String, String> {
        val saved = keys.associateWith { Shell.execChecked("settings get global $it") }
        keys.forEach { Shell.execChecked("settings put global $it 0") }
        return saved
    }

    override fun restore(saved: Map<String, String>) {
        saved.forEach { (key, value) ->
            if (value == "null") {
                Shell.exec("settings delete global $key")
            } else {
                Shell.exec("settings put global $key $value")
            }
        }
    }
}

object PerformanceModeTweak : Tweak(
    id = "performance_mode",
    titleRes = R.string.tweak_performance_title,
    descriptionRes = R.string.tweak_performance_desc,
    minApi = Build.VERSION_CODES.Q
) {
    override fun apply(): Map<String, String> {
        Shell.execChecked("cmd power set-fixed-performance-mode-enabled true")
        return emptyMap()
    }

    override fun restore(saved: Map<String, String>) {
        Shell.exec("cmd power set-fixed-performance-mode-enabled false")
    }
}

object DoNotDisturbTweak : Tweak(
    id = "do_not_disturb",
    titleRes = R.string.tweak_dnd_title,
    descriptionRes = R.string.tweak_dnd_desc,
    minApi = Build.VERSION_CODES.O_MR1
) {
    override fun apply(): Map<String, String> {
        val zenMode = Shell.execChecked("settings get global zen_mode")
        Shell.execChecked("cmd notification set_dnd priority")
        return mapOf("zen_mode" to zenMode)
    }

    override fun restore(saved: Map<String, String>) {
        val mode = when (saved["zen_mode"]) {
            "1" -> "priority"
            "2" -> "none"
            "3" -> "alarms"
            else -> "off"
        }
        Shell.exec("cmd notification set_dnd $mode")
    }
}

object RefreshRateTweak : Tweak(
    id = "refresh_rate",
    titleRes = R.string.tweak_refresh_title,
    descriptionRes = R.string.tweak_refresh_desc
) {
    override fun apply(): Map<String, String> {
        val peak = Shell.execChecked("settings get system peak_refresh_rate")
        val peakValue = peak.toFloatOrNull()
        check(peakValue != null && peakValue > 0f) {
            "устройство не сообщает peak_refresh_rate"
        }
        val oldMin = Shell.execChecked("settings get system min_refresh_rate")
        Shell.execChecked("settings put system min_refresh_rate $peak")
        Shell.execChecked("settings put system peak_refresh_rate $peak")
        return mapOf("min_refresh_rate" to oldMin, "peak_refresh_rate" to peak)
    }

    override fun restore(saved: Map<String, String>) {
        saved.forEach { (key, value) ->
            if (value == "null") {
                Shell.exec("settings delete system $key")
            } else {
                Shell.exec("settings put system $key $value")
            }
        }
    }
}

object BatterySaverTweak : Tweak(
    id = "battery_saver",
    titleRes = R.string.tweak_battery_title,
    descriptionRes = R.string.tweak_battery_desc
) {
    override fun apply(): Map<String, String> {
        val saved = Shell.execChecked("settings get global low_power")
        Shell.execChecked("settings put global low_power 0")
        return mapOf("low_power" to saved)
    }

    override fun restore(saved: Map<String, String>) {
        when (val value = saved["low_power"]) {
            "null" -> Shell.exec("settings delete global low_power")
            null -> Unit
            else -> Shell.exec("settings put global low_power $value")
        }
    }
}
