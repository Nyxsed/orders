package ru.nyxsed.orders.ui

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.nyxsed.orders.ai.MatchAnalysis
import ru.nyxsed.orders.ai.RosterAdvice
import ru.nyxsed.orders.ai.RosterAdviceCodec

private val Context.analysisDataStore: DataStore<Preferences> by preferencesDataStore(name = "orders_ai_prefs")

/** Keeps the latest structured match advice for each roster. */
class AnalysisViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = application.applicationContext.analysisDataStore

    private val _adviceByCode = MutableStateFlow<Map<String, RosterAdvice>>(emptyMap())
    val adviceByCode: StateFlow<Map<String, RosterAdvice>> = _adviceByCode.asStateFlow()

    init {
        viewModelScope.launch {
            val preferences = runCatching { dataStore.data.first() }.getOrNull()
            _adviceByCode.value = RosterAdviceCodec.decode(preferences?.get(ADVICE_KEY))
        }
    }

    fun saveAdvice(rosterCodes: List<String>, meta: String, analysis: MatchAnalysis) {
        val codes = rosterCodes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (codes.isEmpty()) return
        val advice = RosterAdvice(
            analysis = analysis,
            meta = meta,
            createdAt = System.currentTimeMillis()
        )
        val updated = _adviceByCode.value.toMutableMap()
        codes.forEach { code -> updated[code] = advice }
        _adviceByCode.value = updated
        viewModelScope.launch {
            runCatching {
                dataStore.edit { prefs -> prefs[ADVICE_KEY] = RosterAdviceCodec.encode(updated) }
            }
        }
    }

    fun clearAllAdvice() {
        if (_adviceByCode.value.isEmpty()) return
        _adviceByCode.value = emptyMap()
        viewModelScope.launch {
            runCatching {
                dataStore.edit { prefs -> prefs.remove(ADVICE_KEY) }
            }
        }
    }

    private companion object {
        val ADVICE_KEY = stringPreferencesKey("roster_advice_json")
    }
}
