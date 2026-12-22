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

package com.opennotes.notes.presentation.addEditNote.components.markdown

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** A raw markdown checkbox token (`[ ]` or `[x]`) at the start of a line. */
internal data class ChecklistMarker(
    /** Absolute range of the three character token, brackets included. */
    val tokenRange: IntRange,
    val checked: Boolean,
)

private val checklistLine = Regex("^([-*]\\s*)?\\[([ xX])](?: .*)?$")
private val checklistEntry = Regex("^([-*]\\s*)?\\[([ xX])](?: (.*))?$")

/**
 * Finds all checkbox tokens that the markdown renderer would display as a checkbox.
 * Lines inside fenced code blocks are ignored, matching [CodeBlockProcessor].
 */
internal fun findChecklistMarkers(text: CharSequence): List<ChecklistMarker> {
    if (text.isEmpty()) return emptyList()

    val markers = mutableListOf<ChecklistMarker>()
    var lineStart = 0
    var inCodeBlock = false

    while (lineStart <= text.length) {
        val lineEnd = text.indexOf('\n', lineStart).let { if (it == -1) text.length else it }
        val line = text.subSequence(lineStart, lineEnd)

        when {
            inCodeBlock -> {
                if (line == "```") inCodeBlock = false
            }

            line.startsWith("```") -> {
                inCodeBlock = true
            }

            else -> {
                val match = checklistLine.matchEntire(line)
                if (match != null) {
                    val stateIndex = lineStart + match.groups[2]!!.range.first
                    markers +=
                        ChecklistMarker(
                            tokenRange = (stateIndex - 1)..(stateIndex + 1),
                            checked = match.groupValues[2].equals("x", ignoreCase = true),
                        )
                }
            }
        }

        if (lineEnd == text.length) break
        lineStart = lineEnd + 1
    }

    return markers
}

/** Returns the checkbox token the cursor is currently sitting on, if any. */
internal fun findChecklistMarkerAt(
    text: CharSequence,
    selection: TextRange,
): ChecklistMarker? {
    if (!selection.collapsed) return null
    return findChecklistMarkers(text).firstOrNull { selection.start in it.tokenRange }
}

/** Toggles the given checkbox between checked and unchecked. */
internal fun toggleChecklistMarker(
    value: TextFieldValue,
    marker: ChecklistMarker,
): TextFieldValue {
    val replacement = if (marker.checked) ' ' else 'x'
    val text = value.text.toCharArray()
    text[marker.tokenRange.first + 1] = replacement
    return value.copy(text = String(text), composition = null)
}

/** Returns true when the line starting at [lineStart] sits inside a fenced code block. */
private fun isInsideFencedCode(
    text: String,
    lineStart: Int,
): Boolean {
    var inCodeBlock = false
    var start = 0
    while (start < lineStart) {
        val end = text.indexOf('\n', start).let { if (it == -1) text.length else it }
        val line = text.subSequence(start, end)
        if (inCodeBlock) {
            if (line == "```") inCodeBlock = false
        } else if (line.startsWith("```")) {
            inCodeBlock = true
        }
        if (end >= lineStart) break
        start = end + 1
    }
    return inCodeBlock
}

/**
 * Applies checklist continuation when Enter inserts a newline.
 *
 * A line with text grows a new unchecked item, preserving the bullet prefix. A line without
 * text loses its checkbox so the checklist can be exited. Any other edit is returned unchanged.
 */
internal fun continueChecklistOnEnter(
    previous: TextFieldValue,
    current: TextFieldValue,
): TextFieldValue {
    if (!current.selection.collapsed || current.composition != null) return current

    val caret = current.selection.start
    if (caret == 0 || current.text[caret - 1] != '\n') return current
    if (current.text.removeRange(caret - 1, caret) != previous.text) return current

    val lineEnd = caret - 1
    val lineStart = if (lineEnd == 0) 0 else current.text.lastIndexOf('\n', lineEnd - 1) + 1
    if (isInsideFencedCode(current.text, lineStart)) return current
    val line = current.text.substring(lineStart, lineEnd)
    val entry = checklistEntry.matchEntire(line) ?: return current

    val taskText = entry.groupValues[3]
    return if (taskText.isNotBlank()) {
        val prefix = entry.groupValues[1] + "[ ] "
        current.copy(
            text = current.text.substring(0, caret) + prefix + current.text.substring(caret),
            selection = TextRange(caret + prefix.length),
            composition = null,
        )
    } else {
        current.copy(
            text = current.text.removeRange(lineStart, lineEnd),
            selection = TextRange(lineStart),
            composition = null,
        )
    }
}
