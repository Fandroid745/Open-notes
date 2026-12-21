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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Draws checklist tokens as checkbox glyphs while editing.
 *
 * The replacement is exactly as wide as the raw token so the identity offset mapping stays
 * valid; the IME and every existing cursor or selection position keep working untouched.
 */
internal class ChecklistVisualTransformation(
    private val uncheckedColor: Color,
    private val checkedColor: Color = Color(0xFF1565C0),
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val markers = findChecklistMarkers(source)
        if (markers.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val transformed = AnnotatedString.Builder()
        var cursor = 0

        for (marker in markers) {
            transformed.append(source.substring(cursor, marker.tokenRange.first))
            val glyph = if (marker.checked) CHECKED_GLYPH else UNCHECKED_GLYPH
            val glyphStart = transformed.length
            transformed.append(glyph)
            transformed.addStyle(
                SpanStyle(color = if (marker.checked) checkedColor else uncheckedColor),
                glyphStart,
                glyphStart + glyph.length,
            )
            cursor = marker.tokenRange.last + 1
        }
        transformed.append(source.substring(cursor))

        return TransformedText(transformed.toAnnotatedString(), OffsetMapping.Identity)
    }

    private companion object {
        // Glyph + text presentation selector + padding space keeps the token three characters wide.
        const val UNCHECKED_GLYPH = "\u2610\uFE0E "
        const val CHECKED_GLYPH = "\u2611\uFE0E "
    }
}
