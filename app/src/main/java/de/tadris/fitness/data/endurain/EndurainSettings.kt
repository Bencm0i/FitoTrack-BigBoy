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

data class EndurainSettings(
    val enabled: Boolean,
    val baseUrl: String,
    val apiKeyConfigured: Boolean,
    val autoUploadEnabled: Boolean,
    val wifiOnly: Boolean,
) {
    val baseUrlValid: Boolean get() = baseUrl.isEndurainHttpUrl()
    val configured: Boolean get() = baseUrlValid && apiKeyConfigured
    val canUpload: Boolean get() = enabled && configured
    val canAutoUpload: Boolean get() = canUpload && autoUploadEnabled
}

data class EndurainUploadConfiguration(
    val baseUrl: String,
    val apiKey: String,
    val wifiOnly: Boolean,
)
