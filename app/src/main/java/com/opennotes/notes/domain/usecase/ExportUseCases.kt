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
import com.opennotes.notes.domain.repository.NoteRepository
import com.opennotes.notes.domain.util.ExportResult
import kotlinx.coroutines.flow.first

private val IMAGE_REFERENCE = Regex("""!\(images/([^)\n]+)\)""")

internal fun referencedImageNames(contents: List<String>): Set<String> =
    contents
        .flatMap { content -> IMAGE_REFERENCE.findAll(content).map { it.groupValues[1] } }
        .toSet()

class ExportUseCases(
    private val repository: NoteRepository,
    private val fileHandler: FileHandler,
    private val jsonHandler: JsonHandler,
) {
    suspend operator fun invoke(targetUriString: String): ExportResult {
        return try {
            val allNotes =
                repository
                    .getAllNotes()
                    .first()

            if (allNotes.isEmpty()) {
                return ExportResult.Error(R.string.error_no_notes_to_export)
            }

            val notesJson = jsonHandler.serializeNotes(allNotes)
            val imageNames = referencedImageNames(allNotes.map { it.content })

            val isSaved = fileHandler.exportBackupToZip(targetUriString, notesJson, imageNames)

            if (!isSaved) {
                return ExportResult.Error(R.string.error_could_not_save_export)
            }

            ExportResult.Success(targetUriString)
        } catch (e: Exception) {
            e.printStackTrace()
            ExportResult.Error(R.string.error_failed_export_notes)
        }
    }
}
