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

package com.opennotes.notes.presentation.addEditNote.components

import androidx.compose.ui.text.TextRange

/**
 * Returns the paragraph around [offset], where a paragraph is the run of text between
 * newlines. An offset that sits exactly on a newline or on a blank line selects the
 * closest non-empty paragraph before it.
 */
internal fun paragraphSelectionAt(
    text: String,
    offset: Int,
): TextRange {
    if (text.isEmpty()) return TextRange.Zero

    val safeOffset = offset.coerceIn(0, text.length)
    val start =
        if (safeOffset == 0) {
            0
        } else {
            text.lastIndexOf('\n', safeOffset - 1) + 1
        }
    val end = text.indexOf('\n', safeOffset).let { if (it == -1) text.length else it }

    if (start < end) return TextRange(start, end)

    // Offset lands on a newline or a blank line: find the closest non-empty paragraph
    // before it, skipping any number of blank lines.
    var previousEnd = start - 1
    while (previousEnd >= 0) {
        val previousStart =
            if (previousEnd == 0) {
                0
            } else {
                text.lastIndexOf('\n', previousEnd - 1) + 1
            }
        if (previousStart < previousEnd) {
            return TextRange(previousStart, previousEnd)
        }
        if (previousStart == 0) break
        previousEnd = previousStart - 1
    }

    return TextRange(start, start)
}
