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

package com.opennotes.notes.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportTextNoteTest {
    @Test
    fun `file name without extension becomes the title`() {
        assertEquals("My Note", noteTitleFromFileName("My Note.md"))
        assertEquals("notes.final", noteTitleFromFileName("notes.final.txt"))
    }

    @Test
    fun `missing or blank file name falls back to content`() {
        assertNull(noteTitleFromFileName(null))
        assertNull(noteTitleFromFileName("   "))
        assertNull(noteTitleFromFileName(".hidden"))
    }

    @Test
    fun `first heading becomes the title when there is no file name`() {
        assertEquals("Heading", noteTitleFromContent("# Heading\nbody"))
        assertEquals("First line", noteTitleFromContent("\n\n  First line  \nsecond"))
    }

    @Test
    fun `blank content has no fallback title`() {
        assertEquals(FALLBACK_IMPORTED_TITLE, noteTitleFromContent(" \n\t"))
    }

    @Test
    fun `draft prefers the file name over the content`() {
        val draft = textNoteDraft("# Heading\nbody", "File.md", hintIsFileName = true)

        assertEquals("File", draft?.title)
        assertEquals("# Heading\nbody", draft?.content)
    }

    @Test
    fun `draft prefers a shared subject over the first line`() {
        val draft = textNoteDraft("body", "Subject", hintIsFileName = false)

        assertEquals("Subject", draft?.title)
    }

    @Test
    fun `a shared subject is not treated as a file name`() {
        val draft = textNoteDraft("body", "v1.2 release", hintIsFileName = false)

        assertEquals("v1.2 release", draft?.title)
    }

    @Test
    fun `blank shared subject falls back to the first line`() {
        val draft = textNoteDraft("First line\nbody", "   ", hintIsFileName = false)

        assertEquals("First line", draft?.title)
    }

    @Test
    fun `draft keeps markdown content verbatim and removes a BOM`() {
        val draft = textNoteDraft("\uFEFF# Heading\n- [ ] task", "todo.md", hintIsFileName = true)

        assertEquals("todo", draft?.title)
        assertEquals("# Heading\n- [ ] task", draft?.content)
    }

    @Test
    fun `blank content produces no draft`() {
        assertNull(textNoteDraft("  \n", "name.txt", hintIsFileName = true))
        assertNull(textNoteDraft("", null, hintIsFileName = false))
    }

    @Test
    fun `titles are capped`() {
        val longName = "a".repeat(200)
        val longLine = "b".repeat(200)

        assertEquals(MAX_IMPORTED_TITLE_LENGTH, noteTitleFromFileName("$longName.txt")?.length)
        assertEquals(MAX_IMPORTED_TITLE_LENGTH, noteTitleFromContent(longLine).length)
        assertEquals(MAX_IMPORTED_TITLE_LENGTH, textNoteDraft(longLine, "c".repeat(200), false)?.title?.length)
    }
}
