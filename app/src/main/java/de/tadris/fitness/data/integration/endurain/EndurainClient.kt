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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import de.tadris.fitness.data.integration.artifact.WorkoutArtifactFormat
import de.tadris.fitness.data.integration.http.HttpStatusMapper
import de.tadris.fitness.data.integration.http.MultipartUploadClient
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class EndurainClient private constructor(
    private val multipartUploadClient: MultipartUploadClient,
) {

    constructor() : this(MultipartUploadClient())

    constructor(
        connectionFactory: (URL) -> HttpURLConnection,
    ) : this(MultipartUploadClient(connectionFactory))

    fun uploadGpx(baseUrl: String, apiKey: String, file: File): EndurainUploadResult {
        val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
        require(normalizedBaseUrl.isNotEmpty()) { "Endurain URL is required" }
        require(apiKey.isNotBlank()) { "Endurain API key is required" }
        require(file.exists()) { "GPX file does not exist" }

        val response = multipartUploadClient.postFile(
            url = URL("$normalizedBaseUrl/api/v1/activities/create/upload"),
            headers = mapOf("X-API-Key" to apiKey),
            filePart = MultipartUploadClient.FilePart(
                name = "file",
                file = file,
                contentType = WorkoutArtifactFormat.GPX.contentType,
            ),
        )

        return EndurainUploadResult(
            success = HttpStatusMapper.isSuccessful(response.statusCode),
            httpStatus = response.statusCode,
            message = response.message,
            remoteId = response.body.extractRemoteId(),
        )
    }

    private fun String.extractRemoteId(): String? = try {
        val json = Json.parseToJsonElement(this).jsonObject
        json.stringValue("id")
            ?: json.stringValue("activity_id")
            ?: json.stringValue("activityId")
    } catch (_: Exception) {
        null
    }

    private fun JsonObject.stringValue(key: String): String? {
        val value = this[key] as? JsonPrimitive ?: return null
        return value.contentOrNull
    }

}
