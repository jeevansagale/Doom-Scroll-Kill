package com.example.doomscroller.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteNotificationActionTest {

    @Test
    fun `known action strings are parsed and unknown values are rejected`() {
        assertEquals(
            NoteNotificationAction.MARK_REVIEWED,
            NoteNotificationActionPolicy.parse(NoteNotificationAction.MARK_REVIEWED.action)
        )
        assertEquals(
            NoteNotificationAction.SNOOZE_1H,
            NoteNotificationActionPolicy.parse(NoteNotificationAction.SNOOZE_1H.action)
        )
        assertNull(NoteNotificationActionPolicy.parse("com.example.external.ACTION"))
        assertNull(NoteNotificationActionPolicy.parse(null))
    }

    @Test
    fun `only canonical UUID note identifiers are accepted`() {
        assertTrue(NoteNotificationActionPolicy.isValidNoteId("b2f60bc0-97ef-4a21-8a08-21c88fa318c6"))
        assertFalse(NoteNotificationActionPolicy.isValidNoteId(null))
        assertFalse(NoteNotificationActionPolicy.isValidNoteId(""))
        assertFalse(NoteNotificationActionPolicy.isValidNoteId("../../shared_prefs"))
        assertFalse(NoteNotificationActionPolicy.isValidNoteId("1-1-1-1-1"))
    }

    @Test
    fun `deleted and reviewed notes are not actionable`() {
        assertTrue(NoteNotificationActionPolicy.isActionableNote(noteExists = true, isReviewed = false))
        assertFalse(NoteNotificationActionPolicy.isActionableNote(noteExists = false, isReviewed = false))
        assertFalse(NoteNotificationActionPolicy.isActionableNote(noteExists = true, isReviewed = true))
        assertFalse(NoteNotificationActionPolicy.isActionableNote(noteExists = false, isReviewed = true))
    }

    @Test
    fun `snooze action schedules one hour ahead and mark reviewed has no new reminder time`() {
        val now = 1_000_000L
        assertEquals(
            now + 60 * 60 * 1000L,
            NoteNotificationActionPolicy.nextReminderTime(NoteNotificationAction.SNOOZE_1H, now)
        )
        assertNull(NoteNotificationActionPolicy.nextReminderTime(NoteNotificationAction.MARK_REVIEWED, now))
    }

    @Test
    fun `snooze duration is fixed and not supplied by notification intent`() {
        assertEquals(60 * 60 * 1000L, NoteNotificationActionPolicy.SNOOZE_DURATION_MILLIS)
    }

    @Test
    fun `one due note stays standalone and two or more are grouped`() {
        assertFalse(NoteNotificationGroupPolicy.shouldShowSummary(0))
        assertFalse(NoteNotificationGroupPolicy.shouldShowSummary(1))
        assertTrue(NoteNotificationGroupPolicy.shouldShowSummary(2))
        assertTrue(NoteNotificationGroupPolicy.shouldShowSummary(5))
    }
}
