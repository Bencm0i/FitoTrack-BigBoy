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

import de.tadris.fitness.data.integration.endurain.EndurainUploadErrorMapper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EndurainUploadErrorMapperTest {

    @Test
    fun authFailureMentionsApiKeyAndUploadScope() {
        val message = EndurainUploadErrorMapper.messageForHttpFailure(403, "Forbidden")

        assertTrue(message.contains("API key"))
        assertTrue(message.contains("activities:upload"))
        assertFalse(EndurainUploadErrorMapper.shouldRetryHttpFailure(403))
    }

    @Test
    fun serverFailureIsRetryable() {
        val message = EndurainUploadErrorMapper.messageForHttpFailure(500, "Server error")

        assertTrue(message.contains("server error", ignoreCase = true))
        assertTrue(EndurainUploadErrorMapper.shouldRetryHttpFailure(500))
    }

    @Test
    fun conflictIsTreatedAsNonRetryableDuplicate() {
        val message = EndurainUploadErrorMapper.messageForHttpFailure(409, "Conflict")

        assertTrue(message.contains("already exist"))
        assertTrue(EndurainUploadErrorMapper.isDuplicateFailure(409, "Conflict"))
        assertFalse(EndurainUploadErrorMapper.shouldRetryHttpFailure(409))
    }

    @Test
    fun endurainDuplicateBadRequestIsTreatedAsDuplicate() {
        assertTrue(
            EndurainUploadErrorMapper.isDuplicateFailure(
                400,
                """{"detail":"Activity already exists"}""",
            )
        )
    }

    @Test
    fun otherBadRequestsAreNonRetryable() {
        assertFalse(EndurainUploadErrorMapper.isDuplicateFailure(400, "Bad Request"))
        assertFalse(EndurainUploadErrorMapper.shouldRetryHttpFailure(400))
    }
}
