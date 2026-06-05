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

package de.tadris.fitness.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.data.endurain.EndurainSettingsRepository
import de.tadris.fitness.data.endurain.isEndurainHttpUrl
import de.tadris.fitness.ui.theme.spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndurainSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { EndurainSettingsRepository(context) }
    var settings by remember { mutableStateOf(repository.getSettings()) }

    var enabled by rememberSaveable { mutableStateOf(settings.enabled) }
    var baseUrl by rememberSaveable { mutableStateOf(settings.baseUrl) }
    var autoUploadEnabled by rememberSaveable { mutableStateOf(settings.autoUploadEnabled) }
    var replacingApiKey by rememberSaveable { mutableStateOf(!settings.apiKeyConfigured) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var baseUrlError by rememberSaveable { mutableStateOf(false) }
    var apiKeyError by rememberSaveable { mutableStateOf(false) }
    var saveMessage by rememberSaveable { mutableStateOf<String?>(null) }

    fun save() {
        val trimmedApiKey = apiKey.trim()
        val apiKeyReplacement = if (replacingApiKey) trimmedApiKey else null
        val hasApiKey = if (replacingApiKey) {
            trimmedApiKey.isNotEmpty()
        } else {
            settings.apiKeyConfigured
        }
        baseUrlError = enabled && !baseUrl.trim().isEndurainHttpUrl()
        apiKeyError = enabled && !hasApiKey
        if (baseUrlError || apiKeyError) return

        repository.save(
            enabled = enabled,
            baseUrl = baseUrl,
            apiKeyReplacement = apiKeyReplacement,
            autoUploadEnabled = autoUploadEnabled,
        ).fold(
            onSuccess = {
                settings = repository.getSettings()
                enabled = settings.enabled
                baseUrl = settings.baseUrl
                autoUploadEnabled = settings.autoUploadEnabled
                replacingApiKey = !settings.apiKeyConfigured
                apiKey = ""
                saveMessage = context.getString(R.string.savedSuccessfully)
            },
            onFailure = {
                saveMessage = it.message ?: context.getString(R.string.savingFailed)
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.endurainSettingsTitle)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            item {
                SwitchSettingsItem(
                    title = stringResource(R.string.endurainEnabled),
                    supporting = if (!settings.configured) {
                        stringResource(R.string.endurainNotConfigured)
                    } else null,
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        saveMessage = null
                    },
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = {
                            baseUrl = it
                            baseUrlError = false
                            saveMessage = null
                        },
                        label = { Text(stringResource(R.string.endurainBaseUrl)) },
                        placeholder = { Text("https://endurain.example.com") },
                        isError = baseUrlError,
                        supportingText = if (baseUrlError) {
                            { Text(stringResource(R.string.enterValidUrl)) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    if (settings.apiKeyConfigured && !replacingApiKey) {
                        OutlinedTextField(
                            value = "********",
                            onValueChange = {},
                            label = { Text(stringResource(R.string.apiKey)) },
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                TextButton(onClick = {
                                    replacingApiKey = true
                                    saveMessage = null
                                }) {
                                    Text(stringResource(R.string.replace))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = {
                                apiKey = it
                                apiKeyError = false
                                saveMessage = null
                            },
                            label = { Text(stringResource(R.string.apiKey)) },
                            isError = apiKeyError,
                            supportingText = if (apiKeyError) {
                                { Text(stringResource(R.string.enterApiKey)) }
                            } else null,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item {
                SwitchSettingsItem(
                    title = stringResource(R.string.endurainAutoUpload),
                    supporting = stringResource(R.string.endurainAutoUploadSummary),
                    checked = autoUploadEnabled,
                    enabled = enabled,
                    onCheckedChange = {
                        autoUploadEnabled = it
                        saveMessage = null
                    },
                )
            }
            item {
                Button(
                    onClick = { save() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MaterialTheme.spacing.defaultFull),
                ) {
                    Text(stringResource(R.string.save))
                }
            }
            saveMessage?.let { message ->
                item {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}
