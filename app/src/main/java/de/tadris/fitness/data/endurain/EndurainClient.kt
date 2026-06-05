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

package de.tadris.fitness.data.endurain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class EndurainClient(
    private val connectionFactory: (URL) -> HttpURLConnection = { url ->
        url.openConnection() as HttpURLConnection
    },
) {

    fun uploadGpx(baseUrl: String, apiKey: String, file: File): EndurainUploadResult {
        val normalizedBaseUrl = baseUrl.trim().trimEnd('/')
        require(normalizedBaseUrl.isNotEmpty()) { "Endurain URL is required" }
        require(apiKey.isNotBlank()) { "Endurain API key is required" }
        require(file.exists()) { "GPX file does not exist" }

        val boundary = "fitotrack-${UUID.randomUUID()}"
        val connection = connectionFactory(
            URL("$normalizedBaseUrl/api/v1/activities/create/upload")
        )

        return try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("X-API-Key", apiKey)
            connection.setRequestProperty(
                "Content-Type",
                "multipart/form-data; boundary=$boundary"
            )

            connection.outputStream.buffered().use { output ->
                output.write("--$boundary\r\n".toByteArray())
                output.write(
                    (
                        "Content-Disposition: form-data; name=\"file\"; " +
                            "filename=\"${file.name}\"\r\n"
                        ).toByteArray()
                )
                output.write("Content-Type: application/gpx+xml\r\n\r\n".toByteArray())
                file.inputStream().use { input -> input.copyTo(output) }
                output.write("\r\n--$boundary--\r\n".toByteArray())
            }

            val status = connection.responseCode
            val body = readResponseBody(connection, status)
            EndurainUploadResult(
                success = status in 200..299,
                httpStatus = status,
                message = body.ifBlank { connection.responseMessage.orEmpty() },
                remoteId = body.extractRemoteId(),
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun readResponseBody(connection: HttpURLConnection, status: Int): String {
        val stream = if (status in 200..299) {
            runCatching { connection.inputStream }.getOrNull()
        } else {
            connection.errorStream ?: runCatching { connection.inputStream }.getOrNull()
        } ?: return ""
        return stream.bufferedReader().use { it.readText() }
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

    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 60_000
    }
}
