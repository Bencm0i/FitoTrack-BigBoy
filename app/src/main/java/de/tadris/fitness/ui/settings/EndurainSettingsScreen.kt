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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.endurain.EndurainSettingsRepository
import de.tadris.fitness.data.endurain.EndurainUploadQueueSummary
import de.tadris.fitness.data.endurain.EndurainUploadQueueRepository
import de.tadris.fitness.data.endurain.EndurainUploadScheduler
import de.tadris.fitness.data.endurain.isEndurainHttpUrl
import de.tadris.fitness.ui.theme.spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndurainSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repository = remember { EndurainSettingsRepository(context) }
    val queueRepository = remember { EndurainUploadQueueRepository(Instance.getInstance(context).db) }
    val uploadScheduler = remember { EndurainUploadScheduler(context) }
    var settings by remember { mutableStateOf(repository.getSettings()) }

    var enabled by rememberSaveable { mutableStateOf(settings.enabled) }
    var baseUrl by rememberSaveable { mutableStateOf(settings.baseUrl) }
    var autoUploadEnabled by rememberSaveable { mutableStateOf(settings.autoUploadEnabled) }
    var wifiOnly by rememberSaveable { mutableStateOf(settings.wifiOnly) }
    var replacingApiKey by rememberSaveable { mutableStateOf(!settings.apiKeyConfigured) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var baseUrlError by rememberSaveable { mutableStateOf(false) }
    var apiKeyError by rememberSaveable { mutableStateOf(false) }
    var saveMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var backfillRunning by rememberSaveable { mutableStateOf(false) }
    var retryFailedRunning by rememberSaveable { mutableStateOf(false) }
    var queueSummary by remember { mutableStateOf(EndurainUploadQueueSummary(0, 0, 0, 0)) }

    fun refreshQueueSummary() {
        coroutineScope.launch {
            queueSummary = withContext(Dispatchers.IO) {
                queueRepository.summary()
            }
        }
    }

    LaunchedEffect(Unit) {
        queueSummary = withContext(Dispatchers.IO) {
            queueRepository.summary()
        }
    }

    fun refreshSettings() {
        settings = repository.getSettings()
        enabled = settings.enabled
        baseUrl = settings.baseUrl
        autoUploadEnabled = settings.autoUploadEnabled
        wifiOnly = settings.wifiOnly
        replacingApiKey = !settings.apiKeyConfigured
        apiKey = ""
    }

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
            wifiOnly = wifiOnly,
        ).fold(
            onSuccess = {
                refreshSettings()
                saveMessage = context.getString(R.string.savedSuccessfully)
            },
            onFailure = {
                saveMessage = it.message ?: context.getString(R.string.savingFailed)
            },
        )
    }

    fun queueOldWorkouts() {
        if (backfillRunning || !settings.canUpload) return

        backfillRunning = true
        saveMessage = null
        coroutineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    queueRepository.queueAllUnsyncedFinishedWorkouts()
                }
            }.fold(
                onSuccess = { queuedCount ->
                    if (queuedCount > 0) {
                        uploadScheduler.scheduleNow()
                    }
                    refreshQueueSummary()
                    saveMessage = context.resources.getQuantityString(
                        R.plurals.endurainBackfillQueued,
                        queuedCount,
                        queuedCount,
                    )
                },
                onFailure = {
                    saveMessage = it.message ?: context.getString(R.string.endurainBackfillFailed)
                },
            )
            backfillRunning = false
        }
    }

    fun retryFailedUploads() {
        if (retryFailedRunning || !settings.canUpload || queueSummary.failed == 0) return

        retryFailedRunning = true
        saveMessage = null
        coroutineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    queueRepository.retryAllFailed()
                }
            }.fold(
                onSuccess = { retryCount ->
                    if (retryCount > 0) {
                        uploadScheduler.scheduleNow()
                    }
                    refreshQueueSummary()
                    saveMessage = context.resources.getQuantityString(
                        R.plurals.endurainRetryQueued,
                        retryCount,
                        retryCount,
                    )
                },
                onFailure = {
                    saveMessage = it.message ?: context.getString(R.string.endurainRetryFailedError)
                },
            )
            retryFailedRunning = false
        }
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
                SwitchSettingsItem(
                    title = stringResource(R.string.endurainWifiOnly),
                    supporting = stringResource(R.string.endurainWifiOnlySummary),
                    checked = wifiOnly,
                    enabled = enabled,
                    onCheckedChange = {
                        wifiOnly = it
                        saveMessage = null
                    },
                )
            }
            item {
                ClickableSettingsItem(
                    title = stringResource(R.string.endurainQueueSummary),
                    supporting = stringResource(
                        R.string.endurainQueueSummaryCounts,
                        queueSummary.uploaded,
                        queueSummary.pendingOrUploading,
                        queueSummary.failed,
                        queueSummary.skipped,
                    ),
                    enabled = false,
                    onClick = {},
                )
            }
            item {
                ClickableSettingsItem(
                    title = stringResource(R.string.endurainRetryFailed),
                    supporting = stringResource(R.string.endurainRetryFailedSummary),
                    enabled = settings.canUpload && queueSummary.failed > 0 && !retryFailedRunning,
                    onClick = { retryFailedUploads() },
                )
            }
            item {
                ClickableSettingsItem(
                    title = stringResource(R.string.endurainBackfillWorkouts),
                    supporting = if (settings.canUpload) {
                        stringResource(R.string.endurainBackfillWorkoutsSummary)
                    } else {
                        stringResource(R.string.endurainNotConfigured)
                    },
                    enabled = settings.canUpload && !backfillRunning,
                    onClick = { queueOldWorkouts() },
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
