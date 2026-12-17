package com.opennotes.notes.presentation.addEditNote

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.opennotes.notes.presentation.addEditNote.EditorUndoHistory.Field
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorUndoHistoryTest {
    private val history = EditorUndoHistory()

    private fun snapshot(
        title: String = "",
        content: String,
    ) = EditorSnapshot(
        title = title,
        content = TextFieldValue(text = content),
    )

    @Test
    fun `undo does nothing when no edits were recorded`() {
        assertFalse(history.canUndo)
        assertNull(history.undo(snapshot(content = "text")))
    }

    @Test
    fun `undo restores state from before the edit`() {
        val before = snapshot(content = "hello")
        history.recordBeforeChange(Field.CONTENT, before, now = 0L)

        assertTrue(history.canUndo)
        assertEquals(before, history.undo(snapshot(content = "hello!")))
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)
    }

    @Test
    fun `edits within coalescing window form a single undo step`() {
        history.recordBeforeChange(Field.CONTENT, snapshot(content = ""), now = 0L)
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "a"), now = 100L)
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "ab"), now = 200L)

        assertEquals("", history.undo(snapshot(content = "abc"))?.content?.text)
        assertFalse(history.canUndo)
    }

    @Test
    fun `typing pause starts a new undo step`() {
        history.recordBeforeChange(Field.CONTENT, snapshot(content = ""), now = 0L)
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "a"), now = 100L)
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "ab"), now = 1000L)

        assertEquals("ab", history.undo(snapshot(content = "abc"))?.content?.text)
        assertEquals("", history.undo(snapshot(content = "ab"))?.content?.text)
    }

    @Test
    fun `switching fields starts a new undo step`() {
        history.recordBeforeChange(Field.TITLE, snapshot(title = "", content = "body"), now = 0L)
        history.recordBeforeChange(Field.CONTENT, snapshot(title = "Title", content = "body"), now = 100L)

        assertEquals(
            snapshot(title = "Title", content = "body"),
            history.undo(snapshot(title = "Title", content = "body!")),
        )
        assertEquals(
            snapshot(title = "", content = "body"),
            history.undo(snapshot(title = "Title", content = "body")),
        )
    }

    @Test
    fun `forced step starts a new undo step within the coalescing window`() {
        history.recordBeforeChange(Field.CONTENT, snapshot(content = ""), now = 0L)
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "a"), now = 100L)
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "ab"), forceNewStep = true, now = 200L)

        assertEquals("ab", history.undo(snapshot(content = "abcd"))?.content?.text)
        assertEquals("", history.undo(snapshot(content = "ab"))?.content?.text)
    }

    @Test
    fun `redo restores the undone state`() {
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "before"), now = 0L)
        val current = snapshot(content = "after")

        val undone = history.undo(current)
        assertEquals("before", undone?.content?.text)

        assertEquals(current, history.redo(requireNotNull(undone)))
        assertFalse(history.canRedo)
    }

    @Test
    fun `new edit clears redo history`() {
        history.recordBeforeChange(Field.CONTENT, snapshot(content = "one"), now = 0L)
        history.undo(snapshot(content = "two"))
        assertTrue(history.canRedo)

        history.recordBeforeChange(Field.CONTENT, snapshot(content = "one"), now = 1000L)
        assertFalse(history.canRedo)
        assertNull(history.redo(snapshot(content = "one!")))
    }

    @Test
    fun `oldest steps are dropped when the limit is exceeded`() {
        val limited = EditorUndoHistory(limit = 2)
        limited.recordBeforeChange(Field.CONTENT, snapshot(content = "one"), now = 0L)
        limited.recordBeforeChange(Field.CONTENT, snapshot(content = "two"), now = 1000L)
        limited.recordBeforeChange(Field.CONTENT, snapshot(content = "three"), now = 2000L)

        assertEquals("three", limited.undo(snapshot(content = "four"))?.content?.text)
        assertEquals("two", limited.undo(snapshot(content = "three"))?.content?.text)
        assertNull(limited.undo(snapshot(content = "two")))
    }

    @Test
    fun `cursor selection is restored with the text`() {
        val selected =
            EditorSnapshot(
                title = "",
                content = TextFieldValue(text = "selected text", selection = TextRange(0, 8)),
            )
        history.recordBeforeChange(Field.CONTENT, selected, now = 0L)

        val restored = history.undo(snapshot(content = "selected text!"))
        assertEquals(TextRange(0, 8), restored?.content?.selection)
        assertEquals(selected, restored)
    }
}
