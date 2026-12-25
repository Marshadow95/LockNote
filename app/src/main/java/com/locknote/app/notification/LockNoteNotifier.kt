package com.locknote.app.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.locknote.app.R
import com.locknote.app.data.NoteItem
import com.locknote.app.data.NotePriority
import com.locknote.app.data.NoteRepository
import com.locknote.app.data.NoteSettings
import com.locknote.app.data.NoteSorter
import com.locknote.app.data.NotificationDisplayMode
import com.locknote.app.ui.MainActivity

object LockNoteNotifier {

    const val CHANNEL_ID = "locknote_pinned_channel"
    const val GROUP_KEY = "com.locknote.app.PINNED_NOTES"
    const val GROUPED_NOTIFICATION_ID = 1001
    const val QUICK_ADD_REMOTE_INPUT_KEY = "key_quick_add_text"

    private const val SEPARATE_IDS_PREFS = "locknote_notif_state"
    private const val KEY_ACTIVE_SEPARATE_IDS = "active_separate_ids"
    private const val PAGE_SIZE = 5

    private val ROW_IDS = intArrayOf(
        R.id.row_0, R.id.row_1, R.id.row_2, R.id.row_3, R.id.row_4
    )
    private val ROW_CHECK_IDS = intArrayOf(
        R.id.row_0_check, R.id.row_1_check, R.id.row_2_check, R.id.row_3_check, R.id.row_4_check
    )
    private val ROW_DOT_IDS = intArrayOf(
        R.id.row_0_dot, R.id.row_1_dot, R.id.row_2_dot, R.id.row_3_dot, R.id.row_4_dot
    )
    private val ROW_TEXT_IDS = intArrayOf(
        R.id.row_0_text, R.id.row_1_text, R.id.row_2_text, R.id.row_3_text, R.id.row_4_text
    )
    private val ROW_HINT_IDS = intArrayOf(
        R.id.row_0_hint, R.id.row_1_hint, R.id.row_2_hint, R.id.row_3_hint, R.id.row_4_hint
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setShowBadge(true)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun syncNotifications(context: Context, repository: NoteRepository) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val settings = repository.getSettingsSnapshot()

        if (!settings.notificationsEnabled || !hasNotificationPermission(context)) {
            cancelAll(context, manager)
            return
        }

        val allNotes = repository.getNotesSnapshot()
        val pinnedNotes = allNotes.filter { it.isPinned }
        val visibleNotes = NoteSorter.filterForNotification(
            notes = allNotes,
            showDoneInNotification = settings.showDoneInNotification
        )

        if (pinnedNotes.isEmpty()) {
            cancelAll(context, manager)
            return
        }

        when (settings.displayMode) {
            NotificationDisplayMode.GROUPED_CHECKLIST -> {
                cancelSeparateNotifications(context, manager)
                postGroupedChecklist(
                    context = context,
                    manager = manager,
                    repository = repository,
                    settings = settings,
                    pinnedNotes = pinnedNotes,
                    visibleNotes = visibleNotes
                )
            }

            NotificationDisplayMode.SEPARATE_CARDS -> {
                manager.cancel(GROUPED_NOTIFICATION_ID)
                postSeparateCards(
                    context = context,
                    manager = manager,
                    settings = settings,
                    visibleNotes = visibleNotes
                )
            }
        }
    }

    fun getTotalPages(visibleCount: Int): Int {
        if (visibleCount <= 0) return 1
        return ((visibleCount - 1) / PAGE_SIZE) + 1
    }

