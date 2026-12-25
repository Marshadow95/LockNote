package com.locknote.app

import android.app.Application
import com.locknote.app.data.NoteRepository
import com.locknote.app.notification.LockNoteNotifier

class LockNoteApp : Application() {

    lateinit var repository: NoteRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = NoteRepository(this)
        LockNoteNotifier.ensureChannel(this)
    }
}
