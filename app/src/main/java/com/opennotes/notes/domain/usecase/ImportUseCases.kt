/*
 *
 *  *  Copyright (c) 2026 Dhanush Sugganahalli <dhanush41230@gmail.com>
 *  *
 *  *  This program is free software; you can redistribute it and/or modify it under
 *  *  the terms of the GNU General Public License as published by the Free Software
 *  *  Foundation; either version 3 of the License, or (at your option) any later
 *  *  version.
 *  *
 *  *  This program is distributed in the hope that it will be useful, but WITHOUT ANY
 *  *  WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 *  *  PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *  *
 *  *  You should have received a copy of the GNU General Public License along with
 *  *  this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.opennotes.notes.domain.usecase

import com.opennotes.R
import com.opennotes.notes.data.repository.FileHandler
import com.opennotes.notes.data.repository.JsonHandler
import com.opennotes.notes.domain.model.DEFAULT_NOTE_COLOR
import com.opennotes.notes.domain.model.Note
import com.opennotes.notes.domain.repository.NoteRepository
import com.opennotes.notes.domain.util.ImportResult
import kotlinx.serialization.json.*

class ImportUseCases(
    private val repository: NoteRepository,
    private val fileHandler: FileHandler,
    private val jsonHandler: JsonHandler,
) {
    suspend operator fun invoke(fileUriString: String): ImportResult {
        return try {
            val notesJson =
                try {
                    fileHandler.importBackupFromZip(fileUriString) ?: throw Exception("notes.json not found in zip")
                } catch (e: Exception) {
                    fileHandler.readTextFromUri(fileUriString)
                }

            if (notesJson.isBlank()) {
                return ImportResult.Error(R.string.error_file_is_empty)
            }

            // Deserialize with validation - catch invalid JSON first
            val rawNotes =
                try {
                    jsonHandler.parseToJsonArray(notesJson)
                } catch (e: Exception) {
                    return ImportResult.Error(R.string.error_invalid_json)
                }

            if (rawNotes.isEmpty()) {
                return ImportResult.Error(R.string.error_no_notes_found)
            }

            // Validate and construct trusted Note objects
            val validNotes =
                rawNotes.mapNotNull { element ->
                    val rawNote = element as? JsonObject ?: return@mapNotNull null
                    val title = rawNote["title"]?.jsonPrimitive?.contentOrNull?.trim()
                    val content = rawNote["content"]?.jsonPrimitive?.contentOrNull?.trim()

                    // Robust time mapping: createdAt -> timestamp -> now
                    val now = System.currentTimeMillis()
                    val createdAt =
                        rawNote["createdAt"]?.jsonPrimitive?.longOrNull
                            ?: rawNote["timestamp"]?.jsonPrimitive?.longOrNull
                            ?: now

                    val updatedAt = rawNote["updatedAt"]?.jsonPrimitive?.longOrNull ?: createdAt
                    val color =
                        rawNote["color"]?.jsonPrimitive?.intOrNull?.takeIf { it != 0 } ?: DEFAULT_NOTE_COLOR

                    // Only create Note if it has at least some content or title
                    if (title?.isNotBlank() == true || content?.isNotBlank() == true) {
                        Note(
                            title = title ?: "",
                            content = content ?: "",
                            createdAt = createdAt,
                            updatedAt = updatedAt,
                            color = color,
                            id = null,
                            deletedAt = null,
                        )
                    } else {
                        null // Skip empty notes
                    }
                }

            if (validNotes.isEmpty()) {
                return ImportResult.Error(R.string.error_no_valid_notes)
            }

            repository.insertNotes(validNotes)

            ImportResult.Success
        } catch (e: Exception) {
            e.printStackTrace()
            ImportResult.Error(R.string.error_failed_import_notes)
        }
    }
}
