package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dnevnik_lo_prefs")

class UserPreferences(private val context: Context) {

    private object Keys {
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DARK_THEME_MODE = intPreferencesKey("dark_theme_mode") // 0 = System, 1 = Light, 2 = Dark
        val IS_ADMIN_MODE = booleanPreferencesKey("is_admin_mode")
        val ADMIN_PIN = stringPreferencesKey("admin_pin")
        val PORTAL_COOKIES = stringPreferencesKey("portal_cookies")
        val SELECTED_TERM = intPreferencesKey("selected_term")
        val PORTAL_BASE_URL = stringPreferencesKey("portal_base_url")
    }

    val useDynamicColor: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.USE_DYNAMIC_COLOR] ?: true
    }

    val darkThemeMode: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME_MODE] ?: 0
    }

    val isAdminMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_ADMIN_MODE] ?: false
    }

    val adminPin: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ADMIN_PIN] ?: DEFAULT_ADMIN_PIN
    }

    val portalCookies: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.PORTAL_COOKIES] ?: ""
    }

    val selectedTerm: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_TERM] ?: 2
    }

    val portalBaseUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.PORTAL_BASE_URL] ?: DEFAULT_PORTAL_URL
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDarkThemeMode(mode: Int) {
        context.dataStore.edit { it[Keys.DARK_THEME_MODE] = mode }
    }

    suspend fun setAdminMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_ADMIN_MODE] = enabled }
    }

    suspend fun setAdminPin(pin: String) {
        context.dataStore.edit { it[Keys.ADMIN_PIN] = pin }
    }

    suspend fun setPortalCookies(cookies: String) {
        context.dataStore.edit { it[Keys.PORTAL_COOKIES] = cookies }
    }

    suspend fun setSelectedTerm(term: Int) {
        context.dataStore.edit { it[Keys.SELECTED_TERM] = term }
    }

    suspend fun setPortalBaseUrl(url: String) {
        context.dataStore.edit { it[Keys.PORTAL_BASE_URL] = url }
    }

    companion object {
        const val DEFAULT_ADMIN_PIN = "2026"
        const val DEFAULT_PORTAL_URL = "https://e-school.obr.lenreg.ru"
    }
}
