package com.opennotes.notes.data.repository

import com.opennotes.notes.domain.model.Note
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonHandlerTest {
    private val jsonHandler = KotlinxJsonHandler()

    @Test
    fun serializeNotes_keepsBackupFormatCompatible() {
        val note =
            Note(
                title = "Title",
                content = "Content",
                createdAt = 10L,
                updatedAt = 20L,
                color = 1,
                id = 3,
                deletedAt = 123L,
            )

        val json = jsonHandler.serializeNotes(listOf(note))

        assertTrue(json.contains("\"title\":\"Title\""))
        assertTrue(json.contains("\"id\":3"))
        assertFalse(json.contains("deletedAt"))
    }
}
