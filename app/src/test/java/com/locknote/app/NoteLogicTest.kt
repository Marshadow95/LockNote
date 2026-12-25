package com.locknote.app

import com.locknote.app.data.NoteItem
import com.locknote.app.data.NotePriority
import com.locknote.app.data.NoteSorter
import com.locknote.app.notification.LockNoteNotifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteLogicTest {

    @Test
    fun jsonRoundTripPreservesAllFields() {
        val original = NoteItem(
            id = "note-123",
            title = "Mua cà phê",
            content = "Ít đường, nhiều đá",
            isDone = true,
            isPinned = true,
            priority = NotePriority.URGENT,
            createdAt = 1000L,
            updatedAt = 2000L
        )
        val decoded = NoteItem.fromJson(original.toJson())
        assertEquals(original, decoded)
    }

    @Test
    fun sorterPlacesPendingPinnedHighPriorityFirst() {
        val notes = listOf(
            NoteItem(id = "done", title = "Done", isDone = true, isPinned = true, priority = NotePriority.URGENT, updatedAt = 999),
            NoteItem(id = "unpinned", title = "Unpinned", isDone = false, isPinned = false, priority = NotePriority.HIGH, updatedAt = 500),
            NoteItem(id = "pinned_normal", title = "Pinned Normal", isDone = false, isPinned = true, priority = NotePriority.NORMAL, updatedAt = 300),
            NoteItem(id = "pinned_urgent", title = "Pinned Urgent", isDone = false, isPinned = true, priority = NotePriority.URGENT, updatedAt = 100)
        )

        val sorted = NoteSorter.sortNotes(notes)
        assertEquals(
            listOf("pinned_urgent", "pinned_normal", "unpinned", "done"),
            sorted.map { it.id }
        )
    }

    @Test
    fun filterForNotificationRespectsPinnedAndShowDoneFlag() {
        val notes = listOf(
            NoteItem(id = "a", title = "A", isPinned = true, isDone = false, priority = NotePriority.NORMAL, updatedAt = 1),
            NoteItem(id = "b", title = "B", isPinned = true, isDone = true, priority = NotePriority.HIGH, updatedAt = 2),
            NoteItem(id = "c", title = "C", isPinned = false, isDone = false, priority = NotePriority.URGENT, updatedAt = 3)
        )

        val withDone = NoteSorter.filterForNotification(notes, showDoneInNotification = true)
        assertEquals(listOf("a", "b"), withDone.map { it.id })

        val withoutDone = NoteSorter.filterForNotification(notes, showDoneInNotification = false)
        assertEquals(listOf("a"), withoutDone.map { it.id })
        assertTrue(withoutDone.none { it.isDone })
        assertFalse(withDone.any { !it.isPinned })
    }

    @Test
    fun paginationComputesExpectedPageCount() {
        assertEquals(1, LockNoteNotifier.getTotalPages(0))
        assertEquals(1, LockNoteNotifier.getTotalPages(1))
        assertEquals(1, LockNoteNotifier.getTotalPages(5))
        assertEquals(2, LockNoteNotifier.getTotalPages(6))
        assertEquals(3, LockNoteNotifier.getTotalPages(11))
    }
}
