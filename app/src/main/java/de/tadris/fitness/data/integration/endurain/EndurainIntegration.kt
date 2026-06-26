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

package de.tadris.fitness.data.integration.endurain

import android.content.Context
import de.tadris.fitness.data.Workout
import de.tadris.fitness.data.endurain.EndurainClient
import de.tadris.fitness.data.endurain.EndurainSettingsRepository
import de.tadris.fitness.data.endurain.EndurainUploadErrorMapper
import de.tadris.fitness.data.integration.CommonIntegrationSettings
import de.tadris.fitness.data.integration.IntegrationConfig
import de.tadris.fitness.data.integration.SecretRedactor
import de.tadris.fitness.data.integration.SyncResult
import de.tadris.fitness.data.integration.WorkoutEnqueueContext
import de.tadris.fitness.data.integration.WorkoutIntegration
import de.tadris.fitness.data.integration.artifact.FitoTrackWorkoutArtifactProvider
import de.tadris.fitness.data.integration.artifact.WorkoutArtifactFormat
import de.tadris.fitness.data.integration.artifact.WorkoutArtifactProvider
import java.io.IOException

data class EndurainIntegrationConfig(
    override val integrationId: String = EndurainIntegration.ID,
    val baseUrl: String,
    val apiKey: String,
) : IntegrationConfig

class EndurainIntegration(
    private val artifactProvider: WorkoutArtifactProvider = FitoTrackWorkoutArtifactProvider(),
    private val client: EndurainClient = EndurainClient(),
) : WorkoutIntegration {

    override val id: String = ID

    override fun isConfigured(config: IntegrationConfig): Boolean =
        config is EndurainIntegrationConfig &&
            config.baseUrl.isNotBlank() &&
            config.apiKey.isNotBlank()

    override fun shouldEnqueue(workout: Workout, context: WorkoutEnqueueContext): Boolean =
        context.hasRouteData

    override fun loadConfig(context: Context): IntegrationConfig? =
        EndurainSettingsRepository(context).getUploadConfiguration()
            ?.let { EndurainIntegrationConfig(baseUrl = it.baseUrl, apiKey = it.apiKey) }

    override fun loadCommonSettings(context: Context): CommonIntegrationSettings {
        val settings = EndurainSettingsRepository(context).getSettings()
        return CommonIntegrationSettings(
            enabled = settings.enabled,
            autoSyncEnabled = settings.autoUploadEnabled,
            wifiOnly = settings.wifiOnly,
        )
    }

    override suspend fun syncWorkout(
        context: Context,
        workoutId: Long,
        config: IntegrationConfig,
    ): SyncResult {
        val endurainConfig = config as? EndurainIntegrationConfig
            ?: return SyncResult.PermanentFailure("Invalid Endurain configuration")
        if (!isConfigured(endurainConfig)) {
            return SyncResult.PermanentFailure("Endurain is not configured")
        }

        return try {
            val file = artifactProvider.createArtifact(context, workoutId, WorkoutArtifactFormat.GPX)
            val uploadResult = client.uploadGpx(
                endurainConfig.baseUrl,
                endurainConfig.apiKey,
                file,
            )

            when {
                uploadResult.success -> SyncResult.Success(uploadResult.remoteId)
                EndurainUploadErrorMapper.isDuplicateFailure(uploadResult.httpStatus, uploadResult.message) ->
                    SyncResult.Duplicate(uploadResult.remoteId)

                EndurainUploadErrorMapper.shouldRetryHttpFailure(uploadResult.httpStatus) ->
                    SyncResult.RetryableFailure(
                        EndurainUploadErrorMapper.messageForHttpFailure(
                            uploadResult.httpStatus,
                            uploadResult.message,
                        ).withoutSecret(endurainConfig.apiKey)
                    )

                else -> SyncResult.PermanentFailure(
                    EndurainUploadErrorMapper.messageForHttpFailure(
                        uploadResult.httpStatus,
                        uploadResult.message,
                    ).withoutSecret(endurainConfig.apiKey)
                )
            }
        } catch (e: IOException) {
            SyncResult.RetryableFailure(
                EndurainUploadErrorMapper.messageForNetworkFailure(e.message)
                    .withoutSecret(endurainConfig.apiKey)
            )
        } catch (e: Exception) {
            SyncResult.PermanentFailure(
                (e.message ?: "Upload failed").withoutSecret(endurainConfig.apiKey)
            )
        }
    }

    private fun String.withoutSecret(secret: String): String =
        SecretRedactor.redact(this, secret)

    companion object {
        const val ID = "endurain"
    }
}
