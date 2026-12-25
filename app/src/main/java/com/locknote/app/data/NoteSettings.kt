package com.locknote.app.data

enum class NotificationDisplayMode(val key: String, val label: String) {
    GROUPED_CHECKLIST("grouped", "Gộp 1 bảng checklist"),
    SEPARATE_CARDS("separate", "Mỗi ghi chú 1 thông báo");

    companion object {
        fun fromKey(key: String?): NotificationDisplayMode {
            return entries.firstOrNull { it.key == key } ?: GROUPED_CHECKLIST
        }
    }
}

data class NoteSettings(
    val notificationsEnabled: Boolean = true,
    val displayMode: NotificationDisplayMode = NotificationDisplayMode.GROUPED_CHECKLIST,
    val showOnLockScreen: Boolean = true,
    val ongoing: Boolean = true,
    val showDoneInNotification: Boolean = true,
    val autoUnpinWhenDone: Boolean = false,
    val currentPage: Int = 0
)
