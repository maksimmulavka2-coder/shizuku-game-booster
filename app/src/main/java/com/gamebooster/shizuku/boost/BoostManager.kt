package com.gamebooster.shizuku.boost

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class BoostManager(context: Context) {

    data class BoostState(
        val active: Boolean,
        val applied: Set<String>,
        val errors: Map<String, String>
    )

    private val prefs = context.getSharedPreferences("boost", Context.MODE_PRIVATE)

    val tweaks: List<Tweak> = Tweak.all

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<BoostState> = _state.asStateFlow()

    private val _enabledTweaks = MutableStateFlow(readEnabledTweaks())
    val enabledTweaks: StateFlow<Set<String>> = _enabledTweaks.asStateFlow()

    fun setTweakEnabled(id: String, enabled: Boolean) {
        val updated = _enabledTweaks.value.toMutableSet().apply {
            if (enabled) add(id) else remove(id)
        }
        prefs.edit().putStringSet(KEY_ENABLED, updated).apply()
        _enabledTweaks.value = updated
    }

    suspend fun apply(): BoostState = withContext(Dispatchers.IO) {
        val saved = JSONObject(prefs.getString(KEY_SAVED, "{}").orEmpty())
        val applied = mutableSetOf<String>()
        val errors = mutableMapOf<String, String>()

        for (tweak in tweaks) {
            if (!tweak.isSupported || tweak.id !in _enabledTweaks.value) continue
            if (saved.has(tweak.id)) {
                applied += tweak.id
                continue
            }
            try {
                val values = tweak.apply()
                saved.put(tweak.id, JSONObject(values))
                applied += tweak.id
            } catch (e: Exception) {
                errors[tweak.id] = e.message ?: e.javaClass.simpleName
            }
        }

        prefs.edit()
            .putString(KEY_SAVED, saved.toString())
            .putBoolean(KEY_ACTIVE, true)
            .apply()
        BoostState(active = true, applied = applied, errors = errors).also { _state.value = it }
    }

    suspend fun restore(): BoostState = withContext(Dispatchers.IO) {
        val saved = JSONObject(prefs.getString(KEY_SAVED, "{}").orEmpty())
        val errors = mutableMapOf<String, String>()

        for (tweak in tweaks.reversed()) {
            val values = saved.optJSONObject(tweak.id) ?: continue
            val map = values.keys().asSequence().associateWith { values.getString(it) }
            try {
                tweak.restore(map)
                saved.remove(tweak.id)
            } catch (e: Exception) {
                errors[tweak.id] = e.message ?: e.javaClass.simpleName
            }
        }

        prefs.edit()
            .putString(KEY_SAVED, saved.toString())
            .putBoolean(KEY_ACTIVE, false)
            .apply()
        BoostState(active = false, applied = emptySet(), errors = errors).also { _state.value = it }
    }

    private fun readState(): BoostState {
        val saved = JSONObject(prefs.getString(KEY_SAVED, "{}").orEmpty())
        return BoostState(
            active = prefs.getBoolean(KEY_ACTIVE, false),
            applied = saved.keys().asSequence().toSet(),
            errors = emptyMap()
        )
    }

    private fun readEnabledTweaks(): Set<String> {
        val defaults = tweaks.map { it.id }.toSet()
        return prefs.getStringSet(KEY_ENABLED, defaults).orEmpty().toSet()
    }

    private companion object {
        const val KEY_SAVED = "saved_values"
        const val KEY_ACTIVE = "active"
        const val KEY_ENABLED = "enabled_tweaks"
    }
}
