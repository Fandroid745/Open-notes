package com.opennotes.notes.data.repository

import com.opennotes.notes.data.datasource.NoteDao
import com.opennotes.notes.data.datasource.NoteEntity
import com.opennotes.notes.domain.model.Note
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRepositoryImplTest {
    private val dao = FakeNoteDao()
    private val repository = NoteRepositoryImpl(dao)

    @Test
    fun insertNote_alwaysCreatesANewActiveNote() =
        runBlocking {
            val id =
                repository.insertNote(
                    sampleNote().copy(id = 42, deletedAt = 1234L),
                )

            assertEquals(99, id)
            assertEquals(1, dao.insertedEntities.size)
            assertNull(dao.insertedEntities.single().id)
            assertNull(dao.insertedEntities.single().deletedAt)
        }

    @Test
    fun insertNotes_alwaysCreatesNewActiveNotes() =
        runBlocking {
            repository.insertNotes(listOf(sampleNote().copy(id = 1, deletedAt = 99L)))

            assertNull(dao.insertedEntities.single().id)
            assertNull(dao.insertedEntities.single().deletedAt)
        }

    @Test
    fun updateNote_withoutIdDoesNotTouchDao() =
        runBlocking {
            assertFalse(repository.updateNote(sampleNote().copy(id = null)))
            assertNull(dao.updateCall)
        }

    @Test
    fun updateNote_usesTargetedActiveUpdate() =
        runBlocking {
            val note =
                sampleNote().copy(
                    id = 7,
                    title = "Updated",
                    content = "Updated content",
                    color = 5,
                    updatedAt = 555L,
                    isPinned = true,
                    reminderTime = 1000L,
                    repeatInterval = 2L,
                    repeatUnit = "DAYS",
                )

            assertTrue(repository.updateNote(note))
            assertEquals(
                UpdateCall(
                    id = 7,
                    title = "Updated",
                    content = "Updated content",
                    color = 5,
                    updatedAt = 555L,
                    isPinned = true,
                    reminderTime = 1000L,
                    repeatInterval = 2L,
                    repeatUnit = "DAYS",
                ),
                dao.updateCall,
            )
        }

    @Test
    fun updateNote_returnsFalseWhenTargetIsNoLongerActive() =
        runBlocking {
            dao.updateRows = 0

            assertFalse(repository.updateNote(sampleNote().copy(id = 7)))
        }

    @Test
    fun trashAndPurgeOperations_distinctIdsAndIgnoreEmptyRequests() =
        runBlocking {
            repository.moveNotesToTrash(listOf(1, 1, 2), deletedAt = 999L)
            assertEquals(listOf(1, 2), dao.moveIds)
            assertEquals(999L, dao.moveDeletedAt)

            repository.restoreNotes(listOf(2, 2, 3))
            assertEquals(listOf(2, 3), dao.restoreIds)

            repository.deleteNotesPermanently(listOf(3, 3, 4))
            assertEquals(listOf(3, 4), dao.deleteIds)

            dao.resetCalls()
            repository.moveNotesToTrash(emptyList(), deletedAt = 1L)
            repository.restoreNotes(emptyList())
            repository.deleteNotesPermanently(emptyList())
            repository.setPinned(emptyList(), true)
            repository.insertNotes(emptyList())

            assertNull(dao.moveIds)
            assertNull(dao.restoreIds)
            assertNull(dao.deleteIds)
            assertNull(dao.pinnedIds)
            assertTrue(dao.insertedEntities.isEmpty())
        }

    @Test
    fun setPinned_usesDistinctActiveIds() =
        runBlocking {
            assertEquals(2, repository.setPinned(listOf(4, 4, 5), isPinned = true))
            assertEquals(listOf(4, 5), dao.pinnedIds)
            assertEquals(true, dao.pinnedValue)
        }

    @Test
    fun updateReminder_usesExpectedActiveReminderGuard() =
        runBlocking {
            assertEquals(1, repository.updateReminder(8, 400L, 500L, 3L, "HOURS"))
            assertEquals(8, dao.reminderId)
            assertEquals(400L, dao.expectedReminderTime)
            assertEquals(500L, dao.reminderTime)
            assertEquals(3L, dao.reminderRepeatInterval)
            assertEquals("HOURS", dao.reminderRepeatUnit)
        }

    @Test
    fun searchNotes_delegatesAndMapsActiveNotes() =
        runBlocking {
            dao.activeNotes.value = listOf(sampleEntity(id = 3, deletedAt = null))

            val result = repository.searchNotes("title").first()

            assertEquals("title", dao.searchQuery)
            assertEquals(listOf(3), result.map { it.id })
        }

    @Test
    fun emptyTrash_delegatesAndReturnsDeletedCount() =
        runBlocking {
            dao.emptyTrashResult = 4

            assertEquals(4, repository.emptyTrash())
            assertEquals(1, dao.emptyTrashCalls)
        }

    @Test
    fun activeAndTrashFlows_mapDeletedAtSeparately() =
        runBlocking {
            dao.activeNotes.value = listOf(sampleEntity(id = 1, deletedAt = null))
            dao.trashedNotes.value = listOf(sampleEntity(id = 2, deletedAt = 123L))

            val active = repository.getAllNotes().first()
            val trashed = repository.getTrashedNotes().first()

            assertEquals(listOf(1), active.map { it.id })
            assertNull(active.single().deletedAt)
            assertEquals(listOf(2), trashed.map { it.id })
            assertEquals(123L, trashed.single().deletedAt)
        }

    @Test
    fun getNoteById_returnsOnlyWhatDaoConsidersActive() =
        runBlocking {
            dao.noteById = sampleEntity(id = 5, deletedAt = null)
            assertEquals(5, repository.getNoteById(5)?.id)

            dao.noteById = null
            assertNull(repository.getNoteById(5))
        }

    private fun sampleNote() =
        Note(
            title = "Title",
            content = "Content",
            createdAt = 10L,
            updatedAt = 20L,
            color = 1,
            isPinned = false,
            reminderTime = null,
            repeatInterval = null,
            repeatUnit = null,
            id = null,
            deletedAt = null,
        )

    private fun sampleEntity(
        id: Int,
        deletedAt: Long?,
    ) = NoteEntity(
        title = "Title",
        content = "Content",
        createdAt = 10L,
        updatedAt = 20L,
        color = 1,
        isPinned = false,
        reminderTime = null,
        repeatInterval = null,
        repeatUnit = null,
        id = id,
        deletedAt = deletedAt,
    )

    private data class UpdateCall(
        val id: Int,
        val title: String,
        val content: String,
        val color: Int,
        val updatedAt: Long,
        val isPinned: Boolean,
        val reminderTime: Long?,
        val repeatInterval: Long?,
        val repeatUnit: String?,
    )

    private class FakeNoteDao : NoteDao {
        val activeNotes = MutableStateFlow<List<NoteEntity>>(emptyList())
        val trashedNotes = MutableStateFlow<List<NoteEntity>>(emptyList())
        val insertedEntities = mutableListOf<NoteEntity>()
        var noteById: NoteEntity? = null
        var updateRows = 1
        var updateCall: UpdateCall? = null
        var pinnedIds: List<Int>? = null
        var pinnedValue: Boolean? = null
        var reminderId: Int? = null
        var expectedReminderTime: Long? = null
        var reminderTime: Long? = null
        var reminderRepeatInterval: Long? = null
        var reminderRepeatUnit: String? = null
        var moveIds: List<Int>? = null
        var moveDeletedAt: Long? = null
        var restoreIds: List<Int>? = null
        var deleteIds: List<Int>? = null
        var emptyTrashResult = 0
        var emptyTrashCalls = 0
        var searchQuery: String? = null

        fun resetCalls() {
            moveIds = null
            restoreIds = null
            deleteIds = null
            pinnedIds = null
            insertedEntities.clear()
        }

        override fun getNotes(): Flow<List<NoteEntity>> = activeNotes

        override fun getTrashedNotes(): Flow<List<NoteEntity>> = trashedNotes

        override suspend fun getNoteById(id: Int): NoteEntity? = noteById

        override suspend fun insertNote(note: NoteEntity): Long {
            insertedEntities.add(note)
            return 99L
        }

        override suspend fun updateActiveNote(
            id: Int,
            title: String,
            content: String,
            color: Int,
            updatedAt: Long,
            isPinned: Boolean,
            reminderTime: Long?,
            repeatInterval: Long?,
            repeatUnit: String?,
        ): Int {
            updateCall =
                UpdateCall(
                    id = id,
                    title = title,
                    content = content,
                    color = color,
                    updatedAt = updatedAt,
                    isPinned = isPinned,
                    reminderTime = reminderTime,
                    repeatInterval = repeatInterval,
                    repeatUnit = repeatUnit,
                )
            return updateRows
        }

        override suspend fun updateActiveNoteContent(
            id: Int,
            title: String,
            content: String,
            color: Int,
            updatedAt: Long,
            isPinned: Boolean,
        ): Int = updateRows

        override suspend fun updatePinned(
            ids: List<Int>,
            isPinned: Boolean,
        ): Int {
            pinnedIds = ids
            pinnedValue = isPinned
            return ids.size
        }

        override suspend fun updateActiveReminder(
            id: Int,
            expectedReminderTime: Long,
            reminderTime: Long?,
            repeatInterval: Long?,
            repeatUnit: String?,
        ): Int {
            reminderId = id
            this.expectedReminderTime = expectedReminderTime
            this.reminderTime = reminderTime
            reminderRepeatInterval = repeatInterval
            reminderRepeatUnit = repeatUnit
            return 1
        }

        override suspend fun moveNotesToTrash(
            ids: List<Int>,
            deletedAt: Long,
        ): Int {
            moveIds = ids
            moveDeletedAt = deletedAt
            return ids.size
        }

        override suspend fun restoreNotes(ids: List<Int>): Int {
            restoreIds = ids
            return ids.size
        }

        override suspend fun deleteNotesPermanently(ids: List<Int>): Int {
            deleteIds = ids
            return ids.size
        }

        override suspend fun emptyTrash(): Int {
            emptyTrashCalls++
            return emptyTrashResult
        }

        override fun searchNotes(query: String): Flow<List<NoteEntity>> {
            searchQuery = query
            return activeNotes
        }

        override suspend fun insertAll(notes: List<NoteEntity>) {
            insertedEntities.addAll(notes)
        }
    }
}
