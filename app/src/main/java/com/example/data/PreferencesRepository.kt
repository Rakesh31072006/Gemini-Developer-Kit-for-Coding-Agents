package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.skillMcpDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "skillmcp_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SAVED_SKILL_IDS = stringSetPreferencesKey("saved_skill_ids")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLOBAL_INSTALL = booleanPreferencesKey("global_install")
        val CUSTOM_MCP_URL = stringPreferencesKey("custom_mcp_url")
    }

    val savedSkillIds: Flow<Set<String>> = context.skillMcpDataStore.data.map { prefs ->
        prefs[Keys.SAVED_SKILL_IDS] ?: setOf("gemini-api-dev", "gemini-docs-mcp")
    }

    val themeMode: Flow<ThemeMode> = context.skillMcpDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val globalInstall: Flow<Boolean> = context.skillMcpDataStore.data.map { prefs ->
        prefs[Keys.GLOBAL_INSTALL] ?: true
    }

    val mcpEndpointUrl: Flow<String> = context.skillMcpDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_MCP_URL] ?: SkillsCatalog.OFFICIAL_MCP_URL
    }

    suspend fun toggleSavedSkill(skillId: String) {
        context.skillMcpDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SKILL_IDS]?.toMutableSet()
                ?: mutableSetOf("gemini-api-dev", "gemini-docs-mcp")
            if (current.contains(skillId)) {
                current.remove(skillId)
            } else {
                current.add(skillId)
            }
            prefs[Keys.SAVED_SKILL_IDS] = current
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.skillMcpDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setGlobalInstall(enabled: Boolean) {
        context.skillMcpDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_INSTALL] = enabled
        }
    }

    suspend fun setMcpEndpointUrl(url: String) {
        context.skillMcpDataStore.edit { prefs ->
            val cleaned = url.trim().ifBlank { SkillsCatalog.OFFICIAL_MCP_URL }
            prefs[Keys.CUSTOM_MCP_URL] = cleaned
        }
    }
}
