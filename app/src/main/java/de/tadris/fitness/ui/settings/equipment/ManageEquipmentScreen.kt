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

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.DurabilityUnit
import de.tadris.fitness.data.Equipment
import de.tadris.fitness.data.EquipmentType
import de.tadris.fitness.ui.settings.SettingsCategory
import de.tadris.fitness.util.Icon as WorkoutIcon
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageEquipmentScreen(
    onBack: () -> Unit,
    onAddEquipment: () -> Unit,
    onManageTypes: () -> Unit,
    onShowEquipment: (equipmentId: String) -> Unit,
) {
    val context = LocalContext.current
    var equipmentList by remember { mutableStateOf<List<Equipment>>(emptyList()) }
    var usages by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var types by remember { mutableStateOf<List<EquipmentType>>(emptyList()) }
    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val db = Instance.getInstance(context).db
            val loaded = db.equipmentDao().findAll()
            val loadedUsages = loaded.associate { it.id to db.workoutDao().getEquipmentUsage(it) }
            val loadedTypes = db.equipmentTypeDao().findAll()
            withContext(Dispatchers.Main) {
                equipmentList = loaded
                usages = loadedUsages
                types = loadedTypes
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.equipment)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = null)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.equipmentTypesTitle)) },
                            onClick = { showMenu = false; onManageTypes() },
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddEquipment) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        },
    ) { padding ->
        val equipmentByType = equipmentList.groupBy { it.typeId }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (equipmentList.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.hintManageEquipment),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                    )
                }
            } else {
                types.forEach { type ->
                    val equipmentOfType = equipmentByType[type.id] ?: return@forEach
                    item { SettingsCategory(type.name) }
                    items(equipmentOfType) { equipment ->
                        EquipmentListItem(
                            equipment = equipment,
                            usage = usages[equipment.id] ?: 0.0,
                            typeIcon = type.icon,
                            onClick = { onShowEquipment(equipment.id) },
                        )
                    }
                }
                val orphans = equipmentList.filter { e -> types.none { it.id == e.typeId } }
                if (orphans.isNotEmpty()) {
                    item { SettingsCategory(stringResource(R.string.workoutTypeOther)) }
                    items(orphans) { equipment ->
                        EquipmentListItem(
                            equipment = equipment,
                            usage = usages[equipment.id] ?: 0.0,
                            typeIcon = null,
                            onClick = { onShowEquipment(equipment.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipmentListItem(
    equipment: Equipment,
    usage: Double,
    typeIcon: String?,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(equipment.name) },
        supportingContent = { EquipmentUsageBar(equipment, usage) },
        leadingContent = {
            typeIcon?.let {
                Icon(
                    painter = painterResource(WorkoutIcon.getIcon(it)),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .clickable(onClick = onClick)
            .alpha(if (equipment.active) 1f else 0.5f),
    )
}

@Composable
internal fun EquipmentUsageBar(equipment: Equipment, usage: Double) {
    val context = LocalContext.current
    val unit = equipment.durabilityUnitDecoded
    val total = equipment.durabilityTotal
    val fraction = if (total != null && total > 0) usage / total else 0.0
    val state = when {
        fraction >= 1.0 -> stringResource(R.string.equipmentWornOut)
        !equipment.active -> stringResource(R.string.equipmentRetired)
        else -> null
    }
    var usageText = formatDurability(context, unit, usage)
    if (total != null) usageText += " / " + formatDurability(context, unit, total)
    Column {
        Text(if (state == null) usageText else "$usageText · $state")
        if (total != null) {
            LinearProgressIndicator(
                progress = { fraction.toFloat().coerceIn(0f, 1f) },
                color = if (fraction >= 0.9) MaterialTheme.colorScheme.error else ProgressIndicatorDefaults.linearColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
        }
    }
}

internal fun formatDurability(context: Context, unit: DurabilityUnit, value: Double): String {
    val distanceUnitUtils = Instance.getInstance(context).distanceUnitUtils
    return when (unit) {
        DurabilityUnit.DISTANCE -> distanceUnitUtils.getDistance(value.roundToInt())
        DurabilityUnit.DURATION -> distanceUnitUtils.getHourMinuteTime(value.toLong())
        DurabilityUnit.REPETITIONS -> value.roundToInt().toString()
    }
}
