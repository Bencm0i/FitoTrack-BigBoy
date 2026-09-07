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

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.EquipmentType
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.ui.components.IconPickerDialog
import de.tadris.fitness.util.Icon as WorkoutIcon
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEquipmentTypeScreen(
    typeId: String,
    onBack: () -> Unit,
    onSaved: (typeId: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNewType = typeId.isEmpty()

    var name by remember { mutableStateOf("") }
    var iconName by remember { mutableStateOf(WorkoutIcon.RUNNING.name) }
    var selectedWorkoutTypeIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var workoutTypes by remember { mutableStateOf<List<WorkoutType>>(emptyList()) }

    var nameError by remember { mutableStateOf<String?>(null) }

    var showIconPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(typeId) {
        withContext(Dispatchers.IO) {
            workoutTypes = WorkoutTypeManager.getInstance().getAllTypes(context)
            if (!isNewType) {
                val type = Instance.getInstance(context).db.equipmentTypeDao().findById(typeId)
                if (type != null) {
                    name = type.name
                    iconName = type.icon
                    selectedWorkoutTypeIds = type.getWorkoutTypeIds().toSet()
                }
            }
        }
    }

    fun validate(): EquipmentType? {
        nameError = null

        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            nameError = context.getString(R.string.workoutTypeEditNameError)
            return null
        }
        return EquipmentType(
            if (isNewType) UUID.randomUUID().toString() else typeId,
            trimmedName,
            iconName,
            selectedWorkoutTypeIds.joinToString(","),
        )
    }

    fun save() {
        val type = validate() ?: return
        scope.launch(Dispatchers.IO) {
            if (isNewType) {
                Instance.getInstance(context).db.equipmentTypeDao().insert(type)
            } else {
                Instance.getInstance(context).db.equipmentTypeDao().update(type)
            }
            withContext(Dispatchers.Main) { onSaved(type.id) }
        }
    }

    fun delete() {
        scope.launch(Dispatchers.IO) {
            val db = Instance.getInstance(context).db
            if (db.equipmentDao().findByType(typeId).isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.equipmentTypeInUse, Toast.LENGTH_LONG).show()
                }
                return@launch
            }
            val type = db.equipmentTypeDao().findById(typeId)
            if (type != null) {
                db.equipmentTypeDao().delete(type)
            }
            withContext(Dispatchers.Main) { onBack() }
        }
    }

    if (showIconPicker) {
        IconPickerDialog(
            onDismiss = { showIconPicker = false },
            onSelectIcon = { icon ->
                iconName = icon.name
                showIconPicker = false
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.deleteEquipmentType)) },
            text = { Text(stringResource(R.string.deleteEquipmentTypeConfirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    delete()
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isNewType) R.string.addEquipmentType else R.string.editEquipmentType)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (!isNewType) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.deleteEquipmentType))
                        }
                    }
                    IconButton(onClick = { save() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_save),
                            contentDescription = stringResource(if (isNewType) R.string.add else R.string.save),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = null },
                label = { Text(stringResource(R.string.workoutTypeEditName)) },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.workoutTypeEditIcon)) },
                trailingContent = {
                    Icon(
                        painter = painterResource(WorkoutIcon.getIcon(iconName)),
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable { showIconPicker = true },
            )
            ListItem(headlineContent = { Text(stringResource(R.string.equipmentCorrespondingWorkoutTypes)) })
            workoutTypes.forEach { workoutType ->
                val checked = workoutType.id in selectedWorkoutTypeIds
                ListItem(
                    headlineContent = { Text(workoutType.title) },
                    leadingContent = {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        selectedWorkoutTypeIds = if (checked) {
                            selectedWorkoutTypeIds - workoutType.id
                        } else {
                            selectedWorkoutTypeIds + workoutType.id
                        }
                    },
                )
            }
        }
    }
}
