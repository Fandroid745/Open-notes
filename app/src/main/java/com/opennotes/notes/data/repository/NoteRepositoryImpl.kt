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

package com.opennotes.notes.data.repository

import com.opennotes.notes.data.datasource.NoteDao
import com.opennotes.notes.data.datasource.toNoteEntity
import com.opennotes.notes.domain.model.Note
import com.opennotes.notes.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoteRepositoryImpl(
    private val dao: NoteDao,
) : NoteRepository {
    override fun getAllNotes(): Flow<List<Note>> = dao.getNotes().map { entities -> entities.map { it.toNote() } }

    override fun getTrashedNotes(): Flow<List<Note>> = dao.getTrashedNotes().map { entities -> entities.map { it.toNote() } }

    override suspend fun getNoteById(id: Int): Note? = dao.getNoteById(id)?.toNote()

    override suspend fun insertNote(note: Note): Int = dao.insertNote(note.copy(id = null, deletedAt = null).toNoteEntity()).toInt()

    override suspend fun updateNote(note: Note): Boolean {
        val id = note.id ?: return false
        return dao.updateActiveNote(
            id = id,
            title = note.title,
            content = note.content,
            color = note.color,
            updatedAt = note.updatedAt,
            isPinned = note.isPinned,
            reminderTime = note.reminderTime,
            repeatInterval = note.repeatInterval,
            repeatUnit = note.repeatUnit,
        ) > 0
    }

    override suspend fun updateNoteContent(note: Note): Boolean {
        val id = note.id ?: return false
        return dao.updateActiveNoteContent(
            id = id,
            title = note.title,
            content = note.content,
            color = note.color,
            updatedAt = note.updatedAt,
            isPinned = note.isPinned,
        ) > 0
    }

    override suspend fun setPinned(
        ids: List<Int>,
        isPinned: Boolean,
    ): Int {
        if (ids.isEmpty()) return 0
        return ids.distinct().chunked(SQLITE_BATCH_SIZE).sumOf { chunk -> dao.updatePinned(chunk, isPinned) }
    }

    override suspend fun updateReminder(
        id: Int,
        expectedReminderTime: Long,
        reminderTime: Long?,
        repeatInterval: Long?,
        repeatUnit: String?,
    ): Int = dao.updateActiveReminder(id, expectedReminderTime, reminderTime, repeatInterval, repeatUnit)

    override suspend fun moveNotesToTrash(
        ids: List<Int>,
        deletedAt: Long,
    ): Int {
        if (ids.isEmpty()) return 0
        return ids.distinct().chunked(SQLITE_BATCH_SIZE).sumOf { chunk -> dao.moveNotesToTrash(chunk, deletedAt) }
    }

    override suspend fun restoreNotes(ids: List<Int>): Int {
        if (ids.isEmpty()) return 0
        return ids.distinct().chunked(SQLITE_BATCH_SIZE).sumOf { chunk -> dao.restoreNotes(chunk) }
    }

    override suspend fun deleteNotesPermanently(ids: List<Int>): Int {
        if (ids.isEmpty()) return 0
        return ids.distinct().chunked(SQLITE_BATCH_SIZE).sumOf { chunk -> dao.deleteNotesPermanently(chunk) }
    }

    override suspend fun emptyTrash(): Int = dao.emptyTrash()

    override fun searchNotes(query: String): Flow<List<Note>> = dao.searchNotes(query).map { entities -> entities.map { it.toNote() } }

    override suspend fun insertNotes(notes: List<Note>) {
        if (notes.isEmpty()) return
        dao.insertAll(notes.map { it.copy(id = null, deletedAt = null).toNoteEntity() })
    }

    private companion object {
        // Stay well below the SQLite limit on bind variables per query.
        const val SQLITE_BATCH_SIZE = 500
    }
}
