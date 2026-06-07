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

package de.tadris.fitness.ui.workout.show

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.CalculatedValues
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutCalculator
import de.tadris.fitness.data.WorkoutData
import de.tadris.fitness.data.endurain.EndurainClient
import de.tadris.fitness.data.endurain.EndurainSettingsRepository
import de.tadris.fitness.data.endurain.EndurainUploadErrorMapper
import de.tadris.fitness.data.endurain.EndurainUploadQueueRepository
import de.tadris.fitness.data.endurain.EndurainUploadScheduler
import de.tadris.fitness.data.endurain.EndurainUploadStatus
import de.tadris.fitness.data.endurain.EndurainWorkoutExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface WorkoutUiState {
    data object Loading : WorkoutUiState
    data class Error(val message: String) : WorkoutUiState
    data class Success(
        val workout: Workout,
        val data: WorkoutData,
        val calculatedValues: CalculatedValues,
        val sets: List<WorkoutCalculator.Set>,
        val isLastWorkout: Boolean,
    ) : WorkoutUiState
}

sealed interface EndurainUploadUiState {
    data object Idle : EndurainUploadUiState
    data object Uploading : EndurainUploadUiState
    data class Success(val message: String) : EndurainUploadUiState
    data class Failure(val message: String) : EndurainUploadUiState
}

sealed interface EndurainQueueUiState {
    data object NotQueued : EndurainQueueUiState
    data class Queued(
        val status: EndurainUploadStatus,
        val lastError: String?,
    ) : EndurainQueueUiState
}

class ShowWorkoutViewModel(
    application: Application,
    private val workoutId: Long,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<WorkoutUiState>(WorkoutUiState.Loading)
    val uiState: StateFlow<WorkoutUiState> = _uiState

    private val _endurainUploadState =
        MutableStateFlow<EndurainUploadUiState>(EndurainUploadUiState.Idle)
    val endurainUploadState: StateFlow<EndurainUploadUiState> = _endurainUploadState

    private val _endurainQueueState =
        MutableStateFlow<EndurainQueueUiState>(EndurainQueueUiState.NotQueued)
    val endurainQueueState: StateFlow<EndurainQueueUiState> = _endurainQueueState

    init {
        loadWorkout()
        loadEndurainQueueStatus()
    }

    private fun loadWorkout() {
        viewModelScope.launch {
            _uiState.value = withContext(Dispatchers.IO) {
                try {
                    val instance = Instance.getInstance(getApplication())
                    val dao = instance.db.workoutDao()
                    val workout = dao.getWorkoutById(workoutId)
                        ?: return@withContext WorkoutUiState.Error("Workout not found")
                    val data = WorkoutData.fromWorkout(dao, workout)
                    val calculatedValues = CalculatedValues(data)
                    val sets = WorkoutCalculator.getSetsFromWorkout(data)
                    val isLastWorkout = dao.getLastWorkout()?.id == workout.id
                    WorkoutUiState.Success(workout, data, calculatedValues, sets, isLastWorkout)
                } catch (e: Exception) {
                    WorkoutUiState.Error(e.message ?: "Unknown error")
                }
            }
        }
    }

    fun updateComment(comment: String) {
        val current = _uiState.value as? WorkoutUiState.Success ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val updated = current.workout.copy(comment = comment)
                Instance.getInstance(getApplication()).db.workoutDao().updateWorkout(updated)
                _uiState.value = current.copy(workout = updated)
            }
        }
    }

    fun refresh() {
        loadWorkout()
        loadEndurainQueueStatus()
    }

    fun deleteWorkout(onDeleted: () -> Unit) {
        val current = _uiState.value as? WorkoutUiState.Success ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                Instance.getInstance(getApplication()).db.workoutDao()
                    .deleteWorkout(current.workout)
            }
            onDeleted()
        }
    }

    fun uploadToEndurain() {
        if (_endurainUploadState.value is EndurainUploadUiState.Uploading) return

        viewModelScope.launch {
            _endurainUploadState.value = EndurainUploadUiState.Uploading
            _endurainUploadState.value = withContext(Dispatchers.IO) {
                try {
                    val context = getApplication<Application>()
                    val config = EndurainSettingsRepository(context).getUploadConfiguration()
                        ?: return@withContext EndurainUploadUiState.Failure(
                            context.getString(R.string.endurainNotConfigured)
                        )
                    val file = EndurainWorkoutExporter().exportWorkout(context, workoutId)
                    val result = EndurainClient().uploadGpx(config.baseUrl, config.apiKey, file)
                    if (result.success || result.httpStatus == 409) {
                        val message = result.remoteId?.let { "ID: $it" }
                            ?: if (result.httpStatus == 409) {
                                EndurainUploadErrorMapper.messageForHttpFailure(
                                    result.httpStatus,
                                    result.message,
                                )
                            } else {
                                ""
                            }
                        EndurainUploadUiState.Success(
                            message.withoutSecret(config.apiKey)
                        )
                    } else {
                        EndurainUploadUiState.Failure(
                            EndurainUploadErrorMapper.messageForHttpFailure(
                                result.httpStatus,
                                result.message,
                            ).withoutSecret(config.apiKey)
                        )
                    }
                } catch (e: Exception) {
                    EndurainUploadUiState.Failure(
                        EndurainUploadErrorMapper.messageForNetworkFailure(e.message)
                    )
                }
            }
            loadEndurainQueueStatus()
        }
    }

    fun resetEndurainUploadState() {
        _endurainUploadState.value = EndurainUploadUiState.Idle
    }

    fun retryEndurainUpload() {
        viewModelScope.launch {
            val retried = withContext(Dispatchers.IO) {
                val context = getApplication<Application>()
                val database = Instance.getInstance(context).db
                EndurainUploadQueueRepository(database).retryFailedWorkout(workoutId)
            }
            if (retried) {
                loadEndurainQueueStatus()
                EndurainUploadScheduler(getApplication<Application>()).scheduleNow()
            }
        }
    }

    private fun loadEndurainQueueStatus() {
        viewModelScope.launch {
            _endurainQueueState.value = withContext(Dispatchers.IO) {
                val database = Instance.getInstance(getApplication()).db
                val queueItem = EndurainUploadQueueRepository(database).findByWorkoutId(workoutId)
                    ?: return@withContext EndurainQueueUiState.NotQueued
                EndurainQueueUiState.Queued(queueItem.status, queueItem.lastError)
            }
        }
    }

    private fun String.withoutSecret(secret: String): String {
        if (secret.isBlank()) return this
        return replace(secret, "****")
    }
}
