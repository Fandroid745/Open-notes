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

package com.opennotes.notes.presentation.trash

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opennotes.R
import com.opennotes.notes.domain.model.Note
import com.opennotes.notes.domain.usecase.NoteUseCases
import com.opennotes.notes.presentation.reminder.ReminderManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrashViewModel
    @Inject
    constructor(
        private val noteUseCases: NoteUseCases,
        private val reminderManager: ReminderManager,
    ) : ViewModel() {
        private val _notes = mutableStateOf<List<Note>>(emptyList())
        val notes: State<List<Note>> = _notes

        private val _events = Channel<TrashEvent>(Channel.BUFFERED)
        val events = _events.receiveAsFlow()

        sealed class TrashEvent {
            data class ShowMessage(
                val messageResId: Int,
            ) : TrashEvent()
        }

        init {
            viewModelScope.launch {
                noteUseCases.getTrashNotes().collect { trashedNotes ->
                    _notes.value = trashedNotes
                }
            }
        }

        fun restoreNote(note: Note) {
            val noteId = note.id ?: return
            viewModelScope.launch {
                val restored =
                    try {
                        noteUseCases.restoreNotes(listOf(noteId))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        -1
                    }

                when {
                    restored < 0 -> _events.send(TrashEvent.ShowMessage(R.string.trash_operation_failed))
                    restored > 0 -> {
                        try {
                            noteUseCases.getNote(noteId)?.let(reminderManager::scheduleReminder)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Restore already succeeded. Reminder rescheduling is best effort.
                        }
                        _events.send(TrashEvent.ShowMessage(R.string.note_restored_msg))
                    }
                }
            }
        }

        fun deletePermanently(note: Note) {
            val noteId = note.id ?: return
            viewModelScope.launch {
                val deleted =
                    try {
                        noteUseCases.deleteNotesPermanently(listOf(noteId))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        -1
                    }

                when {
                    deleted < 0 -> _events.send(TrashEvent.ShowMessage(R.string.trash_operation_failed))
                    deleted > 0 -> {
                        try {
                            reminderManager.cancelReminders(listOf(noteId))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Note is already gone. A stale reminder is not fatal.
                        }
                        _events.send(TrashEvent.ShowMessage(R.string.note_deleted_forever_msg))
                    }
                }
            }
        }

        fun emptyTrash() {
            viewModelScope.launch {
                val noteIds =
                    try {
                        noteUseCases.getTrashNotes().first().mapNotNull { it.id }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                val deleted =
                    try {
                        noteUseCases.emptyTrash()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        -1
                    }

                when {
                    deleted < 0 -> _events.send(TrashEvent.ShowMessage(R.string.trash_operation_failed))
                    deleted > 0 -> {
                        try {
                            reminderManager.cancelReminders(noteIds)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Notes are already gone. A stale reminder is not fatal.
                        }
                        _events.send(TrashEvent.ShowMessage(R.string.trash_emptied_msg))
                    }
                }
            }
        }
    }
