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

package com.opennotes.notes.data.datasource

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query(value = "SELECT * FROM Note WHERE deletedAt IS NULL")
    fun getNotes(): Flow<List<NoteEntity>>

    @Query(value = "SELECT * FROM Note WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun getTrashedNotes(): Flow<List<NoteEntity>>

    @Query(value = "SELECT * FROM Note WHERE id = :id AND deletedAt IS NULL")
    suspend fun getNoteById(id: Int): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNote(note: NoteEntity): Long

    @Query(
        value =
            """
            UPDATE Note
            SET title = :title,
                content = :content,
                color = :color,
                updatedAt = :updatedAt,
                isPinned = :isPinned,
                reminderTime = :reminderTime,
                repeatInterval = :repeatInterval,
                repeatUnit = :repeatUnit
            WHERE id = :id AND deletedAt IS NULL
            """,
    )
    suspend fun updateActiveNote(
        id: Int,
        title: String,
        content: String,
        color: Int,
        updatedAt: Long,
        isPinned: Boolean,
        reminderTime: Long?,
        repeatInterval: Long?,
        repeatUnit: String?,
    ): Int

    @Query(
        value =
            """
            UPDATE Note
            SET title = :title,
                content = :content,
                color = :color,
                updatedAt = :updatedAt,
                isPinned = :isPinned
            WHERE id = :id AND deletedAt IS NULL
            """,
    )
    suspend fun updateActiveNoteContent(
        id: Int,
        title: String,
        content: String,
        color: Int,
        updatedAt: Long,
        isPinned: Boolean,
    ): Int

    @Query(value = "UPDATE Note SET isPinned = :isPinned WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun updatePinned(
        ids: List<Int>,
        isPinned: Boolean,
    ): Int

    @Query(
        value =
            """
            UPDATE Note
            SET reminderTime = :reminderTime,
                repeatInterval = :repeatInterval,
                repeatUnit = :repeatUnit
            WHERE id = :id AND deletedAt IS NULL AND reminderTime = :expectedReminderTime
            """,
    )
    suspend fun updateActiveReminder(
        id: Int,
        expectedReminderTime: Long,
        reminderTime: Long?,
        repeatInterval: Long?,
        repeatUnit: String?,
    ): Int

    @Query(value = "UPDATE Note SET deletedAt = :deletedAt WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun moveNotesToTrash(
        ids: List<Int>,
        deletedAt: Long,
    ): Int

    @Query(value = "UPDATE Note SET deletedAt = NULL WHERE id IN (:ids) AND deletedAt IS NOT NULL")
    suspend fun restoreNotes(ids: List<Int>): Int

    @Query(value = "DELETE FROM Note WHERE id IN (:ids) AND deletedAt IS NOT NULL")
    suspend fun deleteNotesPermanently(ids: List<Int>): Int

    @Query(value = "DELETE FROM Note WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash(): Int

    @Query(
        value =
            "SELECT * FROM Note WHERE deletedAt IS NULL AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')",
    )
    fun searchNotes(query: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(notes: List<NoteEntity>)
}
