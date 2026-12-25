# LockNote (Android)

Ứng dụng ghi chú cơ bản dành cho Android (Kotlin + Jetpack Compose + Material 3) với tính năng **hiển thị trên màn hình khóa**, **bảng thông báo**, và **đánh tích hoàn thành trực tiếp khi kéo thanh thông báo xuống**.

## Tính năng chính

- **Ghi chú & Checklist cơ bản**: Tạo, sửa, xóa, hoàn tác (Undo), tìm kiếm, lọc theo *Tất cả / Đang ghim / Chưa xong / Đã xong*, phân loại mức ưu tiên (*Thường / Quan trọng / Gấp*).
- **Hiện trên màn hình khóa & bảng thông báo**:
  - Hỗ trợ `VISIBILITY_PUBLIC` để đọc ghi chú ngay cả khi chưa mở khóa máy.
  - Kênh thông báo `IMPORTANCE_LOW` (không rung/kêu khó chịu khi cập nhật hoặc tích xong).
  - Tùy chọn ghim cố định (`ongoing`) để hạn chế vuốt nhầm.
- **Đánh tích hoàn thành ngay trên thanh thông báo** (2 chế độ):
  - **Gộp 1 bảng checklist** *(mặc định)*: Tích trực tiếp từng ô vuông trên thông báo mà không cần mở app, có thanh tiến độ, phân trang `‹ ›` khi có > 5 mục, nút **+ Thêm nhanh** (nhập ghi chú trực tiếp bằng `RemoteInput`) và nút **Ẩn/Hiện đã xong**.
  - **Mỗi ghi chú 1 thông báo riêng**: Mỗi thẻ có nút **Hoàn thành / Hoàn tác** và **Bỏ ghim**.
- **Tự khôi phục sau khi khởi động lại máy** (`BOOT_COMPLETED`).
- **Dark Mode** tự động theo hệ thống (cho cả giao diện app lẫn thông báo `RemoteViews`).

## Build APK

```bash
cd LockNote
gradle testDebugUnitTest assembleDebug
```

File APK debug sau khi build nằm tại:
`app/build/outputs/apk/debug/app-debug.apk`

## Lưu ý trên điện thoại Android

Nếu máy (Samsung OneUI, Xiaomi HyperOS/MIUI, Oppo ColorOS, Pixel...) mặc định ẩn nội dung thông báo trên màn hình khóa:
Vào **Cài đặt máy → Màn hình khóa → Thông báo → Hiện nội dung**.
