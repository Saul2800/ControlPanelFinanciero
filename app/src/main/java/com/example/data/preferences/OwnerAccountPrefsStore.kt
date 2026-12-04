package com.example.data.preferences

import android.content.SharedPreferences
import com.example.data.model.CuentaEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class OwnerAccountPrefsSnapshot(
    val visibilityOverrides: Map<Pair<Long, Long>, Boolean> = emptyMap(),
    val enabledOverrides: Map<Pair<Long, Long>, Boolean> = emptyMap()
) {
    fun isVisible(cuenta: CuentaEntity, duenoId: Long?): Boolean {
        if (duenoId == null || duenoId <= 0L) return cuenta.visibleEnDashboard
        return visibilityOverrides[cuenta.id to duenoId] ?: cuenta.visibleEnDashboard
    }

    fun isEnabled(cuenta: CuentaEntity, duenoId: Long?): Boolean {
        if (duenoId == null || duenoId <= 0L) return cuenta.habilitada
        return enabledOverrides[cuenta.id to duenoId] ?: cuenta.habilitada
    }
}

class OwnerAccountPrefsStore(
    private val prefs: SharedPreferences? = null
) {
    private companion object {
        const val KEY_VISIBLE_MAP = "owner_account_visible_map"
        const val KEY_ENABLED_MAP = "owner_account_enabled_map"
    }

    private val lock = Any()
    private val _flow = MutableStateFlow(loadFromPrefs())
    val flow: StateFlow<OwnerAccountPrefsSnapshot> = _flow.asStateFlow()

    fun snapshot(): OwnerAccountPrefsSnapshot = _flow.value

    fun setVisibleForOwner(cuentaId: Long, duenoId: Long, visible: Boolean) {
        updateMaps { current ->
            current.copy(
                visibilityOverrides = current.visibilityOverrides + ((cuentaId to duenoId) to visible)
            )
        }
    }

    fun setVisibleOverrides(updates: Map<Pair<Long, Long>, Boolean>) {
        if (updates.isEmpty()) return
        updateMaps { current ->
            current.copy(visibilityOverrides = current.visibilityOverrides + updates)
        }
    }

    fun setEnabledForOwner(cuentaId: Long, duenoId: Long, enabled: Boolean) {
        updateMaps { current ->
            current.copy(
                enabledOverrides = current.enabledOverrides + ((cuentaId to duenoId) to enabled)
            )
        }
    }

    fun setEnabledOverrides(updates: Map<Pair<Long, Long>, Boolean>) {
        if (updates.isEmpty()) return
        updateMaps { current ->
            current.copy(enabledOverrides = current.enabledOverrides + updates)
        }
    }

    fun clearAccount(cuentaId: Long) {
        updateMaps { current ->
            current.copy(
                visibilityOverrides = current.visibilityOverrides.filterKeys { it.first != cuentaId },
                enabledOverrides = current.enabledOverrides.filterKeys { it.first != cuentaId }
            )
        }
    }

    fun clearAll() {
        updateMaps { OwnerAccountPrefsSnapshot() }
    }

    private inline fun updateMaps(transform: (OwnerAccountPrefsSnapshot) -> OwnerAccountPrefsSnapshot) {
        synchronized(lock) {
            val updated = transform(_flow.value)
            saveToPrefs(updated)
            _flow.value = updated
        }
    }

    private fun loadFromPrefs(): OwnerAccountPrefsSnapshot {
        val p = prefs ?: return OwnerAccountPrefsSnapshot()
        return OwnerAccountPrefsSnapshot(
            visibilityOverrides = decodeMap(p.getString(KEY_VISIBLE_MAP, null)),
            enabledOverrides = decodeMap(p.getString(KEY_ENABLED_MAP, null))
        )
    }

    private fun saveToPrefs(snapshot: OwnerAccountPrefsSnapshot) {
        val p = prefs ?: return
        p.edit()
            .putString(KEY_VISIBLE_MAP, encodeMap(snapshot.visibilityOverrides))
            .putString(KEY_ENABLED_MAP, encodeMap(snapshot.enabledOverrides))
            .apply()
    }

    private fun encodeMap(map: Map<Pair<Long, Long>, Boolean>): String {
        val json = JSONObject()
        for ((pair, value) in map) {
            json.put("${pair.first}:${pair.second}", value)
        }
        return json.toString()
    }

    private fun decodeMap(raw: String?): Map<Pair<Long, Long>, Boolean> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val json = JSONObject(raw)
            val result = LinkedHashMap<Pair<Long, Long>, Boolean>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val parts = k.split(":")
                if (parts.size == 2) {
                    val cId = parts[0].toLongOrNull()
                    val dId = parts[1].toLongOrNull()
                    if (cId != null && dId != null) {
                        result[cId to dId] = json.optBoolean(k, true)
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