    private fun postGroupedChecklist(
        context: Context,
        manager: NotificationManagerCompat,
        repository: NoteRepository,
        settings: NoteSettings,
        pinnedNotes: List<NoteItem>,
        visibleNotes: List<NoteItem>
    ) {
        val totalPinned = pinnedNotes.size
        val donePinned = pinnedNotes.count { it.isDone }
        val remainingPinned = totalPinned - donePinned
        val totalPages = getTotalPages(visibleNotes.size)
        val safePage = settings.currentPage.coerceIn(0, totalPages - 1)
        if (safePage != settings.currentPage) {
            repository.updateSettings { it.copy(currentPage = safePage) }
        }

        val start = safePage * PAGE_SIZE
        val pageItems = visibleNotes.drop(start).take(PAGE_SIZE)

        val collapsed = RemoteViews(context.packageName, R.layout.notif_checklist_collapsed)
        val titleText = if (remainingPinned == 0) {
            "Tất cả đã hoàn thành"
        } else {
            "Còn $remainingPinned việc cần làm"
        }
        collapsed.setTextViewText(R.id.collapsed_title, titleText)
        collapsed.setTextViewText(R.id.collapsed_badge, "$donePinned/$totalPinned")

        val previewText = when {
            remainingPinned == 0 -> "Chạm để mở app hoặc thêm việc mới"
            pageItems.isEmpty() -> "Đang ẩn các mục đã xong"
            else -> {
                val firstPending = visibleNotes.firstOrNull { !it.isDone } ?: pageItems.first()
                val moreCount = (remainingPinned - 1).coerceAtLeast(0)
                if (moreCount > 0) {
                    "• ${firstPending.title}  (+$moreCount khác)"
                } else {
                    "• ${firstPending.title}"
                }
            }
        }
        collapsed.setTextViewText(R.id.collapsed_preview, previewText)

        val expanded = RemoteViews(context.packageName, R.layout.notif_checklist_expanded)
        expanded.setTextViewText(
            R.id.expanded_title,
            "Ghi chú ghim • $donePinned/$totalPinned xong"
        )
        val progressPercent = if (totalPinned > 0) (donePinned * 100) / totalPinned else 0
        expanded.setProgressBar(R.id.expanded_progress, 100, progressPercent, false)

        if (totalPages > 1) {
            expanded.setViewVisibility(R.id.pager_container, View.VISIBLE)
            expanded.setTextViewText(R.id.page_indicator, "${safePage + 1}/$totalPages")
            expanded.setOnClickPendingIntent(
                R.id.btn_page_prev,
                buildBroadcastPendingIntent(
                    context = context,
                    action = NoteActionReceiver.ACTION_PAGE_PREV,
                    requestCode = 9001,
                    uri = "locknote://page/prev"
                )
            )
            expanded.setOnClickPendingIntent(
                R.id.btn_page_next,
                buildBroadcastPendingIntent(
                    context = context,
                    action = NoteActionReceiver.ACTION_PAGE_NEXT,
                    requestCode = 9002,
                    uri = "locknote://page/next"
                )
            )
        } else {
            expanded.setViewVisibility(R.id.pager_container, View.GONE)
        }

        if (pageItems.isEmpty()) {
            expanded.setViewVisibility(R.id.expanded_empty, View.VISIBLE)
            val emptyMsg = if (remainingPinned == 0) {
                "Đã hoàn thành tất cả ghi chú ghim!"
            } else {
                "Không có mục nào để hiển thị (đang ẩn mục đã xong)."
            }
            expanded.setTextViewText(R.id.expanded_empty, emptyMsg)
        } else {
            expanded.setViewVisibility(R.id.expanded_empty, View.GONE)
        }

        val textPrimary = ContextCompat.getColor(context, R.color.notif_text_primary)
        val textDone = ContextCompat.getColor(context, R.color.notif_text_done)

        for (slot in 0 until PAGE_SIZE) {
            val item = pageItems.getOrNull(slot)
            if (item == null) {
                expanded.setViewVisibility(ROW_IDS[slot], View.GONE)
                continue
            }

            expanded.setViewVisibility(ROW_IDS[slot], View.VISIBLE)
            expanded.setImageViewResource(
                ROW_CHECK_IDS[slot],
                if (item.isDone) R.drawable.ic_check_box_checked else R.drawable.ic_check_box_unchecked
            )

            when {
                item.isDone -> expanded.setViewVisibility(ROW_DOT_IDS[slot], View.GONE)
                item.priority == NotePriority.URGENT -> {
                    expanded.setViewVisibility(ROW_DOT_IDS[slot], View.VISIBLE)
                    expanded.setImageViewResource(ROW_DOT_IDS[slot], R.drawable.ic_priority_dot_urgent)
                }
                item.priority == NotePriority.HIGH -> {
                    expanded.setViewVisibility(ROW_DOT_IDS[slot], View.VISIBLE)
                    expanded.setImageViewResource(ROW_DOT_IDS[slot], R.drawable.ic_priority_dot)
                }
                else -> expanded.setViewVisibility(ROW_DOT_IDS[slot], View.GONE)
            }

            expanded.setTextViewText(ROW_TEXT_IDS[slot], item.title)
            expanded.setTextColor(ROW_TEXT_IDS[slot], if (item.isDone) textDone else textPrimary)
            expanded.setInt(
                ROW_TEXT_IDS[slot],
                "setPaintFlags",
                if (item.isDone) {
                    Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
                } else {
                    Paint.ANTI_ALIAS_FLAG
                }
            )

            if (item.content.isNotBlank() && !item.isDone) {
                expanded.setViewVisibility(ROW_HINT_IDS[slot], View.VISIBLE)
                val shortHint = if (item.content.length > 18) {
                    item.content.take(18).trimEnd() + "…"
                } else {
                    item.content
                }
                expanded.setTextViewText(ROW_HINT_IDS[slot], shortHint)
            } else {
                expanded.setViewVisibility(ROW_HINT_IDS[slot], View.GONE)
            }

            val toggleIntent = buildBroadcastPendingIntent(
                context = context,
                action = NoteActionReceiver.ACTION_TOGGLE_DONE,
                requestCode = 3000 + slot,
                uri = "locknote://toggle/${item.id}",
                noteId = item.id
            )
            // Whole row is clickable for a comfortable touch target on the shade
            expanded.setOnClickPendingIntent(ROW_IDS[slot], toggleIntent)
            expanded.setOnClickPendingIntent(ROW_CHECK_IDS[slot], toggleIntent)
        }

        val visibility = if (settings.showOnLockScreen) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_PRIVATE
        }

