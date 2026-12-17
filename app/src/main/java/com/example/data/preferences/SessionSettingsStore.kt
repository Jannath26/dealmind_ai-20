package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.EngineType
import com.example.domain.model.HindsightSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "dealmind_prefs")

class SessionSettingsStore(private val context: Context) {
    private object Keys {
        val ENGINE_TYPE = stringPreferencesKey("engine_type")
        val API_URL = stringPreferencesKey("hindsight_api_url")
        val BANK_ID_OVERRIDE = stringPreferencesKey("bank_id_override")
        val ACTIVE_DEAL_ID = stringPreferencesKey("active_deal_id")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    // Security requirement: User-entered API tokens remain strictly in session memory
    // and are never persisted to DataStore, SharedPreferences, Room, or exported files.
    private val _sessionHindsightToken = MutableStateFlow("")
    val sessionHindsightToken: StateFlow<String> = _sessionHindsightToken.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.ACTIVE_LOCAL)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _lastTestMessage = MutableStateFlow(
        "Instant Local Demo Engine active — persistent Room memory with zero credentials."
    )
    val lastTestMessage: StateFlow<String> = _lastTestMessage.asStateFlow()

    val settingsFlow: Flow<HindsightSettings> = context.dataStore.data.map { prefs ->
        val engine = prefs[Keys.ENGINE_TYPE]?.let { name ->
            EngineType.entries.firstOrNull { it.name == name }
        } ?: EngineType.LOCAL_DEMO
        val url = prefs[Keys.API_URL] ?: when (engine) {
            EngineType.SELF_HOSTED -> "http://localhost:8888"
            else -> "https://api.hindsight.ai"
        }
        HindsightSettings(
            engineType = engine,
            apiUrl = url,
            bankIdOverride = prefs[Keys.BANK_ID_OVERRIDE].orEmpty(),
            connectionStatus = _connectionStatus.value,
            lastTestMessage = _lastTestMessage.value,
            darkMode = prefs[Keys.DARK_MODE] ?: false
        )
    }

    val activeDealIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_DEAL_ID] ?: "deal_acme"
    }

    fun setSessionToken(token: String) {
        _sessionHindsightToken.value = token.trim()
    }

    fun clearSessionKeys() {
        _sessionHindsightToken.value = ""
        _connectionStatus.value = ConnectionStatus.ACTIVE_LOCAL
        _lastTestMessage.value = "Session credentials cleared. Local Demo Engine active."
    }

    fun updateConnectionResult(status: ConnectionStatus, message: String) {
        _connectionStatus.value = status
        _lastTestMessage.value = message
    }

    suspend fun savePreferences(
        engineType: EngineType,
        apiUrl: String,
        bankIdOverride: String,
        darkMode: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENGINE_TYPE] = engineType.name
            prefs[Keys.API_URL] = apiUrl.trim()
            prefs[Keys.BANK_ID_OVERRIDE] = bankIdOverride.trim()
            prefs[Keys.DARK_MODE] = darkMode
        }
        if (engineType == EngineType.LOCAL_DEMO) {
            _connectionStatus.value = ConnectionStatus.ACTIVE_LOCAL
            _lastTestMessage.value = "Instant Local Demo Engine active."
        }
    }

    suspend fun setActiveDealId(dealId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_DEAL_ID] = dealId
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }
}
