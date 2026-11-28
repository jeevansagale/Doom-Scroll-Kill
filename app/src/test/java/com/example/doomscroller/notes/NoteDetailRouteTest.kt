package com.example.doomscroller.notes

import com.example.doomscroller.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteDetailRouteTest {

    @Test
    fun `canonical note id creates a direct detail route`() {
        val id = "b2f60bc0-97ef-4a21-8a08-21c88fa318c6"
        assertEquals("note_detail/$id", Screen.NoteDetail.createRoute(id))
    }

    @Test
    fun `invalid note id cannot be used to construct a detail route`() {
        var rejected = false
        try {
            Screen.NoteDetail.createRoute("../../shared_prefs")
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Path-like note ID should be rejected", rejected)
    }
}
