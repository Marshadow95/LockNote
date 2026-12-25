package com.locknote.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.locknote.app.LockNoteApp
import com.locknote.app.data.NotePriority
import com.locknote.app.data.NoteSorter

class NoteActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as LockNoteApp
        val repository = app.repository

        when (action) {
            ACTION_TOGGLE_DONE -> {
                val noteId = intent.getStringExtra(EXTRA_NOTE_ID) ?: return
                repository.toggleDone(noteId)
            }

            ACTION_UNPIN -> {
                val noteId = intent.getStringExtra(EXTRA_NOTE_ID) ?: return
                repository.unpinNote(noteId)
            }

            ACTION_QUICK_ADD -> {
                val remoteInput = RemoteInput.getResultsFromIntent(intent)
                val text = remoteInput
                    ?.getCharSequence(LockNoteNotifier.QUICK_ADD_REMOTE_INPUT_KEY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    repository.addNote(
                        title = text,
                        content = "",
                        isPinned = true,
                        priority = NotePriority.NORMAL
                    )
                    repository.updateSettings { it.copy(currentPage = 0) }
                }
            }

            ACTION_PAGE_PREV -> {
                val settings = repository.getSettingsSnapshot()
                val visibleCount = NoteSorter.filterForNotification(
                    repository.getNotesSnapshot(),
                    settings.showDoneInNotification
                ).size
                val totalPages = LockNoteNotifier.getTotalPages(visibleCount)
                val prev = if (settings.currentPage <= 0) totalPages - 1 else settings.currentPage - 1
                repository.updateSettings { it.copy(currentPage = prev) }
            }

            ACTION_PAGE_NEXT -> {
                val settings = repository.getSettingsSnapshot()
                val visibleCount = NoteSorter.filterForNotification(
                    repository.getNotesSnapshot(),
                    settings.showDoneInNotification
                ).size
                val totalPages = LockNoteNotifier.getTotalPages(visibleCount)
                val next = if (settings.currentPage + 1 >= totalPages) 0 else settings.currentPage + 1
                repository.updateSettings { it.copy(currentPage = next) }
            }

            ACTION_TOGGLE_SHOW_DONE -> {
                repository.updateSettings {
                    it.copy(
                        showDoneInNotification = !it.showDoneInNotification,
                        currentPage = 0
                    )
                }
            }

            ACTION_REFRESH -> {
                // Fall through to syncNotifications
            }
        }

        LockNoteNotifier.syncNotifications(context, repository)
    }

    companion object {
        const val ACTION_TOGGLE_DONE = "com.locknote.app.ACTION_TOGGLE_DONE"
        const val ACTION_UNPIN = "com.locknote.app.ACTION_UNPIN"
        const val ACTION_QUICK_ADD = "com.locknote.app.ACTION_QUICK_ADD"
        const val ACTION_PAGE_PREV = "com.locknote.app.ACTION_PAGE_PREV"
        const val ACTION_PAGE_NEXT = "com.locknote.app.ACTION_PAGE_NEXT"
        const val ACTION_TOGGLE_SHOW_DONE = "com.locknote.app.ACTION_TOGGLE_SHOW_DONE"
        const val ACTION_REFRESH = "com.locknote.app.ACTION_REFRESH"
        const val EXTRA_NOTE_ID = "extra_note_id"
    }
}
