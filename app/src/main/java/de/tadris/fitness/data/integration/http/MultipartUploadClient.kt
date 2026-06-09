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

package de.tadris.fitness.data.integration.http

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class MultipartUploadClient(
    private val connectionFactory: (URL) -> HttpURLConnection = { url ->
        url.openConnection() as HttpURLConnection
    },
) {

    fun postFile(
        url: URL,
        headers: Map<String, String>,
        filePart: FilePart,
        connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS,
    ): HttpResponse {
        require(filePart.file.exists()) { "Upload file does not exist" }

        val boundary = "fitotrack-${UUID.randomUUID()}"
        val connection = connectionFactory(url)

        return try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
            connection.setRequestProperty(
                "Content-Type",
                "multipart/form-data; boundary=$boundary"
            )

            connection.outputStream.buffered().use { output ->
                output.write("--$boundary\r\n".toByteArray())
                output.write(
                    (
                        "Content-Disposition: form-data; name=\"${filePart.name}\"; " +
                            "filename=\"${filePart.file.name}\"\r\n"
                        ).toByteArray()
                )
                output.write("Content-Type: ${filePart.contentType}\r\n\r\n".toByteArray())
                filePart.file.inputStream().use { input -> input.copyTo(output) }
                output.write("\r\n--$boundary--\r\n".toByteArray())
            }

            val status = connection.responseCode
            val body = readResponseBody(connection, status)
            HttpResponse(
                statusCode = status,
                message = body.ifBlank { connection.responseMessage.orEmpty() },
                body = body,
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

    data class FilePart(
        val name: String,
        val file: File,
        val contentType: String,
    )

    companion object {
        const val DEFAULT_CONNECT_TIMEOUT_MS = 15_000
        const val DEFAULT_READ_TIMEOUT_MS = 60_000
    }
}
