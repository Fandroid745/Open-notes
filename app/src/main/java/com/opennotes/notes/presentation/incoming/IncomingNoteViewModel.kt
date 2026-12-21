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

package com.opennotes.notes.presentation.incoming

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opennotes.notes.domain.usecase.NoteUseCases
import com.opennotes.notes.domain.util.TextImportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A note the app was asked to open through an intent. */
sealed interface IncomingNoteRequest {
    data class File(
        val uri: String,
    ) : IncomingNoteRequest

    data class Text(
        val text: String,
        val subject: String?,
    ) : IncomingNoteRequest
}

sealed interface IncomingNoteState {
    data object Idle : IncomingNoteState

    data object Importing : IncomingNoteState

    data class Imported(
        val noteId: Int,
    ) : IncomingNoteState

    data class Error(
        @StringRes val messageResId: Int,
    ) : IncomingNoteState
}

/**
 * Owns the import triggered by an `ACTION_VIEW` or `ACTION_SEND` intent.
 *
 * Keeping this in a ViewModel means the import survives activity recreation, and the activity
 * only needs to observe [state] to navigate or report an error.
 */
@HiltViewModel
class IncomingNoteViewModel
    @Inject
    constructor(
        private val noteUseCases: NoteUseCases,
    ) : ViewModel() {
        private val _state = MutableStateFlow<IncomingNoteState>(IncomingNoteState.Idle)
        val state: StateFlow<IncomingNoteState> = _state.asStateFlow()

        private val queue = ArrayDeque<IncomingNoteRequest>()
        private val _pending = MutableStateFlow<IncomingNoteRequest?>(null)
        val pending: StateFlow<IncomingNoteRequest?> = _pending.asStateFlow()

        /**
         * Holds the request until the note list is unlocked, so a locked app never imports
         * content the user has not authenticated for. Requests queue up so a second share
         * is not lost while the first import is still running.
         */
        fun enqueue(request: IncomingNoteRequest) {
            queue.addLast(request)
            _pending.value = queue.first()
        }

        /** Starts a queued import. Call once the content is visible. */
        fun importPending() {
            if (_state.value != IncomingNoteState.Idle) return
            val request = queue.removeFirstOrNull() ?: return

            _pending.value = queue.firstOrNull()
            _state.value = IncomingNoteState.Importing
            viewModelScope.launch {
                val result =
                    when (request) {
                        is IncomingNoteRequest.File -> noteUseCases.importTextNote(request.uri)
                        is IncomingNoteRequest.Text ->
                            noteUseCases.importTextNote.importSharedText(
                                text = request.text,
                                subject = request.subject,
                            )
                    }

                _state.value =
                    when (result) {
                        is TextImportResult.Success -> IncomingNoteState.Imported(result.noteId)
                        is TextImportResult.Error -> IncomingNoteState.Error(result.messageResId)
                    }
            }
        }

        fun consume() {
            if (_state.value !is IncomingNoteState.Importing) {
                _state.value = IncomingNoteState.Idle
            }
        }
    }
