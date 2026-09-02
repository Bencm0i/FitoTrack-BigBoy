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

package de.tadris.fitness.ui.settings.equipment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Equipment
import de.tadris.fitness.data.EquipmentType
import de.tadris.fitness.data.Workout
import de.tadris.fitness.ui.settings.SettingsCategory
import de.tadris.fitness.util.Icon as WorkoutIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowEquipmentScreen(
    equipmentId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onShowWorkout: (workoutId: Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var equipment by remember { mutableStateOf<Equipment?>(null) }
    var type by remember { mutableStateOf<EquipmentType?>(null) }
    var usage by remember { mutableStateOf(0.0) }
    var workouts by remember { mutableStateOf<List<Workout>>(emptyList()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val db = Instance.getInstance(context).db
            val loaded = db.equipmentDao().findById(equipmentId)
            if (loaded == null) {
                withContext(Dispatchers.Main) { onBack() }
                return@withContext
            }
            val loadedType = db.equipmentTypeDao().findById(loaded.typeId)
            val loadedUsage = db.workoutDao().getEquipmentUsage(loaded)
            val loadedWorkouts = db.workoutDao().findByEquipmentId(equipmentId)
            withContext(Dispatchers.Main) {
                equipment = loaded
                type = loadedType
                usage = loadedUsage
                workouts = loadedWorkouts
            }
        }
    }

    fun setActive(active: Boolean) {
        val current = equipment ?: return
        equipment = current.copy(active = active)
        scope.launch(Dispatchers.IO) {
            Instance.getInstance(context).db.equipmentDao().update(current.copy(active = active))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(equipment?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.editEquipment))
                    }
                },
            )
        },
    ) { padding ->
        val loaded = equipment ?: return@Scaffold
        LazyColumn(modifier = Modifier.padding(padding)) {
            type?.let {
                item {
                    ListItem(
                        headlineContent = { Text(it.name) },
                        leadingContent = {
                            Icon(
                                painter = painterResource(WorkoutIcon.getIcon(it.icon)),
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.equipmentUsage)) },
                    supportingContent = { EquipmentUsageBar(loaded, usage) },
                )
            }
            loaded.notes?.let { notes ->
                item {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.equipmentNotes)) },
                        supportingContent = { Text(notes) },
                    )
                }
            }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.equipmentActive)) },
                    trailingContent = {
                        Switch(checked = loaded.active, onCheckedChange = { setActive(it) })
                    },
                    modifier = Modifier.clickable { setActive(!loaded.active) },
                )
            }
            if (workouts.isNotEmpty()) {
                item { SettingsCategory(stringResource(R.string.workouts)) }
                items(workouts) { workout ->
                    val unit = loaded.durabilityUnitDecoded
                    ListItem(
                        headlineContent = { Text(workout.getWorkoutType(context).title) },
                        supportingContent = { Text(workout.dateString) },
                        trailingContent = { Text(formatDurability(context, unit, unit.usageOf(workout))) },
                        modifier = Modifier.clickable { onShowWorkout(workout.id) },
                    )
                }
            }
        }
    }
}
