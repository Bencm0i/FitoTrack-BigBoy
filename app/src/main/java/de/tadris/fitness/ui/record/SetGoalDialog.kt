/*
 * Copyright (c) 2026 The FitoTrack contributors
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

package de.tadris.fitness.ui.record

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.recording.pacer.Goal
import de.tadris.fitness.recording.pacer.GoalPresets
import de.tadris.fitness.ui.components.WheelPicker
import kotlin.math.roundToInt

private val TOLERANCE_OPTIONS_S = listOf(10, 15, 30, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetGoalDialog(
    onConfirm: (Goal) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = Instance.getInstance(context).userPreferences
    val distanceUnitUtils = Instance.getInstance(context).distanceUnitUtils
    val unitSystem = distanceUnitUtils.distanceUnitSystem
    val unitsPerKm = unitSystem.getDistanceFromKilometers(1.0)

    val initialUserDistance = GoalPresets.fromMeters(preferences.goalDistanceM.toDouble(), unitsPerKm)
    var wholeUnits by remember { mutableIntStateOf(initialUserDistance.toInt().coerceIn(0, 99)) }
    var tenths by remember {
        mutableIntStateOf(((initialUserDistance - initialUserDistance.toInt()) * 10).roundToInt().coerceIn(0, 9))
    }
    var toleranceS by remember { mutableIntStateOf(preferences.goalToleranceS) }
    var hours by remember { mutableIntStateOf(preferences.goalDurationS / 3600) }
    var minutes by remember { mutableIntStateOf(preferences.goalDurationS % 3600 / 60) }
    var seconds by remember { mutableIntStateOf(preferences.goalDurationS % 60) }

    val userDistance = wholeUnits + tenths / 10.0
    val distanceM = GoalPresets.toMeters(userDistance, unitsPerKm).roundToInt()
    val durationS = hours * 3600 + minutes * 60 + seconds
    val plausible = GoalPresets.isPlausible(distanceM, durationS)
    val impliedPace = GoalPresets.impliedPaceMinPerKm(distanceM, durationS)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goalDialogTitle)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.goalDistance) + " (" + unitSystem.longDistanceUnit + ")",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WheelPicker(range = 0..99, value = wholeUnits, onValueChange = { wholeUnits = it })
                    Text(".", style = MaterialTheme.typography.titleLarge)
                    WheelPicker(
                        range = 0..9,
                        value = tenths,
                        onValueChange = { tenths = it },
                        labelFormatter = { it.toString() },
                    )
                }

                Spacer(Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (presetM in GoalPresets.distancesM) {
                        AssistChip(
                            onClick = {
                                val inUserUnits = GoalPresets.fromMeters(presetM.toDouble(), unitsPerKm)
                                wholeUnits = inUserUnits.toInt().coerceIn(0, 99)
                                tenths = ((inUserUnits - inUserUnits.toInt()) * 10).roundToInt().coerceIn(0, 9)
                            },
                            label = { Text(distanceUnitUtils.getDistance(presetM)) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.goalTime),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WheelPicker(range = 0..9, value = hours, onValueChange = { hours = it })
                    WheelPicker(range = 0..59, value = minutes, onValueChange = { minutes = it })
                    WheelPicker(range = 0..59, value = seconds, onValueChange = { seconds = it })
                }

                Spacer(Modifier.height(12.dp))

                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.goalTolerance),
                    style = MaterialTheme.typography.labelLarge,
                )
                val secondsShort = stringResource(R.string.timeSecondsShort)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (option in TOLERANCE_OPTIONS_S) {
                        FilterChip(
                            selected = toleranceS == option,
                            onClick = { toleranceS = option },
                            label = { Text("±$option$secondsShort") },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (!plausible) {
                        stringResource(R.string.goalImplausible)
                    } else {
                        stringResource(R.string.goalImpliedPace) + ": " +
                                distanceUnitUtils.getPace(impliedPace ?: 0.0)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (plausible) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = plausible,
                onClick = {
                    preferences.goalDistanceM = distanceM
                    preferences.goalDurationS = durationS
                    preferences.goalToleranceS = toleranceS
                    preferences.goalEnabled = true
                    onConfirm(Goal(distanceM.toDouble(), durationS * 1000L))
                },
            ) {
                Text(stringResource(R.string.okay))
            }
        },
        dismissButton = {
            TextButton(onClick = {
                preferences.goalEnabled = false
                onClear()
            }) {
                Text(stringResource(R.string.goalClear))
            }
        },
    )
}
