package com.locknote.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.locknote.app.data.NoteItem
import com.locknote.app.data.NotePriority
import com.locknote.app.data.NoteSettings
import com.locknote.app.data.NotificationDisplayMode
import com.locknote.app.ui.theme.PriorityHighOrange
import com.locknote.app.ui.theme.PriorityUrgentRed
import com.locknote.app.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

private enum class NoteFilter(val label: String) {
    ALL("Tất cả"),
    PINNED("Đang ghim"),
    PENDING("Chưa xong"),
    DONE("Đã xong")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    notes: List<NoteItem>,
    settings: NoteSettings,
    hasNotificationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemNotifSettings: () -> Unit,
    onAddNote: (title: String, content: String, isPinned: Boolean, priority: NotePriority) -> Unit,
    onUpdateNote: (id: String, title: String, content: String, isPinned: Boolean, priority: NotePriority) -> Unit,
    onToggleDone: (String) -> Unit,
    onTogglePinned: (String) -> Unit,
    onDeleteNote: (String) -> NoteItem?,
    onRestoreNote: (NoteItem) -> Unit,
    onClearCompleted: () -> List<NoteItem>,
    onUpdateSettings: ((NoteSettings) -> NoteSettings) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(NoteFilter.ALL) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val totalCount = notes.size
    val doneCount = notes.count { it.isDone }
    val pinnedCount = notes.count { it.isPinned }
    val pinnedDoneCount = notes.count { it.isPinned && it.isDone }
    val pendingCount = totalCount - doneCount

