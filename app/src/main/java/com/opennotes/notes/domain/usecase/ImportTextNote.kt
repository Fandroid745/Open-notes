/*
 *
 *  *  Copyright (c) 2026 Dhanush Sugganahalli <dhanush41230@gmail.com>
 *  *
 *  *  This program is free software; you can redistribute it and/or modify it under
 *  *  the terms of the GNU General Public License as published by the
 *  *  Free Software Foundation; either version 3 of the License, or (at your
 *  *  option) any later version.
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

import androidx.annotation.StringRes
import com.opennotes.R
import com.opennotes.notes.data.repository.FileHandler
import com.opennotes.notes.domain.model.DEFAULT_NOTE_COLOR
import com.opennotes.notes.domain.model.Note
import com.opennotes.notes.domain.repository.NoteRepository
import com.opennotes.notes.domain.util.TextImportResult

/** Keeps imported text files small enough to store and render comfortably. */
internal const val MAX_IMPORTED_TEXT_CHARS = 500_000

internal const val MAX_IMPORTED_TITLE_LENGTH = 80

internal const val FALLBACK_IMPORTED_TITLE = "Imported note"

internal data class ImportedTextDraft(
    val title: String,
    val content: String,
)

/**
 * Turns an arbitrary text file or shared snippet into the title/content pair a note needs.
 *
 * A file name always wins because it is the most stable label the user recognizes. Shared
 * text has no file name, so its subject is used before falling back to the first line.
 */
internal fun textNoteDraft(
    rawContent: String,
    titleHint: String?,
    hintIsFileName: Boolean,
): ImportedTextDraft? {
    val content = rawContent.removePrefix("\uFEFF")
    if (content.isBlank()) return null

    val title =
        if (hintIsFileName) {
            noteTitleFromFileName(titleHint) ?: noteTitleFromContent(content)
        } else {
            titleHint?.trim()?.takeIf { it.isNotBlank() }?.take(MAX_IMPORTED_TITLE_LENGTH)
                ?: noteTitleFromContent(content)
        }

    return ImportedTextDraft(title = title, content = content)
}

internal fun noteTitleFromFileName(fileName: String?): String? =
    fileName
        ?.substringBeforeLast('.')
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.take(MAX_IMPORTED_TITLE_LENGTH)

internal fun noteTitleFromContent(content: String): String {
    val firstLine =
        content
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            ?: return FALLBACK_IMPORTED_TITLE

    val withoutHeading = firstLine.trimStart('#').trim()
    return withoutHeading
        .takeIf { it.isNotBlank() }
        ?.take(MAX_IMPORTED_TITLE_LENGTH)
        ?: FALLBACK_IMPORTED_TITLE
}

/**
 * Imports plain text and Markdown files as notes.
 *
 * Notes keep the file content verbatim (minus a UTF-8 BOM), so Markdown syntax still renders
 * after import. Edits are stored in the database and are not written back to the source file.
 */
class ImportTextNote(
    private val repository: NoteRepository,
    private val fileHandler: FileHandler,
) {
    suspend operator fun invoke(uriString: String): TextImportResult {
        val content =
            try {
                fileHandler.readTextFromUri(uriString, MAX_IMPORTED_TEXT_CHARS)
            } catch (_: Exception) {
                return TextImportResult.Error(R.string.error_could_not_read_file)
            }

        // Explicit intents can bypass MIME filters and hand us binary data.
        if (content.contains('\u0000')) {
            return TextImportResult.Error(R.string.error_not_text_file)
        }

        val displayName = fileHandler.getDisplayName(uriString)
        return createNote(
            content = content,
            titleHint = displayName,
            hintIsFileName = true,
            emptyMessageResId = R.string.error_file_is_empty,
        )
    }

    suspend fun importSharedText(
        text: String,
        subject: String?,
    ): TextImportResult =
        if (text.length > MAX_IMPORTED_TEXT_CHARS) {
            TextImportResult.Error(R.string.error_text_too_large)
        } else {
            createNote(
                content = text,
                titleHint = subject,
                hintIsFileName = false,
                emptyMessageResId = R.string.error_nothing_to_import,
            )
        }

    private suspend fun createNote(
        content: String,
        titleHint: String?,
        hintIsFileName: Boolean,
        @StringRes emptyMessageResId: Int,
    ): TextImportResult {
        val draft =
            textNoteDraft(content, titleHint, hintIsFileName)
                ?: return TextImportResult.Error(emptyMessageResId)

        val now = System.currentTimeMillis()
        return try {
            val noteId =
                repository.insertNote(
                    Note(
                        title = draft.title,
                        content = draft.content,
                        createdAt = now,
                        updatedAt = now,
                        color = DEFAULT_NOTE_COLOR,
                    ),
                )
            TextImportResult.Success(noteId)
        } catch (_: Exception) {
            TextImportResult.Error(R.string.error_could_not_save_note)
        }
    }
}
