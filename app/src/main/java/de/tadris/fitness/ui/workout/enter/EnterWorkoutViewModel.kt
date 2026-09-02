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

package de.tadris.fitness.ui.workout.enter

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.CalculatedValues
import de.tadris.fitness.data.Equipment
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.data.calorie.CalorieCalculator
import de.tadris.fitness.data.preferences.UserMeasurements.Companion.from
import de.tadris.fitness.util.unit.DistanceUnitSystem
import de.tadris.fitness.util.unit.UnitUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID
import kotlin.math.roundToInt

data class EnterWorkoutFormState(
    val workoutType: WorkoutType,
    val start: Calendar,
    val durationMillis: Long,
    val distanceText: String,
    val comment: String,
    val equipment: Equipment? = null,
    val isEditMode: Boolean,
    val unitSystem: DistanceUnitSystem,
)

sealed interface EnterWorkoutUiState {
    data object Loading : EnterWorkoutUiState
    data class Ready(
        val form: EnterWorkoutFormState,
        val allWorkoutTypes: List<WorkoutType>,
        val equipmentOptions: List<Equipment> = emptyList(),
        val distanceError: Boolean = false,
        val snackbarMessage: String? = null,
    ) : EnterWorkoutUiState

    data class Saved(val workoutId: Long) : EnterWorkoutUiState
}

