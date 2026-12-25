package com.locknote.app.data

import org.json.JSONObject

enum class NotePriority(val level: Int, val label: String) {
    NORMAL(0, "Thường"),
    HIGH(1, "Quan trọng"),
    URGENT(2, "Gấp");

    companion object {
        fun fromLevel(level: Int): NotePriority {
            return entries.firstOrNull { it.level == level } ?: NORMAL
        }
    }
}

data class NoteItem(
    val id: String,
    val title: String,
    val content: String = "",
    val isDone: Boolean = false,
    val isPinned: Boolean = true,
    val priority: NotePriority = NotePriority.NORMAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("content", content)
        put("isDone", isDone)
        put("isPinned", isPinned)
        put("priority", priority.level)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject): NoteItem {
            return NoteItem(
                id = obj.getString("id"),
                title = obj.getString("title"),
                content = obj.optString("content", ""),
                isDone = obj.optBoolean("isDone", false),
                isPinned = obj.optBoolean("isPinned", true),
                priority = NotePriority.fromLevel(obj.optInt("priority", 0)),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }
    }
}

object NoteSorter {
    fun sortNotes(notes: List<NoteItem>): List<NoteItem> {
        return notes.sortedWith(
            compareBy<NoteItem> { it.isDone }
                .thenByDescending { it.isPinned }
                .thenByDescending { it.priority.level }
                .thenByDescending { it.updatedAt }
        )
    }

    fun filterForNotification(
        notes: List<NoteItem>,
        showDoneInNotification: Boolean
    ): List<NoteItem> {
        return notes
            .filter { it.isPinned && (showDoneInNotification || !it.isDone) }
            .sortedWith(
                compareBy<NoteItem> { it.isDone }
                    .thenByDescending { it.priority.level }
                    .thenByDescending { it.updatedAt }
            )
    }
}
