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

data class NoteUseCases(
    val addNote: AddNote,
    val updateNote: UpdateNote,
    val getNote: GetNote,
    val getNotes: GetNotes,
    val getTrashNotes: GetTrashNotes,
    val searchNotes: SearchNotesUseCase,
    val setPinned: SetPinned,
    val updateReminder: UpdateReminder,
    val moveNotesToTrash: MoveNotesToTrash,
    val restoreNotes: RestoreNotes,
    val deleteNotesPermanently: DeleteNotesPermanently,
    val emptyTrash: EmptyTrash,
    val importNotes: ImportUseCases,
    val importTextNote: ImportTextNote,
    val exportNotes: ExportUseCases,
)
