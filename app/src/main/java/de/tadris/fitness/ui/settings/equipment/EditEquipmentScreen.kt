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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.DurabilityUnit
import de.tadris.fitness.data.Equipment
import de.tadris.fitness.data.EquipmentType
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.data.WorkoutTypeManager
import de.tadris.fitness.util.unit.UnitUtils
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEquipmentScreen(
    equipmentId: String,
    createdTypeId: String,
    onBack: () -> Unit,
    onCreateType: () -> Unit,
    onDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNew = equipmentId.isEmpty()
    val id = rememberSaveable { equipmentId.ifEmpty { UUID.randomUUID().toString() } }

    var loaded by rememberSaveable { mutableStateOf(false) }
    var handledTypeId by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var typeId by rememberSaveable { mutableStateOf("") }
    var durabilityUnit by rememberSaveable { mutableStateOf(DurabilityUnit.DISTANCE) }
    var durabilityTotal by rememberSaveable { mutableStateOf("") }
    var usedInitial by rememberSaveable { mutableStateOf("0") }
    var notes by rememberSaveable { mutableStateOf("") }
    var defaultForWorkoutTypeId by rememberSaveable { mutableStateOf<String?>(null) }
    var active by rememberSaveable { mutableStateOf(true) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var typeError by remember { mutableStateOf<String?>(null) }
    var durabilityTotalError by remember { mutableStateOf<String?>(null) }
    var usedInitialError by remember { mutableStateOf<String?>(null) }

    var types by remember { mutableStateOf<List<EquipmentType>>(emptyList()) }
    var workoutTypes by remember { mutableStateOf<List<WorkoutType>>(emptyList()) }

    var typeExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }
    var defaultForExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val distanceUnitSystem = remember {
        Instance.getInstance(context).distanceUnitUtils.getDistanceUnitSystem()
    }

    fun displayValue(storedValue: Double, unit: DurabilityUnit): String {
        val converted = when (unit) {
            DurabilityUnit.DISTANCE -> distanceUnitSystem.getDistanceFromKilometers(storedValue / 1000.0)
            DurabilityUnit.DURATION -> storedValue / 3_600_000.0
            DurabilityUnit.REPETITIONS -> storedValue
        }
        return if (converted % 1.0 == 0.0) converted.toLong().toString() else UnitUtils.roundDouble(converted, 1).toString()
    }

    fun storedValue(displayValue: Double, unit: DurabilityUnit): Double = when (unit) {
        DurabilityUnit.DISTANCE -> distanceUnitSystem.getMetersFromLongDistance(displayValue)
        DurabilityUnit.DURATION -> displayValue * 3_600_000.0
        DurabilityUnit.REPETITIONS -> displayValue
    }

    fun unitSuffix(unit: DurabilityUnit): String = when (unit) {
        DurabilityUnit.DISTANCE -> distanceUnitSystem.getLongDistanceUnit()
        DurabilityUnit.DURATION -> context.getString(R.string.timeHourShort)
        DurabilityUnit.REPETITIONS -> ""
    }

    fun unitTitle(unit: DurabilityUnit): String = when (unit) {
        DurabilityUnit.DISTANCE -> context.getString(R.string.workoutDistance)
        DurabilityUnit.DURATION -> context.getString(R.string.workoutDuration)
        DurabilityUnit.REPETITIONS -> context.getString(R.string.workoutRepetitions)
    }

    fun selectType(type: EquipmentType) {
        typeId = type.id
        typeError = null
        if (defaultForWorkoutTypeId !in type.getWorkoutTypeIds()) {
            defaultForWorkoutTypeId = null
        }
    }

    LaunchedEffect(equipmentId, createdTypeId) {
        withContext(Dispatchers.IO) {
            val db = Instance.getInstance(context).db
            val loadedTypes = db.equipmentTypeDao().findAll()
            types = loadedTypes
            workoutTypes = WorkoutTypeManager.getInstance().getAllTypes(context)
            if (!loaded) {
                loaded = true
                if (isNew) {
                    typeId = loadedTypes.firstOrNull()?.id ?: ""
                } else {
                    val equipment = db.equipmentDao().findById(equipmentId)
                    if (equipment != null) {
                        name = equipment.name
                        typeId = equipment.typeId
                        durabilityUnit = equipment.durabilityUnitDecoded
                        durabilityTotal = equipment.durabilityTotal?.let { displayValue(it, equipment.durabilityUnitDecoded) } ?: ""
                        usedInitial = displayValue(equipment.durabilityUsedInitial, equipment.durabilityUnitDecoded)
                        notes = equipment.notes ?: ""
                        defaultForWorkoutTypeId = equipment.defaultForWorkoutTypeId
                        active = equipment.active
                    }
                }
            }
            if (createdTypeId != handledTypeId) {
                handledTypeId = createdTypeId
                loadedTypes.firstOrNull { it.id == createdTypeId }?.let { selectType(it) }
            }
        }
    }

    fun validate(): Equipment? {
        nameError = null
        durabilityTotalError = null
        usedInitialError = null

        val trimmedName = name.trim()
        val totalText = durabilityTotal.trim()
        val parsedTotal = totalText.toDoubleOrNull()
        val parsedUsedInitial = usedInitial.toDoubleOrNull()

        if (trimmedName.isEmpty()) {
            nameError = context.getString(R.string.workoutTypeEditNameError)
            return null
        }
        if (types.none { it.id == typeId }) {
            typeError = context.getString(R.string.equipmentTypeError)
            return null
        }
        if (totalText.isNotEmpty() && (parsedTotal == null || parsedTotal <= 0)) {
            durabilityTotalError = context.getString(R.string.errorEnterValidNumber)
            return null
        }
        if (parsedUsedInitial == null || parsedUsedInitial < 0) {
            usedInitialError = context.getString(R.string.errorEnterValidNumber)
            return null
        }
        return Equipment(
            id = id,
            name = trimmedName,
            typeId = typeId,
            durabilityUnit = durabilityUnit.id,
            durabilityTotal = parsedTotal?.let { storedValue(it, durabilityUnit) },
            durabilityUsedInitial = storedValue(parsedUsedInitial, durabilityUnit),
            notes = notes.trim().ifEmpty { null },
            defaultForWorkoutTypeId = defaultForWorkoutTypeId,
            active = active,
        )
    }

    fun save() {
        val equipment = validate() ?: return
        scope.launch(Dispatchers.IO) {
            val db = Instance.getInstance(context).db
            db.runInTransaction {
                equipment.defaultForWorkoutTypeId?.let {
                    db.equipmentDao().clearDefaultForWorkoutType(it, equipment.id)
                }
                if (isNew) {
                    db.equipmentDao().insert(equipment)
                } else {
                    db.equipmentDao().update(equipment)
                }
            }
            withContext(Dispatchers.Main) { onBack() }
        }
    }

    fun delete() {
        scope.launch(Dispatchers.IO) {
            val db = Instance.getInstance(context).db
            val equipment = db.equipmentDao().findById(equipmentId)
            if (equipment != null) {
                db.runInTransaction {
                    db.workoutDao().clearEquipment(equipmentId)
                    db.equipmentDao().delete(equipment)
                }
            }
            withContext(Dispatchers.Main) { onDeleted() }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.deleteEquipment)) },
            text = { Text(stringResource(R.string.deleteEquipmentConfirmation)) },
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
                title = { Text(stringResource(if (isNew) R.string.addEquipment else R.string.editEquipment)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.deleteEquipment))
                        }
                    }
                    IconButton(onClick = { save() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_save),
                            contentDescription = stringResource(if (isNew) R.string.add else R.string.save),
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
            ExposedDropdownMenuBox(
                expanded = typeExpanded,
                onExpandedChange = { typeExpanded = it },
            ) {
                OutlinedTextField(
                    value = types.firstOrNull { it.id == typeId }?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.type)) },
                    isError = typeError != null,
                    supportingText = typeError?.let { { Text(it) } },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = typeExpanded,
                    onDismissRequest = { typeExpanded = false },
                ) {
                    types.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.name) },
                            onClick = {
                                selectType(type)
                                typeExpanded = false
                            },
                        )
                    }
                    if (types.isNotEmpty()) {
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.newEquipmentType)) },
                        onClick = {
                            typeExpanded = false
                            onCreateType()
                        },
                    )
                }
            }
            ExposedDropdownMenuBox(
                expanded = unitExpanded,
                onExpandedChange = { unitExpanded = it },
            ) {
                OutlinedTextField(
                    value = unitTitle(durabilityUnit),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.equipmentDurabilityUnit)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(unitExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = unitExpanded,
                    onDismissRequest = { unitExpanded = false },
                ) {
                    DurabilityUnit.entries.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unitTitle(unit)) },
                            onClick = {
                                if (unit != durabilityUnit) {
                                    durabilityTotal = ""
                                    usedInitial = "0"
                                }
                                durabilityUnit = unit
                                unitExpanded = false
                            },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = durabilityTotal,
                onValueChange = { durabilityTotal = it; durabilityTotalError = null },
                label = { Text(stringResource(R.string.equipmentDurabilityTotal)) },
                isError = durabilityTotalError != null,
                supportingText = durabilityTotalError?.let { { Text(it) } },
                suffix = { Text(unitSuffix(durabilityUnit)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = usedInitial,
                onValueChange = { usedInitial = it; usedInitialError = null },
                label = { Text(stringResource(R.string.equipmentUsedInitial)) },
                isError = usedInitialError != null,
                supportingText = usedInitialError?.let { { Text(it) } },
                suffix = { Text(unitSuffix(durabilityUnit)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.equipmentNotes)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            val defaultForOptions = types.firstOrNull { it.id == typeId }
                ?.let { type -> workoutTypes.filter { type.matchesWorkoutType(it.id) } }
                .orEmpty()
            ExposedDropdownMenuBox(
                expanded = defaultForExpanded,
                onExpandedChange = { defaultForExpanded = it },
            ) {
                OutlinedTextField(
                    value = workoutTypes.firstOrNull { it.id == defaultForWorkoutTypeId }?.title
                        ?: stringResource(R.string.equipmentNone),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.equipmentDefaultForWorkoutType)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(defaultForExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = defaultForExpanded,
                    onDismissRequest = { defaultForExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.equipmentNone)) },
                        onClick = {
                            defaultForWorkoutTypeId = null
                            defaultForExpanded = false
                        },
                    )
                    defaultForOptions.forEach { workoutType ->
                        DropdownMenuItem(
                            text = { Text(workoutType.title) },
                            onClick = {
                                defaultForWorkoutTypeId = workoutType.id
                                defaultForExpanded = false
                            },
                        )
                    }
                }
            }
            ListItem(
                headlineContent = { Text(stringResource(R.string.equipmentActive)) },
                trailingContent = {
                    Switch(checked = active, onCheckedChange = { active = it })
                },
                modifier = Modifier.clickable { active = !active },
            )
        }
    }
}
