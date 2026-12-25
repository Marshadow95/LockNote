package com.locknote.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.locknote.app.LockNoteApp
import com.locknote.app.notification.LockNoteNotifier
import com.locknote.app.ui.theme.LockNoteTheme

class MainActivity : ComponentActivity() {

    private val repository by lazy { (application as LockNoteApp).repository }
    private var hasNotifPermission by mutableStateOf(true)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || LockNoteNotifier.hasNotificationPermission(this)
        LockNoteNotifier.syncNotifications(this, repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        hasNotifPermission = LockNoteNotifier.hasNotificationPermission(this)
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            LockNoteNotifier.syncNotifications(this, repository)
        }

        setContent {
            LockNoteTheme {
                val notes by repository.notes.collectAsStateWithLifecycle()
                val settings by repository.settings.collectAsStateWithLifecycle()

                LaunchedEffect(notes, settings, hasNotifPermission) {
                    LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                }

                MainScreen(
                    notes = notes,
                    settings = settings,
                    hasNotificationPermission = hasNotifPermission,
                    onRequestPermission = { requestOrOpenNotificationPermission() },
                    onOpenSystemNotifSettings = { openAppNotificationSettings() },
                    onAddNote = { title, content, isPinned, priority ->
                        repository.addNote(title, content, isPinned, priority)
                        repository.updateSettings { it.copy(currentPage = 0) }
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                    },
                    onUpdateNote = { id, title, content, isPinned, priority ->
                        repository.updateNote(id, title, content, isPinned, priority)
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                    },
                    onToggleDone = { id ->
                        repository.toggleDone(id)
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                    },
                    onTogglePinned = { id ->
                        repository.togglePinned(id)
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                    },
                    onDeleteNote = { id ->
                        val removed = repository.deleteNote(id)
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                        removed
                    },
                    onRestoreNote = { item ->
                        repository.restoreNote(item)
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                    },
                    onClearCompleted = {
                        val removed = repository.clearCompletedNotes()
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                        removed
                    },
                    onUpdateSettings = { transform ->
                        repository.updateSettings(transform)
                        LockNoteNotifier.syncNotifications(this@MainActivity, repository)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasNotifPermission = LockNoteNotifier.hasNotificationPermission(this)
        LockNoteNotifier.syncNotifications(this, repository)
    }

    private fun requestOrOpenNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            // Try runtime dialog first; users who permanently denied can tap settings button
            openAppNotificationSettings()
        } else {
            openAppNotificationSettings()
        }
    }

    private fun openAppNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
            }
        }
        startActivity(intent)
    }
}
