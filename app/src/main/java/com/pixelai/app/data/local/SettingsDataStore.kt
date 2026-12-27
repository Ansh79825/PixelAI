package com.pixelai.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pixelai.app.BuildConfig
import com.pixelai.app.domain.model.AppUserSettings
import com.pixelai.app.domain.model.ExportFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "pixelai_prefs")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val settingsFlow: Flow<AppUserSettings> = context.dataStore.data.map { prefs ->
        val formatName = prefs[KEY_EXPORT_FORMAT] ?: ExportFormat.JPEG.name
        AppUserSettings(
            backendBaseUrl = prefs[KEY_BACKEND_URL] ?: BuildConfig.DEFAULT_BACKEND_URL,
            aiUploadConsentGranted = prefs[KEY_AI_CONSENT] ?: false,
            offlineDemoMode = prefs[KEY_OFFLINE_DEMO] ?: true,
            onboardingCompleted = prefs[KEY_ONBOARDING_DONE] ?: false,
            defaultExportFormat = runCatching { ExportFormat.valueOf(formatName) }
                .getOrDefault(ExportFormat.JPEG),
            defaultExportQuality = (prefs[KEY_EXPORT_QUALITY] ?: 92).coerceIn(50, 100)
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun setAiUploadConsent(granted: Boolean) {
        context.dataStore.edit { it[KEY_AI_CONSENT] = granted }
    }

    suspend fun setOfflineDemoMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_OFFLINE_DEMO] = enabled }
    }

    suspend fun setBackendUrl(url: String) {
        val clean = url.trim().let { if (it.endsWith("/")) it else "$it/" }
        context.dataStore.edit { it[KEY_BACKEND_URL] = clean }
    }

    suspend fun setDefaultExport(format: ExportFormat, quality: Int) {
        context.dataStore.edit {
            it[KEY_EXPORT_FORMAT] = format.name
            it[KEY_EXPORT_QUALITY] = quality.coerceIn(50, 100)
        }
    }

    private companion object {
        val KEY_BACKEND_URL = stringPreferencesKey("backend_base_url")
        val KEY_AI_CONSENT = booleanPreferencesKey("ai_upload_consent")
        val KEY_OFFLINE_DEMO = booleanPreferencesKey("offline_demo_mode")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val KEY_EXPORT_FORMAT = stringPreferencesKey("default_export_format")
        val KEY_EXPORT_QUALITY = intPreferencesKey("default_export_quality")
    }
}
