/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

@file:Suppress("DEPRECATION")

package de.tadris.fitness.data.endurain

import android.content.Context
import android.content.SharedPreferences
import android.preference.PreferenceManager
import androidx.core.content.edit
import de.tadris.fitness.data.integration.IntegrationSecretStore
import de.tadris.fitness.data.integration.endurain.EndurainIntegration
import java.net.URI

class EndurainSettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val preferences: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(appContext)
    private val secretStore = IntegrationSecretStore(appContext)

    private val legacyEncryptedPreferences: SharedPreferences by lazy {
        IntegrationSecretStore.createEncryptedPreferences(appContext, ENCRYPTED_PREFS_NAME)
    }

    fun getSettings(): EndurainSettings {
        val baseUrl = preferences.getString(KEY_BASE_URL, "").orEmpty()
        val apiKeyConfigured = getApiKey().isNullOrBlank().not()
        return EndurainSettings(
            enabled = preferences.getBoolean(KEY_ENABLED, false),
            baseUrl = baseUrl,
            apiKeyConfigured = apiKeyConfigured,
            autoUploadEnabled = preferences.getBoolean(KEY_AUTO_UPLOAD, false),
            wifiOnly = preferences.getBoolean(KEY_WIFI_ONLY, true),
        )
    }

    fun save(
        enabled: Boolean,
        baseUrl: String,
        apiKeyReplacement: String?,
        autoUploadEnabled: Boolean,
        wifiOnly: Boolean,
    ): Result<Unit> = runCatching {
        val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
        val existingApiKey = getApiKey()
        val nextApiKey = apiKeyReplacement?.trim() ?: existingApiKey
        val canEnable = normalizedBaseUrl.isEndurainHttpUrl() && !nextApiKey.isNullOrBlank()

        if (apiKeyReplacement != null) {
            if (apiKeyReplacement.isBlank()) {
                secretStore.removeSecret(EndurainIntegration.ID, SECRET_API_KEY)
                legacyEncryptedPreferences.edit { remove(KEY_API_KEY) }
            } else {
                secretStore.putSecret(EndurainIntegration.ID, SECRET_API_KEY, apiKeyReplacement.trim())
                legacyEncryptedPreferences.edit { remove(KEY_API_KEY) }
            }
        }
        preferences.edit {
            putBoolean(KEY_ENABLED, enabled && canEnable)
            putString(KEY_BASE_URL, normalizedBaseUrl)
            putBoolean(KEY_AUTO_UPLOAD, autoUploadEnabled && enabled && canEnable)
            putBoolean(KEY_WIFI_ONLY, wifiOnly)
        }
    }

    fun getUploadConfiguration(): EndurainUploadConfiguration? {
        val settings = getSettings()
        val apiKey = getApiKey()
        if (!settings.canUpload || apiKey.isNullOrBlank()) return null
        return EndurainUploadConfiguration(settings.baseUrl, apiKey)
    }

    private fun getApiKey(): String? =
        secretStore.getSecret(EndurainIntegration.ID, SECRET_API_KEY)
            ?: getLegacyApiKey()?.also { apiKey ->
                secretStore.putSecret(EndurainIntegration.ID, SECRET_API_KEY, apiKey)
                legacyEncryptedPreferences.edit { remove(KEY_API_KEY) }
            }

    private fun getLegacyApiKey(): String? =
        runCatching { legacyEncryptedPreferences.getString(KEY_API_KEY, null) }.getOrNull()

    companion object {
        private const val ENCRYPTED_PREFS_NAME = "endurain_encrypted_settings"
        private const val KEY_ENABLED = "endurain_enabled"
        private const val KEY_BASE_URL = "endurain_base_url"
        private const val KEY_AUTO_UPLOAD = "endurain_auto_upload"
        private const val KEY_WIFI_ONLY = "endurain_wifi_only"
        private const val KEY_API_KEY = "endurain_api_key"
        private const val SECRET_API_KEY = "api_key"
    }
}

fun String.isEndurainHttpUrl(): Boolean = try {
    val uri = URI(this)
    (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()
} catch (_: Exception) {
    false
}
