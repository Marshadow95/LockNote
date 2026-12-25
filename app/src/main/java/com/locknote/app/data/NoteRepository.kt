package com.locknote.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.UUID

class NoteRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()

    private val _notes = MutableStateFlow<List<NoteItem>>(emptyList())
    val notes: StateFlow<List<NoteItem>> = _notes.asStateFlow()

    private val _settings = MutableStateFlow(NoteSettings())
    val settings: StateFlow<NoteSettings> = _settings.asStateFlow()

    init {
        synchronized(lock) {
            seedIfFirstRun()
            _notes.value = loadNotesLocked()
            _settings.value = loadSettingsLocked()
        }
    }

    fun getNotesSnapshot(): List<NoteItem> = synchronized(lock) {
        loadNotesLocked()
    }

    fun getSettingsSnapshot(): NoteSettings = synchronized(lock) {
        loadSettingsLocked()
    }

    fun addNote(
        title: String,
        content: String = "",
        isPinned: Boolean = true,
        priority: NotePriority = NotePriority.NORMAL
    ): NoteItem? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return null

        val now = System.currentTimeMillis()
        val item = NoteItem(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            content = content.trim(),
            isDone = false,
            isPinned = isPinned,
            priority = priority,
            createdAt = now,
            updatedAt = now
        )
        synchronized(lock) {
            val updated = listOf(item) + loadNotesLocked()
            saveNotesLocked(updated)
            _notes.value = NoteSorter.sortNotes(updated)
        }
        return item
    }

    fun updateNote(
        id: String,
        title: String,
        content: String,
        isPinned: Boolean,
        priority: NotePriority
    ): NoteItem? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return null

        synchronized(lock) {
            var updatedItem: NoteItem? = null
            val list = loadNotesLocked().map { item ->
                if (item.id == id) {
                    val changed = item.copy(
                        title = cleanTitle,
                        content = content.trim(),
                        isPinned = isPinned,
                        priority = priority,
                        updatedAt = System.currentTimeMillis()
                    )
                    updatedItem = changed
                    changed
                } else {
                    item
                }
            }
            if (updatedItem != null) {
                saveNotesLocked(list)
                _notes.value = NoteSorter.sortNotes(list)
            }
            return updatedItem
        }
    }

    fun toggleDone(id: String): NoteItem? {
        synchronized(lock) {
            val currentSettings = loadSettingsLocked()
            var changedItem: NoteItem? = null
            val list = loadNotesLocked().map { item ->
                if (item.id == id) {
                    val nowDone = !item.isDone
                    val newPinned = if (nowDone && currentSettings.autoUnpinWhenDone) {
                        false
                    } else {
                        item.isPinned
                    }
                    val updated = item.copy(
                        isDone = nowDone,
                        isPinned = newPinned,
                        updatedAt = System.currentTimeMillis()
                    )
                    changedItem = updated
                    updated
                } else {
                    item
                }
            }
            if (changedItem != null) {
                saveNotesLocked(list)
                _notes.value = NoteSorter.sortNotes(list)
            }
            return changedItem
        }
    }

    fun togglePinned(id: String): NoteItem? {
        synchronized(lock) {
            var changedItem: NoteItem? = null
            val list = loadNotesLocked().map { item ->
                if (item.id == id) {
                    val updated = item.copy(
                        isPinned = !item.isPinned,
                        updatedAt = System.currentTimeMillis()
                    )
                    changedItem = updated
                    updated
                } else {
                    item
                }
            }
            if (changedItem != null) {
                saveNotesLocked(list)
                _notes.value = NoteSorter.sortNotes(list)
            }
            return changedItem
        }
    }

    fun unpinNote(id: String): Boolean {
        synchronized(lock) {
            var found = false
            val list = loadNotesLocked().map { item ->
                if (item.id == id && item.isPinned) {
                    found = true
                    item.copy(isPinned = false, updatedAt = System.currentTimeMillis())
                } else {
                    item
                }
            }
            if (found) {
                saveNotesLocked(list)
                _notes.value = NoteSorter.sortNotes(list)
            }
            return found
        }
    }

    fun deleteNote(id: String): NoteItem? {
        synchronized(lock) {
            val current = loadNotesLocked()
            val removed = current.firstOrNull { it.id == id } ?: return null
            val remaining = current.filterNot { it.id == id }
            saveNotesLocked(remaining)
            _notes.value = NoteSorter.sortNotes(remaining)
            return removed
        }
    }

    fun restoreNote(item: NoteItem) {
        synchronized(lock) {
            val current = loadNotesLocked()
            if (current.any { it.id == item.id }) return
            val updated = listOf(item) + current
            saveNotesLocked(updated)
            _notes.value = NoteSorter.sortNotes(updated)
        }
    }

    fun clearCompletedNotes(): List<NoteItem> {
        synchronized(lock) {
            val current = loadNotesLocked()
            val removed = current.filter { it.isDone }
            if (removed.isEmpty()) return emptyList()
            val remaining = current.filterNot { it.isDone }
            saveNotesLocked(remaining)
            _notes.value = NoteSorter.sortNotes(remaining)
            return removed
        }
    }

    fun updateSettings(transform: (NoteSettings) -> NoteSettings): NoteSettings {
        synchronized(lock) {
            val updated = transform(loadSettingsLocked())
            saveSettingsLocked(updated)
            _settings.value = updated
            return updated
        }
    }

    private fun seedIfFirstRun() {
        if (prefs.getBoolean(KEY_INITIALIZED, false)) return

        val now = System.currentTimeMillis()
        val samples = listOf(
            NoteItem(
                id = UUID.randomUUID().toString(),
                title = "Kéo thanh thông báo xuống để đánh tích xong",
                content = "Chạm trực tiếp vào ô vuông trong thông báo để hoàn thành mà không cần mở app.",
                isDone = false,
                isPinned = true,
                priority = NotePriority.HIGH,
                createdAt = now,
                updatedAt = now
            ),
            NoteItem(
                id = UUID.randomUUID().toString(),
                title = "Mua sữa tươi & bánh mì",
                content = "Ghé cửa hàng gần nhà trước 19h",
                isDone = false,
                isPinned = true,
                priority = NotePriority.NORMAL,
                createdAt = now - 10_000,
                updatedAt = now - 10_000
            ),
            NoteItem(
                id = UUID.randomUUID().toString(),
                title = "Kiểm tra thông báo trên màn hình khóa",
                content = "Nếu bị ẩn nội dung, vào Cài đặt máy > Màn hình khóa > Thông báo > Hiện nội dung.",
                isDone = false,
                isPinned = true,
                priority = NotePriority.URGENT,
                createdAt = now - 20_000,
                updatedAt = now - 20_000
            )
        )
        saveNotesLocked(samples)
        prefs.edit().putBoolean(KEY_INITIALIZED, true).commit()
    }

    private fun loadNotesLocked(): List<NoteItem> {
        val raw = prefs.getString(KEY_NOTES, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<NoteItem>(array.length())
            for (i in 0 until array.length()) {
                result.add(NoteItem.fromJson(array.getJSONObject(i)))
            }
            NoteSorter.sortNotes(result)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveNotesLocked(notes: List<NoteItem>) {
        val array = JSONArray()
        for (item in notes) {
            array.put(item.toJson())
        }
        // commit() ensures persistence completes immediately inside BroadcastReceiver
        prefs.edit().putString(KEY_NOTES, array.toString()).commit()
    }

    private fun loadSettingsLocked(): NoteSettings {
        return NoteSettings(
            notificationsEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, true),
            displayMode = NotificationDisplayMode.fromKey(
                prefs.getString(KEY_DISPLAY_MODE, NotificationDisplayMode.GROUPED_CHECKLIST.key)
            ),
            showOnLockScreen = prefs.getBoolean(KEY_LOCK_SCREEN, true),
            ongoing = prefs.getBoolean(KEY_ONGOING, true),
            showDoneInNotification = prefs.getBoolean(KEY_SHOW_DONE, true),
            autoUnpinWhenDone = prefs.getBoolean(KEY_AUTO_UNPIN_DONE, false),
            currentPage = prefs.getInt(KEY_CURRENT_PAGE, 0).coerceAtLeast(0)
        )
    }

    private fun saveSettingsLocked(settings: NoteSettings) {
        prefs.edit()
            .putBoolean(KEY_NOTIF_ENABLED, settings.notificationsEnabled)
            .putString(KEY_DISPLAY_MODE, settings.displayMode.key)
            .putBoolean(KEY_LOCK_SCREEN, settings.showOnLockScreen)
            .putBoolean(KEY_ONGOING, settings.ongoing)
            .putBoolean(KEY_SHOW_DONE, settings.showDoneInNotification)
            .putBoolean(KEY_AUTO_UNPIN_DONE, settings.autoUnpinWhenDone)
            .putInt(KEY_CURRENT_PAGE, settings.currentPage.coerceAtLeast(0))
            .commit()
    }

    companion object {
        private const val PREFS_NAME = "locknote_prefs"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_NOTES = "notes_json"
        private const val KEY_NOTIF_ENABLED = "notif_enabled"
        private const val KEY_DISPLAY_MODE = "notif_display_mode"
        private const val KEY_LOCK_SCREEN = "notif_lock_screen"
        private const val KEY_ONGOING = "notif_ongoing"
        private const val KEY_SHOW_DONE = "notif_show_done"
        private const val KEY_AUTO_UNPIN_DONE = "notif_auto_unpin_done"
        private const val KEY_CURRENT_PAGE = "notif_current_page"
    }
}