        val remoteInput = RemoteInput.Builder(QUICK_ADD_REMOTE_INPUT_KEY)
            .setLabel(context.getString(R.string.notif_quick_add_hint))
            .build()

        val quickAddAction = NotificationCompat.Action.Builder(
            0,
            "+ ${context.getString(R.string.notif_quick_add_label)}",
            buildQuickAddPendingIntent(context)
        ).addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()

        val toggleShowDoneLabel = if (settings.showDoneInNotification) {
            "Ẩn đã xong"
        } else {
            "Hiện đã xong"
        }
        val toggleShowDoneAction = NotificationCompat.Action.Builder(
            0,
            toggleShowDoneLabel,
            buildBroadcastPendingIntent(
                context = context,
                action = NoteActionReceiver.ACTION_TOGGLE_SHOW_DONE,
                requestCode = 9003,
                uri = "locknote://setting/toggle_show_done"
            )
        ).build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_note)
            .setContentTitle(titleText)
            .setContentText(previewText)
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(buildOpenAppPendingIntent(context, 1000))
            .setColor(ContextCompat.getColor(context, R.color.brand_primary))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(visibility)
            .setOngoing(settings.ongoing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setNumber(remainingPinned)
            .addAction(quickAddAction)
            .addAction(toggleShowDoneAction)
            .build()

        try {
            manager.notify(GROUPED_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    private fun postSeparateCards(
        context: Context,
        manager: NotificationManagerCompat,
        settings: NoteSettings,
        visibleNotes: List<NoteItem>
    ) {
        val prefs = context.getSharedPreferences(SEPARATE_IDS_PREFS, Context.MODE_PRIVATE)
        val previousIds = prefs.getStringSet(KEY_ACTIVE_SEPARATE_IDS, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()

        val newIds = mutableSetOf<Int>()
        val visibility = if (settings.showOnLockScreen) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_PRIVATE
        }

        for (note in visibleNotes) {
            val notifId = notificationIdForNote(note.id)
            newIds.add(notifId)

            val titlePrefix = when {
                note.isDone -> "✓ "
                note.priority == NotePriority.URGENT -> "🔴 "
                note.priority == NotePriority.HIGH -> "🟠 "
                else -> "☐ "
            }
            val body = note.content.ifBlank {
                if (note.isDone) "Đã hoàn thành" else "Chạm nút Hoàn thành bên dưới khi xong"
            }

            val toggleLabel = if (note.isDone) {
                "↩ ${context.getString(R.string.notif_action_undo)}"
            } else {
                "✓ ${context.getString(R.string.notif_action_done)}"
            }

            val toggleIntent = buildBroadcastPendingIntent(
                context = context,
                action = NoteActionReceiver.ACTION_TOGGLE_DONE,
                requestCode = notifId * 2,
                uri = "locknote://toggle/${note.id}",
                noteId = note.id
            )
            val unpinIntent = buildBroadcastPendingIntent(
                context = context,
                action = NoteActionReceiver.ACTION_UNPIN,
                requestCode = notifId * 2 + 1,
                uri = "locknote://unpin/${note.id}",
                noteId = note.id
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_note)
                .setContentTitle("$titlePrefix${note.title}")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(buildOpenAppPendingIntent(context, notifId))
                .setColor(ContextCompat.getColor(context, R.color.brand_primary))
                .setGroup(GROUP_KEY)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(visibility)
                .setOngoing(settings.ongoing)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .addAction(0, toggleLabel, toggleIntent)
                .addAction(0, context.getString(R.string.notif_action_unpin), unpinIntent)

            try {
                manager.notify(notifId, builder.build())
            } catch (_: SecurityException) {
                return
            }
        }

        // Cancel stale separate notifications that are no longer visible
        for (oldId in previousIds) {
            if (oldId !in newIds) {
                manager.cancel(oldId)
            }
        }
        prefs.edit()
            .putStringSet(KEY_ACTIVE_SEPARATE_IDS, newIds.map { it.toString() }.toSet())
            .apply()
    }

    private fun cancelAll(context: Context, manager: NotificationManagerCompat) {
        manager.cancel(GROUPED_NOTIFICATION_ID)
        cancelSeparateNotifications(context, manager)
    }

    private fun cancelSeparateNotifications(context: Context, manager: NotificationManagerCompat) {
        val prefs = context.getSharedPreferences(SEPARATE_IDS_PREFS, Context.MODE_PRIVATE)
        val previousIds = prefs.getStringSet(KEY_ACTIVE_SEPARATE_IDS, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?: emptyList()
        for (oldId in previousIds) {
            manager.cancel(oldId)
        }
        prefs.edit().remove(KEY_ACTIVE_SEPARATE_IDS).apply()
    }

    private fun notificationIdForNote(noteId: String): Int {
        val hash = noteId.hashCode() and 0x7FFFFFFF
        return 2000 + (hash % 100_000)
    }

    private fun buildOpenAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    private fun buildBroadcastPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        uri: String,
        noteId: String? = null
    ): PendingIntent {
        val intent = Intent(context, NoteActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse(uri)
            if (noteId != null) {
                putExtra(NoteActionReceiver.EXTRA_NOTE_ID, noteId)
            }
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun buildQuickAddPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, NoteActionReceiver::class.java).apply {
            action = NoteActionReceiver.ACTION_QUICK_ADD
            data = Uri.parse("locknote://quick_add")
        }
        // RemoteInput requires FLAG_MUTABLE on Android 12+; safe because intent is explicit
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(context, 9004, intent, flags)
    }
}
