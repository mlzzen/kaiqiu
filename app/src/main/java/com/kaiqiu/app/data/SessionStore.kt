package com.kaiqiu.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local, lightweight app state. Only the session token and non-sensitive profile
 * fields are persisted; the password is never stored anywhere.
 */
class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _token = MutableStateFlow(prefs.getString(KEY_TOKEN, "").orEmpty())
    val token: StateFlow<String> = _token.asStateFlow()

    private val _account = MutableStateFlow(loadAccount())
    val account: StateFlow<Account?> = _account.asStateFlow()

    private val _city = MutableStateFlow(loadCity())
    val city: StateFlow<City> = _city.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.key)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _playerHistory = MutableStateFlow(loadHistory())
    val playerHistory: StateFlow<List<String>> = _playerHistory.asStateFlow()

    init {
        // A profile without a token can never access protected endpoints.
        if (_token.value.isBlank() && _account.value != null) {
            _account.value = null
            prefs.edit().remove(KEY_ACCOUNT).apply()
        }
    }

    fun signIn(token: String, account: Account) {
        _token.value = token
        _account.value = account
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_ACCOUNT, account.rawJson)
            .apply()
    }

    fun updateAccount(account: Account) {
        _account.value = account
        prefs.edit().putString(KEY_ACCOUNT, account.rawJson).apply()
    }

    fun signOut() {
        _token.value = ""
        _account.value = null
        prefs.edit().remove(KEY_TOKEN).remove(KEY_ACCOUNT).apply()
    }

    fun setCity(city: City) {
        _city.value = city
        val json = JSONObject()
            .put("id", city.id)
            .put("name", city.name)
            .put("letter", city.letter)
        prefs.edit().putString(KEY_CITY, json.toString()).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME, mode.key).apply()
    }

    fun addPlayerHistory(query: String) {
        val keyword = query.trim()
        if (keyword.isEmpty()) return
        val next = (listOf(keyword) + _playerHistory.value.filterNot { it == keyword }).take(MAX_HISTORY)
        _playerHistory.value = next
        prefs.edit().putString(KEY_HISTORY, JSONArray(next).toString()).apply()
    }

    fun removePlayerHistory(query: String) {
        val next = _playerHistory.value.filterNot { it == query }
        _playerHistory.value = next
        prefs.edit().putString(KEY_HISTORY, JSONArray(next).toString()).apply()
    }

    fun clearPlayerHistory() {
        _playerHistory.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun loadAccount(): Account? {
        val raw = prefs.getString(KEY_ACCOUNT, null) ?: return null
        return runCatching { Account.fromJson(JSONObject(raw)) }.getOrNull()
    }

    private fun loadCity(): City {
        val raw = prefs.getString(KEY_CITY, null) ?: return City()
        return runCatching {
            val json = JSONObject(raw)
            City(
                id = json.trimmed("id").ifBlank { "33008" },
                name = json.trimmed("name").ifBlank { "成都市" },
                letter = json.trimmed("letter"),
            )
        }.getOrElse { City() }
    }

    private fun loadHistory(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching { JSONArray(raw).toStringList().filter { it.isNotBlank() } }.getOrElse { emptyList() }
    }

    companion object {
        const val PREFS_NAME = "kaiqiu_session"
        private const val KEY_TOKEN = "token"
        private const val KEY_ACCOUNT = "account_json"
        private const val KEY_CITY = "city_json"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_HISTORY = "player_search_history"
        private const val MAX_HISTORY = 10
    }
}
