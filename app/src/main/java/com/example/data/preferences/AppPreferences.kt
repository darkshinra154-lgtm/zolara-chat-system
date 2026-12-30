package com.example.data.preferences

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.digitalChatDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "digital_chat_preferences"
)

enum class AppLanguageMode(val code: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(raw: String?): AppLanguageMode =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(raw: String?): AppThemeMode =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

data class UserPreferences(
    val languageMode: AppLanguageMode = AppLanguageMode.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true
)

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.digitalChatDataStore.data.map { prefs ->
        UserPreferences(
            languageMode = AppLanguageMode.fromCode(prefs[Keys.LANGUAGE_MODE]),
            themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setLanguageMode(mode: AppLanguageMode) {
        context.digitalChatDataStore.edit { it[Keys.LANGUAGE_MODE] = mode.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.digitalChatDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.digitalChatDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}

fun resolveLocale(mode: AppLanguageMode): Locale {
    return when (mode) {
        AppLanguageMode.ARABIC -> Locale("ar")
        AppLanguageMode.ENGLISH -> Locale("en")
        AppLanguageMode.SYSTEM -> {
            val deviceLang = Locale.getDefault().language.lowercase(Locale.ROOT)
            if (deviceLang == "ar") Locale("ar") else Locale("en")
        }
    }
}

fun Context.createLocalizedContext(locale: Locale): Context {
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    val configContext = createConfigurationContext(config)
    return object : ContextWrapper(this) {
        override fun getResources(): Resources = configContext.resources
        override fun getAssets(): AssetManager = configContext.assets
    }
}
