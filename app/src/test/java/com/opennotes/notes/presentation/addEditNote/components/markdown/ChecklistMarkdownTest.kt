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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistMarkdownTest {
    @Test
    fun `finds markers with and without a bullet`() {
        val text = "[ ] first\n- [x] second\n* [X] third"

        val markers = findChecklistMarkers(text)

        assertEquals(3, markers.size)
        assertEquals(false, markers[0].checked)
        assertEquals(true, markers[1].checked)
        assertEquals(true, markers[2].checked)
        assertEquals(0..2, markers[0].tokenRange)
        assertEquals(12..14, markers[1].tokenRange)
        assertEquals(25..27, markers[2].tokenRange)
    }

    @Test
    fun `reports checked state`() {
        val checked = findChecklistMarkers("[x] done").single()
        val upperCase = findChecklistMarkers("[X] done").single()
        val unchecked = findChecklistMarkers("[ ] todo").single()

        assertTrue(checked.checked)
        assertTrue(upperCase.checked)
        assertTrue(!unchecked.checked)
    }

    @Test
    fun `ignores inline and malformed tokens`() {
        val text = "some [ ] inline\n[ ]missing-space\n[ ]"

        assertEquals(1, findChecklistMarkers(text).size)
    }

    @Test
    fun `ignores checkbox-like lines inside code fences`() {
        val text = "```\n[ ] code\n```\n[ ] task"

        val markers = findChecklistMarkers(text)

        assertEquals(1, markers.size)
        assertEquals(17..19, markers.single().tokenRange)
    }

    @Test
    fun `locates the marker under a collapsed cursor`() {
        val text = "before\n[ ] task"
        val collapsed = TextRange(8)
        val selection = TextRange(7, 15)

        assertEquals(7..9, findChecklistMarkerAt(text, collapsed)?.tokenRange)
        assertNull(findChecklistMarkerAt(text, selection))
    }

    @Test
    fun `toggles a marker without changing the length`() {
        val value = TextFieldValue(text = "[ ] task", selection = TextRange(1))
        val marker = findChecklistMarkers(value.text).single()

        val uncheckedToChecked = toggleChecklistMarker(value, marker)
        val checkedMarker = findChecklistMarkers(uncheckedToChecked.text).single()
        val checkedToUnchecked = toggleChecklistMarker(uncheckedToChecked, checkedMarker)

        assertEquals("[x] task", uncheckedToChecked.text)
        assertEquals(value.text.length, uncheckedToChecked.text.length)
        assertEquals(TextRange(1), uncheckedToChecked.selection)
        assertEquals("[ ] task", checkedToUnchecked.text)
    }

    @Test
    fun `enter on a task adds an unchecked item`() {
        val previous = TextFieldValue("[ ] task", TextRange(8))
        val current = TextFieldValue("[ ] task\n", TextRange(9))

        val result = continueChecklistOnEnter(previous, current)

        assertEquals("[ ] task\n[ ] ", result.text)
        assertEquals(TextRange(13), result.selection)
    }

    @Test
    fun `enter on a checked task creates an unchecked item`() {
        val previous = TextFieldValue("- [x] done", TextRange(10))
        val current = TextFieldValue("- [x] done\n", TextRange(11))

        val result = continueChecklistOnEnter(previous, current)

        assertEquals("- [x] done\n- [ ] ", result.text)
        assertEquals(TextRange(17), result.selection)
    }

    @Test
    fun `enter on an empty item removes the checkbox`() {
        val previous = TextFieldValue("before\n[ ] ", TextRange(11))
        val current = TextFieldValue("before\n[ ] \n", TextRange(12))

        val result = continueChecklistOnEnter(previous, current)

        assertEquals("before\n\n", result.text)
        assertEquals(TextRange(7), result.selection)
    }

    @Test
    fun `enter on a closed checklist keeps the text after the caret`() {
        val previous = TextFieldValue("[ ] hello", TextRange(4))
        val current = TextFieldValue("[ ] \nhello", TextRange(5))

        val result = continueChecklistOnEnter(previous, current)

        assertEquals("\nhello", result.text)
        assertEquals(TextRange(0), result.selection)
    }

    @Test
    fun `enter outside a checklist is untouched`() {
        val previous = TextFieldValue("plain text", TextRange(10))
        val current = TextFieldValue("plain text\n", TextRange(11))

        assertEquals(current, continueChecklistOnEnter(previous, current))
    }

    @Test
    fun `pasted newlines are not treated as checklist continuation`() {
        val previous = TextFieldValue("[ ] task", TextRange(8))
        val current = TextFieldValue("[ ] task\nmore\n", TextRange(14))

        assertEquals(current, continueChecklistOnEnter(previous, current))
    }

    @Test
    fun `enter during composition is untouched`() {
        val previous = TextFieldValue("[ ] task", TextRange(8))
        val current = TextFieldValue("[ ] task\n", TextRange(9), composition = TextRange(0, 4))

        assertEquals(current, continueChecklistOnEnter(previous, current))
    }

    @Test
    fun `visual transformation swaps tokens for glyphs without changing length`() {
        val transformation = ChecklistVisualTransformation(uncheckedColor = Color.Black)
        val source = AnnotatedString("[ ] first\n[x] second")

        val transformed = transformation.filter(source)

        assertEquals("\u2610\uFE0E  first\n\u2611\uFE0E  second", transformed.text.text)
        assertEquals(source.length, transformed.text.length)
        assertEquals(5, transformed.offsetMapping.originalToTransformed(5))
        assertEquals(5, transformed.offsetMapping.transformedToOriginal(5))
    }

    @Test
    fun `visual transformation ignores code fences`() {
        val transformation = ChecklistVisualTransformation(uncheckedColor = Color.Black)
        val source = AnnotatedString("```\n[ ] code\n```")

        val transformed = transformation.filter(source)

        assertEquals(source.text, transformed.text.text)
    }
}
