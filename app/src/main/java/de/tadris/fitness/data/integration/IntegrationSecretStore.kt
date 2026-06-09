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

package de.tadris.fitness.data.integration

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class IntegrationSecretStore(context: Context) {

    private val appContext = context.applicationContext

    private val encryptedPreferences: SharedPreferences by lazy {
        createEncryptedPreferences(appContext, ENCRYPTED_PREFS_NAME)
    }

    fun getSecret(integrationId: String, name: String): String? =
        runCatching { encryptedPreferences.getString(key(integrationId, name), null) }.getOrNull()

    fun putSecret(integrationId: String, name: String, value: String) {
        encryptedPreferences.edit {
            putString(key(integrationId, name), value)
        }
    }

    fun removeSecret(integrationId: String, name: String) {
        encryptedPreferences.edit {
            remove(key(integrationId, name))
        }
    }

    private fun key(integrationId: String, name: String): String =
        "integration.$integrationId.secret.$name"

    companion object {
        private const val ENCRYPTED_PREFS_NAME = "integration_encrypted_secrets"

        fun createEncryptedPreferences(
            context: Context,
            name: String,
        ): SharedPreferences {
            val appContext = context.applicationContext
            val masterKey = MasterKey.Builder(appContext, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                appContext,
                name,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }
    }
}
