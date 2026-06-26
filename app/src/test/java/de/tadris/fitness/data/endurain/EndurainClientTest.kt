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

import de.tadris.fitness.data.integration.endurain.EndurainClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class EndurainClientTest {

    @Test
    fun uploadGpxBuildsMultipartRequestWithApiKeyHeader() {
        lateinit var connection: FakeHttpConnection
        val file = File.createTempFile("endurain-client", ".gpx").apply {
            writeText("<gpx></gpx>")
        }
        val client = EndurainClient { url ->
            FakeHttpConnection(url, statusCode = 201, responseBody = """{"id":"activity-1"}""")
                .also { connection = it }
        }

        val result = client.uploadGpx(
            baseUrl = "https://endurain.example.com/",
            apiKey = "endurain_secret",
            file = file,
        )

        assertTrue(result.success)
        assertEquals("activity-1", result.remoteId)
        assertEquals("https://endurain.example.com/api/v1/activities/create/upload", connection.url.toString())
        assertEquals(null, connection.url.query)
        assertEquals("endurain_secret", connection.requestHeaders["X-API-Key"])
        assertTrue(connection.requestHeaders["Content-Type"]!!.startsWith("multipart/form-data; boundary="))
        assertTrue(connection.outputText.contains("name=\"file\""))
        assertTrue(connection.outputText.contains("filename=\"${file.name}\""))
        assertTrue(connection.outputText.contains("Content-Type: application/gpx+xml"))
        assertTrue(connection.outputText.contains("<gpx></gpx>"))
        assertFalse(connection.url.toString().contains("endurain_secret"))
    }

    private class FakeHttpConnection(
        url: URL,
        private val statusCode: Int,
        private val responseBody: String,
    ) : HttpURLConnection(url) {

        val requestHeaders = mutableMapOf<String, String>()
        private val output = ByteArrayOutputStream()
        val outputText: String get() = output.toString(Charsets.UTF_8.name())

        override fun connect() = Unit

        override fun disconnect() = Unit

        override fun usingProxy(): Boolean = false

        override fun getOutputStream(): ByteArrayOutputStream = output

        override fun getInputStream(): ByteArrayInputStream =
            ByteArrayInputStream(responseBody.toByteArray())

        override fun getErrorStream(): ByteArrayInputStream =
            ByteArrayInputStream(responseBody.toByteArray())

        override fun getResponseCode(): Int = statusCode

        override fun getResponseMessage(): String = "OK"

        override fun setRequestProperty(key: String, value: String) {
            requestHeaders[key] = value
        }
    }
}
