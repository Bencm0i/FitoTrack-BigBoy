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

package de.tadris.fitness.data.integration

import android.content.Context
import de.tadris.fitness.data.endurain.EndurainSettingsRepository
import de.tadris.fitness.data.integration.endurain.EndurainIntegration
import de.tadris.fitness.data.integration.endurain.EndurainIntegrationConfig

class WorkoutIntegrationSettingsRepository(context: Context) {

    private val appContext = context.applicationContext

    fun getCommonSettings(integrationId: String): CommonIntegrationSettings =
        when (integrationId) {
            EndurainIntegration.ID -> EndurainSettingsRepository(appContext).getSettings().let { settings ->
                CommonIntegrationSettings(
                    enabled = settings.enabled,
                    autoSyncEnabled = settings.autoUploadEnabled,
                    wifiOnly = settings.wifiOnly,
                )
            }

            else -> CommonIntegrationSettings(
                enabled = false,
                autoSyncEnabled = false,
                wifiOnly = true,
            )
        }

    fun getSyncConfiguration(integrationId: String): IntegrationConfig? =
        when (integrationId) {
            EndurainIntegration.ID -> EndurainSettingsRepository(appContext)
                .getUploadConfiguration()
                ?.let { EndurainIntegrationConfig(baseUrl = it.baseUrl, apiKey = it.apiKey) }

            else -> null
        }
}
