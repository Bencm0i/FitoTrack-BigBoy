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

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.integration.endurain.EndurainSettings
import de.tadris.fitness.data.integration.endurain.EndurainSettingsRepository
import de.tadris.fitness.data.integration.WorkoutSyncQueueRepository
import de.tadris.fitness.data.integration.WorkoutSyncQueueSummary
import de.tadris.fitness.data.integration.WorkoutSyncScheduler
import de.tadris.fitness.data.integration.endurain.EndurainIntegration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EndurainSettingsUiState(
    val settings: EndurainSettings = EndurainSettings(
        enabled = false,
        baseUrl = "",
        apiKeyConfigured = false,
        autoUploadEnabled = false,
        wifiOnly = true,
    ),
    val queueSummary: WorkoutSyncQueueSummary = WorkoutSyncQueueSummary(0, 0, 0, 0),
    val loading: Boolean = true,
    val backfillRunning: Boolean = false,
    val retryFailedRunning: Boolean = false,
    val message: String? = null,
)

class EndurainSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EndurainSettingsRepository(application)
    private val database = Instance.getInstance(application).db
    private val queueRepository = WorkoutSyncQueueRepository(database, EndurainIntegration.ID)
    private val syncScheduler = WorkoutSyncScheduler(application)

    private val _uiState = MutableStateFlow(EndurainSettingsUiState())
    val uiState: StateFlow<EndurainSettingsUiState> = _uiState

    init {
        loadSettings()
        observeQueueSummary()
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun save(
        enabled: Boolean,
        baseUrl: String,
        apiKeyReplacement: String?,
        autoUploadEnabled: Boolean,
        wifiOnly: Boolean,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.save(
                    enabled = enabled,
                    baseUrl = baseUrl,
                    apiKeyReplacement = apiKeyReplacement,
                    autoUploadEnabled = autoUploadEnabled,
                    wifiOnly = wifiOnly,
                ).map { repository.getSettings() }
            }
            result.fold(
                onSuccess = { settings ->
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            loading = false,
                            message = getApplication<Application>().getString(R.string.savedSuccessfully),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            message = error.message ?: getApplication<Application>().getString(R.string.savingFailed),
                        )
                    }
                },
            )
        }
    }

    fun queueOldWorkouts() {
        val current = _uiState.value
        if (current.backfillRunning || !current.settings.canUpload) return

        _uiState.update { it.copy(backfillRunning = true, message = null) }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    queueRepository.queueAllUnsyncedFinishedWorkouts(
                        shouldEnqueue = EndurainIntegration()::shouldEnqueue,
                    )
                }
            }
            result.fold(
                onSuccess = { queuedCount ->
                    if (queuedCount > 0) {
                        withContext(Dispatchers.IO) { syncScheduler.scheduleNow(EndurainIntegration.ID) }
                    }
                    _uiState.update {
                        it.copy(
                            backfillRunning = false,
                            message = getApplication<Application>().resources.getQuantityString(
                                R.plurals.endurainBackfillQueued,
                                queuedCount,
                                queuedCount,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            backfillRunning = false,
                            message = error.message
                                ?: getApplication<Application>().getString(R.string.endurainBackfillFailed),
                        )
                    }
                },
            )
        }
    }

    fun retryFailedUploads() {
        val current = _uiState.value
        if (current.retryFailedRunning || !current.settings.canUpload || current.queueSummary.failed == 0) return

        _uiState.update { it.copy(retryFailedRunning = true, message = null) }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    queueRepository.retryAllFailed()
                }
            }
            result.fold(
                onSuccess = { retryCount ->
                    if (retryCount > 0) {
                        withContext(Dispatchers.IO) { syncScheduler.scheduleNow(EndurainIntegration.ID) }
                    }
                    _uiState.update {
                        it.copy(
                            retryFailedRunning = false,
                            message = getApplication<Application>().resources.getQuantityString(
                                R.plurals.endurainRetryQueued,
                                retryCount,
                                retryCount,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            retryFailedRunning = false,
                            message = error.message
                                ?: getApplication<Application>().getString(R.string.endurainRetryFailedError),
                        )
                    }
                },
            )
        }
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                repository.getSettings()
            }
            _uiState.update { it.copy(settings = settings, loading = false) }
        }
    }

    private fun observeQueueSummary() {
        viewModelScope.launch {
            queueRepository.observeSummary().collect { summary ->
                _uiState.update { it.copy(queueSummary = summary) }
            }
        }
    }
}
