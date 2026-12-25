package com.locknote.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.locknote.app.data.NoteSettings
import com.locknote.app.data.NotificationDisplayMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: NoteSettings,
    onUpdateSettings: ((NoteSettings) -> NoteSettings) -> Unit,
    onOpenSystemNotifSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Cài đặt màn hình khóa",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tùy chỉnh cách ghi chú hiển thị trên màn hình khóa và bảng thông báo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            SettingToggleRow(
                title = "Hiện trên thanh thông báo",
                subtitle = "Bật/tắt toàn bộ ghi chú đã ghim",
                checked = settings.notificationsEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = "Kiểu hiển thị thông báo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationDisplayMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.displayMode == mode,
                        onClick = {
                            onUpdateSettings { it.copy(displayMode = mode, currentPage = 0) }
                        },
                        label = { Text(mode.label) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = if (settings.displayMode == NotificationDisplayMode.GROUPED_CHECKLIST) {
                    "Gom các việc ghim vào 1 thông báo có ô checkbox bấm tích trực tiếp, thanh tiến độ và nút thêm nhanh."
                } else {
                    "Mỗi ghi chú ghim sẽ là 1 thẻ thông báo riêng, có nút Hoàn thành và Bỏ ghim."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            SettingToggleRow(
                title = "Hiện nội dung trên màn hình khóa",
                subtitle = "Cho phép xem chữ ghi chú ngay cả khi chưa mở khóa máy",
                checked = settings.showOnLockScreen,
                onCheckedChange = { show ->
                    onUpdateSettings { it.copy(showOnLockScreen = show) }
                }
            )

            SettingToggleRow(
                title = "Ghim cố định (khó vuốt mất)",
                subtitle = "Giữ thông báo luôn nằm lại khi bấm Xóa tất cả",
                checked = settings.ongoing,
                onCheckedChange = { ongoing ->
                    onUpdateSettings { it.copy(ongoing = ongoing) }
                }
            )

            SettingToggleRow(
                title = "Hiện mục đã hoàn thành",
                subtitle = "Giữ mục đã tích gạch ngang trên thông báo để dễ hoàn tác",
                checked = settings.showDoneInNotification,
                onCheckedChange = { showDone ->
                    onUpdateSettings { it.copy(showDoneInNotification = showDone, currentPage = 0) }
                }
            )

            SettingToggleRow(
                title = "Tự bỏ ghim khi tích xong",
                subtitle = "Khi đánh hoàn thành sẽ tự gỡ khỏi màn hình khóa",
                checked = settings.autoUnpinWhenDone,
                onCheckedChange = { autoUnpin ->
                    onUpdateSettings { it.copy(autoUnpinWhenDone = autoUnpin) }
                }
            )

            Spacer(Modifier.height(12.dp))

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Mẹo: Nếu điện thoại (Samsung, Xiaomi, Oppo, Pixel...) đang ẩn nội dung trên màn hình khóa, hãy vào Cài đặt máy → Màn hình khóa → Thông báo → chọn Hiện nội dung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenSystemNotifSettings,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text("Mở cài đặt thông báo của app")
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