class EnterWorkoutViewModel(
    application: Application,
    private val workoutId: Long,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<EnterWorkoutUiState>(EnterWorkoutUiState.Loading)
    val uiState: StateFlow<EnterWorkoutUiState> = _uiState

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        _uiState.value = EnterWorkoutUiState.Loading
        viewModelScope.launch {
            _uiState.value = withContext(Dispatchers.IO) {
                val instance = Instance.getInstance(getApplication())
                val unitSystem = instance.distanceUnitUtils.getDistanceUnitSystem()
                val allTypes = WorkoutTypeManager.getInstance().getAllTypesSorted(getApplication())

                if (workoutId != 0L) {
                    val workout = instance.db.workoutDao().getWorkoutById(workoutId)
                    if (workout == null) {
                        return@withContext EnterWorkoutUiState.Ready(
                            form = defaultForm(unitSystem),
                            allWorkoutTypes = allTypes,
                            snackbarMessage = getApplication<Application>().getString(R.string.cannotFindWorkout),
                        )
                    }
                    val start = Calendar.getInstance().also { it.timeInMillis = workout.start }
                    val equipment = instance.db.equipmentDao().findById(workout.equipmentId)
                    EnterWorkoutUiState.Ready(
                        form = EnterWorkoutFormState(
                            workoutType = workout.getWorkoutType(getApplication()),
                            start = start,
                            durationMillis = workout.totalDuration,
                            distanceText = formatDistance(workout.distance, unitSystem),
                            comment = workout.comment ?: "",
                            equipment = equipment,
                            isEditMode = true,
                            unitSystem = unitSystem,
                        ),
                        allWorkoutTypes = allTypes,
                        equipmentOptions = equipmentOptionsFor(workout.workoutTypeId, equipment),
                    )
                } else {
                    val form = defaultForm(unitSystem)
                    EnterWorkoutUiState.Ready(
                        form = form,
                        allWorkoutTypes = allTypes,
                        equipmentOptions = equipmentOptionsFor(form.workoutType.id, form.equipment),
                    )
                }
            }
        }
    }

    private val equipmentDao get() = Instance.getInstance(getApplication()).db.equipmentDao()

    private fun equipmentOptionsFor(workoutTypeId: String, current: Equipment?): List<Equipment> {
        val options = equipmentDao.findUsableFor(workoutTypeId)
        return if (current != null && options.none { it.id == current.id }) options + current else options
    }

    private fun defaultForm(unitSystem: DistanceUnitSystem): EnterWorkoutFormState {
        val defaultType = WorkoutTypeManager.getInstance()
            .getWorkoutTypeById(getApplication(), WorkoutTypeManager.WORKOUT_TYPE_ID_RUNNING)
        return EnterWorkoutFormState(
            workoutType = defaultType,
            start = Calendar.getInstance(),
            durationMillis = 1000L * 60 * 10,
            distanceText = formatDistance(500.0, unitSystem),
            comment = "",
            equipment = equipmentDao.findPreselectedFor(defaultType.id),
            isEditMode = false,
            unitSystem = unitSystem,
        )
    }

    private fun formatDistance(meters: Double, unitSystem: DistanceUnitSystem): String =
        UnitUtils.roundDouble(unitSystem.getDistanceFromKilometers(meters / 1000.0), 3).toString()

    private fun updateReady(update: (EnterWorkoutUiState.Ready) -> EnterWorkoutUiState.Ready) {
        val current = _uiState.value as? EnterWorkoutUiState.Ready ?: return
        _uiState.value = update(current)
    }

    private fun updateForm(update: (EnterWorkoutFormState) -> EnterWorkoutFormState) =
        updateReady { it.copy(form = update(it.form)) }

    fun setWorkoutType(type: WorkoutType) {
        val current = (_uiState.value as? EnterWorkoutUiState.Ready)?.form?.equipment
        viewModelScope.launch {
            val (equipment, options) = withContext(Dispatchers.IO) {
                val usable = equipmentDao.findUsableFor(type.id)
                val equipment = current?.takeIf { c -> usable.any { u -> u.id == c.id } }
                    ?: equipmentDao.findPreselectedFor(type.id)
                equipment to equipmentOptionsFor(type.id, equipment)
            }
            updateReady {
                it.copy(
                    form = it.form.copy(workoutType = type, equipment = equipment),
                    equipmentOptions = options,
                )
            }
        }
    }

    fun setEquipment(equipment: Equipment?) = updateForm { it.copy(equipment = equipment) }

    fun setDate(year: Int, month: Int, day: Int) = updateForm {
        val newStart = it.start.clone() as Calendar
        newStart.set(year, month, day)
        it.copy(start = newStart)
    }

    fun setTime(hour: Int, minute: Int) = updateForm {
        val newStart = it.start.clone() as Calendar
        newStart.set(Calendar.HOUR_OF_DAY, hour)
        newStart.set(Calendar.MINUTE, minute)
        newStart.set(Calendar.SECOND, 0)
        it.copy(start = newStart)
    }

    fun setDuration(millis: Long) = updateForm { it.copy(durationMillis = millis) }

    fun setDistanceText(text: String) =
        updateReady { it.copy(form = it.form.copy(distanceText = text), distanceError = false) }

    fun setComment(comment: String) = updateForm { it.copy(comment = comment) }

    fun clearSnackbar() = updateReady { it.copy(snackbarMessage = null) }

    fun save() {
        val current = _uiState.value as? EnterWorkoutUiState.Ready ?: return
        val form = current.form
        val app = getApplication<Application>()

        val distanceInLongUnit = form.distanceText.toDoubleOrNull()
        if (distanceInLongUnit == null) {
            _uiState.value = current.copy(distanceError = true)
            return
        }
        if (form.start.timeInMillis > System.currentTimeMillis()) {
            _uiState.value =
                current.copy(snackbarMessage = app.getString(R.string.errorWorkoutAddFuture))
            return
        }
        if (form.durationMillis < 1000) {
            _uiState.value =
                current.copy(snackbarMessage = app.getString(R.string.errorEnterValidDuration))
            return
        }

        viewModelScope.launch {
            val wearMessage = withContext(Dispatchers.IO) {
                val instance = Instance.getInstance(app)
                val distanceMeters = form.unitSystem.getMetersFromLongDistance(distanceInLongUnit)
                val existingWorkout = if (form.isEditMode) {
                    instance.db.workoutDao().getWorkoutById(workoutId)!!
                } else null

                val pauseDuration = existingWorkout?.pauseDuration ?: 0L
                val activeDuration = form.durationMillis - pauseDuration
                val ascent = if (existingWorkout != null) {
                    CalculatedValues(app, existingWorkout).ascent.roundToInt()
                } else 0
                val energy = CalorieCalculator(app).calculateEnergy(
                    from(app),
                    activeDuration,
                    ascent,
                    form.workoutType.id,
                    distanceMeters / (activeDuration / 1000.0),
                )

                val workout = Workout(
                    id = existingWorkout?.id ?: System.nanoTime(),
                    uuid = existingWorkout?.uuid ?: UUID.randomUUID().toString(),
                    start = form.start.timeInMillis,
                    end = form.start.timeInMillis + form.durationMillis,
                    activeDuration = activeDuration,
                    comment = form.comment,
                    distance = distanceMeters,
                    repetitions = existingWorkout?.repetitions ?: 0,
                    energy = energy,
                    workoutTypeId = form.workoutType.id,
                    intervalSetUsedId = existingWorkout?.intervalSetUsedId ?: -1,
                    equipmentId = form.equipment?.id,
                )

                if (existingWorkout != null) {
                    instance.db.workoutDao().updateWorkout(workout)
                } else {
                    instance.db.workoutDao().insertWorkout(workout)
                }
                _uiState.value = EnterWorkoutUiState.Saved(workout.id)
                form.equipment?.let { equipment ->
                    equipment.wearMessage(app, instance.db.workoutDao().getEquipmentUsage(equipment), workout)
                }
            }
            wearMessage?.let { Toast.makeText(app, it, Toast.LENGTH_LONG).show() }
        }
    }
}