    val filteredNotes = remember(notes, selectedFilter, searchQuery) {
        val query = searchQuery.trim().lowercase()
        notes.filter { note ->
            val matchesFilter = when (selectedFilter) {
                NoteFilter.ALL -> true
                NoteFilter.PINNED -> note.isPinned
                NoteFilter.PENDING -> !note.isDone
                NoteFilter.DONE -> note.isDone
            }
            val matchesQuery = query.isEmpty() ||
                note.title.lowercase().contains(query) ||
                note.content.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "LockNote",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$pendingCount chưa xong • $pinnedCount đang ghim",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = "Tìm kiếm"
                        )
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Cài đặt màn hình khóa"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingNote = null
                    showEditor = true
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Ghi chú") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    placeholder = { Text("Tìm kiếm ghi chú...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Xóa tìm kiếm")
                            }
                        }
                    }
                )
            }

            if (!hasNotificationPermission) {
                PermissionWarningCard(
                    onRequestPermission = onRequestPermission,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            LockScreenStatusCard(
                settings = settings,
                hasPermission = hasNotificationPermission,
                pinnedCount = pinnedCount,
                pinnedDoneCount = pinnedDoneCount,
                onClickSettings = { showSettings = true },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoteFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }

                if (doneCount > 0) {
                    TextButton(
                        onClick = {
                            val removed = onClearCompleted()
                            if (removed.isNotEmpty()) {
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Đã xóa ${removed.size} mục đã xong",
                                        actionLabel = "Hoàn tác",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        removed.forEach(onRestoreNote)
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Dọn đã xong")
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                EmptyState(
                    filter = selectedFilter,
                    hasSearch = searchQuery.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = filteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onToggleDone = { onToggleDone(note.id) },
                            onTogglePin = { onTogglePinned(note.id) },
                            onClick = {
                                editingNote = note
                                showEditor = true
                            },
                            onDelete = {
                                val removed = onDeleteNote(note.id)
                                if (removed != null) {
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Đã xóa \"${removed.title}\"",
                                            actionLabel = "Hoàn tác",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            onRestoreNote(removed)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        val currentEditing = editingNote
        NoteEditorSheet(
            editingNote = currentEditing,
            onDismiss = {
                showEditor = false
                editingNote = null
            },
            onSave = { title, content, isPinned, priority ->
                if (currentEditing == null) {
                    onAddNote(title, content, isPinned, priority)
                } else {
                    onUpdateNote(currentEditing.id, title, content, isPinned, priority)
                }
                showEditor = false
                editingNote = null
            },
            onDelete = if (currentEditing != null) {
                {
                    val removed = onDeleteNote(currentEditing.id)
                    showEditor = false
                    editingNote = null
                    if (removed != null) {
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Đã xóa \"${removed.title}\"",
                                actionLabel = "Hoàn tác",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                onRestoreNote(removed)
                            }
                        }
                    }
                }
            } else null
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onOpenSystemNotifSettings = onOpenSystemNotifSettings,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun PermissionWarningCard(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = PriorityHighOrange.copy(alpha = 0.14f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = PriorityHighOrange
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Chưa có quyền thông báo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Cấp quyền để hiện ghi chú trên màn hình khóa & thanh thông báo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Bật")
            }
        }
    }
}

@Composable
private fun LockScreenStatusCard(
    settings: NoteSettings,
    hasPermission: Boolean,
    pinnedCount: Int,
    pinnedDoneCount: Int,
    onClickSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = settings.notificationsEnabled && hasPermission && pinnedCount > 0
    val progress = if (pinnedCount > 0) pinnedDoneCount.toFloat() / pinnedCount.toFloat() else 0f

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClickSettings),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (active) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (settings.showOnLockScreen && active) {
                            Icons.Outlined.Lock
                        } else {
                            Icons.Outlined.NotificationsActive
                        },
                        contentDescription = null,
                        tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !settings.notificationsEnabled -> "Đang tắt thanh thông báo"
                            pinnedCount == 0 -> "Chưa ghim ghi chú nào"
                            settings.showOnLockScreen -> "Đang hiện trên màn hình khóa"
                            else -> "Đang hiện trên thanh thông báo"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            !settings.notificationsEnabled -> "Chạm để bật lại hiển thị nhanh"
                            pinnedCount == 0 -> "Bấm biểu tượng ghim ở ghi chú để đưa ra ngoài"
                            else -> {
                                val modeText = if (settings.displayMode == NotificationDisplayMode.GROUPED_CHECKLIST) {
                                    "Checklist gộp"
                                } else {
                                    "Thẻ riêng"
                                }
                                "$modeText • $pinnedDoneCount/$pinnedCount xong • Kéo xuống để tích"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (active) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (pinnedDoneCount == pinnedCount) SuccessGreen else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                )
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteItem,
    onToggleDone: () -> Unit,
    onTogglePin: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (note.priority) {
        NotePriority.NORMAL -> Color.Transparent
        NotePriority.HIGH -> PriorityHighOrange
        NotePriority.URGENT -> PriorityUrgentRed
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (note.isDone) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (note.isDone) 0.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Custom tactile circular checkbox
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (note.isDone) SuccessGreen else Color.Transparent
                    )
                    .border(
                        width = 2.dp,
                        color = when {
                            note.isDone -> SuccessGreen
                            note.priority == NotePriority.URGENT -> PriorityUrgentRed
                            note.priority == NotePriority.HIGH -> PriorityHighOrange
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        },
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggleDone),
                contentAlignment = Alignment.Center
            ) {
                if (note.isDone) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Đã xong",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.priority != NotePriority.NORMAL && !note.isDone) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(priorityColor)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (note.isDone) FontWeight.Normal else FontWeight.SemiBold,
                        textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (note.isDone) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (note.content.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (note.priority != NotePriority.NORMAL && !note.isDone) {
                    Spacer(Modifier.height(5.dp))
                    Surface(
                        color = priorityColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = note.priority.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (note.isPinned) "Bỏ ghim" else "Ghim lên màn hình khóa",
                    tint = if (note.isPinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Xóa ghi chú",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyState(
    filter: NoteFilter,
    hasSearch: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = when {
                hasSearch -> "Không tìm thấy ghi chú phù hợp"
                filter == NoteFilter.PINNED -> "Chưa có ghi chú nào đang ghim"
                filter == NoteFilter.DONE -> "Chưa có việc nào hoàn thành"
                filter == NoteFilter.PENDING -> "Tuyệt vời! Bạn đã xong hết việc"
                else -> "Chưa có ghi chú nào"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Bấm nút + Ghi chú để tạo mới và ghim lên màn hình khóa.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
