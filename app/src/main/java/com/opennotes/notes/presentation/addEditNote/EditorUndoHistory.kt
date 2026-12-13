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

package com.opennotes.notes.presentation.addEditNote

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue

/** Editor state captured before a change, including the cursor/selection of the content field. */
data class EditorSnapshot(
    val title: String,
    val content: TextFieldValue,
)

/**
 * Linear undo/redo history for the note editor.
 *
 * Snapshots are recorded *before* a change is applied, so [undo] restores the state the
 * user saw prior to the edit. Consecutive edits of the same field within
 * [COALESCE_WINDOW_MS] collapse into a single step, which keeps a typing burst as one undo.
 * Discrete actions can pass `forceNewStep = true` to avoid merging with the preceding burst.
 */
class EditorUndoHistory(
    private val limit: Int = 50,
) {
    enum class Field { TITLE, CONTENT }

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    var canUndo by mutableStateOf(false)
        private set

    var canRedo by mutableStateOf(false)
        private set

    private var lastEditAt = 0L
    private var lastField: Field? = null

    fun recordBeforeChange(
        field: Field,
        current: EditorSnapshot,
        forceNewStep: Boolean = false,
        now: Long = SystemClock.elapsedRealtime(),
    ) {
        val startsNewStep = forceNewStep || field != lastField || now - lastEditAt > COALESCE_WINDOW_MS
        if (startsNewStep) {
            undoStack.addLast(current)
            if (undoStack.size > limit) undoStack.removeFirst()
            redoStack.clear()
            lastField = field
        }
        lastEditAt = now
        refresh()
    }

    fun undo(current: EditorSnapshot): EditorSnapshot? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        lastField = null
        refresh()
        return previous
    }

    fun redo(current: EditorSnapshot): EditorSnapshot? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        lastField = null
        refresh()
        return next
    }

    private fun refresh() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    companion object {
        const val COALESCE_WINDOW_MS = 700L
    }
}
