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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.tadris.fitness.R
import de.tadris.fitness.recording.pacer.GoalState
import de.tadris.fitness.recording.pacer.GoalStatus
import de.tadris.fitness.util.unit.DistanceUnitUtils
import kotlin.math.abs
import kotlin.math.roundToLong

private const val FULL_SCALE_SECONDS = 60.0

@Composable
fun GoalProgressBar(
    state: GoalState,
    distanceUnitUtils: DistanceUnitUtils,
    modifier: Modifier = Modifier,
) {
    val ahead = state.gapSeconds >= 0
    val fraction = (abs(state.gapSeconds) / FULL_SCALE_SECONDS).coerceIn(0.0, 1.0).toFloat()
    val barColor = when (state.status) {
        GoalStatus.AHEAD -> MaterialTheme.colorScheme.primary
        GoalStatus.ON_TRACK -> MaterialTheme.colorScheme.tertiary
        GoalStatus.BEHIND -> MaterialTheme.colorScheme.error
    }
    val track = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.goalTitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = signedGap(state, distanceUnitUtils),
                style = MaterialTheme.typography.titleMedium,
                color = barColor,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(track),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                if (!ahead && fraction > 0f) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(barColor))
                }
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.onSurfaceVariant),
            )
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (ahead && fraction > 0f) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(barColor))
                }
            }
        }

        val requiredSpeed = state.requiredSpeed
        Text(
            text = if (requiredSpeed != null && requiredSpeed > 0) {
                stringResource(R.string.goalImpliedPace) + ": " +
                        distanceUnitUtils.getPace((1 / requiredSpeed) * 1000 / 60)
            } else {
                ""
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

private fun signedGap(state: GoalState, distanceUnitUtils: DistanceUnitUtils): String {
    val sign = if (state.gapSeconds < 0) "-" else "+"
    return sign + distanceUnitUtils.getMinuteSecondTime(abs(state.gapSeconds * 1000).roundToLong())
}
