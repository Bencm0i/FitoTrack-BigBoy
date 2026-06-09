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

import de.tadris.fitness.data.integration.http.HttpStatusMapper

object EndurainUploadErrorMapper {

    fun messageForHttpFailure(status: Int, _message: String): String = when (status) {
        401, 403 -> "Endurain authentication failed. Check the API key and activities:upload scope."
        404 -> "Endurain upload endpoint was not found. Check the Endurain URL."
        409 -> "This workout may already exist in Endurain."
        413 -> "The exported workout is too large for Endurain."
        in 500..599 -> "Endurain server error ($status). Try again later."
        else -> "Endurain upload failed (HTTP $status)."
    }

    fun messageForNetworkFailure(message: String?): String =
        "Network upload failed. Check the connection and Endurain URL." +
            message?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()

    fun isDuplicateFailure(status: Int, message: String): Boolean =
        status == 409 || (status == 400 && message.isDuplicateMessage())

    fun shouldRetryHttpFailure(status: Int): Boolean =
        status == 400 ||
            HttpStatusMapper.shouldRetry(
                status,
                nonRetryableStatuses = setOf(401, 403, 404, 409, 413),
            )

    private fun String.isDuplicateMessage(): Boolean {
        val normalized = lowercase()
        return "duplicate" in normalized ||
            "already exist" in normalized ||
            "already uploaded" in normalized
    }
}
