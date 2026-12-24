# MediaService

Ứng dụng trình phát nhạc nền trên Android xây dựng bằng **Kotlin** và **AndroidX Media3 (`MediaSessionService` + `ExoPlayer`)**, hỗ trợ điều khiển trực tiếp từ Notification tùy chỉnh (`RemoteViews`), đồng bộ tiến trình phát theo thời gian thực và nhập file nhạc cục bộ an toàn.

---

## Tính năng nổi bật

- **Phát nhạc nền & lặp danh sách:** `MediaService` kế thừa `MediaSessionService` và dùng `ExoPlayer` ở chế độ `REPEAT_MODE_ALL`, nên nhạc tiếp tục phát khi thoát ứng dụng.
  - Giải quyết URI cho các `MediaItem` được gửi qua `MediaController`.
  - Tự dừng phát và dọn dẹp player khi task bị gỡ (`onTaskRemoved`).
- **Notification tùy chỉnh với `RemoteViews`:** `CustomNotificationProvider` dựng giao diện `item_notifi` với:
  - Tên bài đang phát.
  - Các nút **Play / Pause / Next / Back** gắn `PendingIntent` tới `MediaService`.
  - Thanh tiến trình cập nhật định kỳ khi đang phát.
- **Đồng bộ giao diện & tiến trình:** `MainActivity` kết nối tới service qua `SessionToken` + `MediaController`, lắng nghe `Player.Listener` để cập nhật trạng thái phát / tạm dừng và tên bài. `MusicProgressManager` theo dõi `currentPosition` / `duration` rồi đẩy phần trăm tiến trình lên thanh tiến trình.
- **Danh sách nhạc:** `MusicAdapter` hiển thị danh sách `MediaItem` bằng `RecyclerView` (View Binding). Ứng dụng nạp sẵn hai track lofi trong `res/raw/` (`lofi_118973`, `lofi_123636`) cùng các bài người dùng đã lưu trong bộ nhớ cục bộ.
- **Nhập & lưu trữ nhạc cục bộ an toàn:** `MusicStorage` cho phép chọn nhiều file âm thanh trên thiết bị (`OpenMultipleDocuments`) rồi thêm vào danh sách phát.
  - Sao chép vào thư mục riêng của ứng dụng `filesDir/music/`.
  - Ghi qua file tạm `.tmp` rồi đổi tên nguyên tử, tránh để lại file hỏng nếu bị gián đoạn.
  - Chống trùng tên file và bỏ qua file trùng kích thước.

---

## Công nghệ sử dụng

- **Ngôn ngữ:** Kotlin
- **Âm thanh:** AndroidX Media3
  - `MediaSessionService`, `MediaSession` (phía service).
  - `SessionToken`, `MediaController` (phía giao diện).
  - `ExoPlayer`, `Player.Listener`, `MediaItem`.
- **Thông báo:** `NotificationCompat`, `MediaNotification.Provider` (`CustomNotificationProvider`), `RemoteViews`, `PendingIntent` và notification channel cho nhạc.
- **Giao diện:** View Binding, `RecyclerView` (`MusicAdapter`), thanh tiến trình cập nhật theo thời gian thực.
- **Đa luồng:** `ExecutorService`, `Handler` / `Looper`.
- **Lưu trữ:** Storage Access Framework (`OpenMultipleDocuments`), thư mục nội bộ `filesDir/music/`, tài nguyên nhạc mẫu `res/raw/`.
- **Công cụ:** Android Studio, Gradle, Git/GitHub

---

## Cấu trúc mã nguồn

```text
app/src/main/java/com/quyln/mediaservice/
├── MediaService.kt                 # MediaSessionService, ExoPlayer, MediaSession & channel nhạc
├── CustomNotificationProvider.kt   # MediaNotification.Provider dùng RemoteViews & cập nhật progress
├── MainActivity.kt                 # UI danh sách, nút điều khiển, chọn & nhập file nhạc
├── MusicAdapter.kt                 # RecyclerView.Adapter hiển thị danh sách MediaItem
├── MusicProgressManager.kt         # Theo dõi currentPosition/duration & đẩy % tiến trình
└── MusicStorage.kt                 # Nhập URI, ghi nguyên tử qua .tmp, chống trùng & đọc danh sách
```
## Demo

| Playback & Mini Player | Playlist & Import View |
| :---: | :---: |
| <img src="demo/media.gif" width="180" alt="Màn hình phát nhạc và thanh điều khiển" /> | <img src="demo/media_add.gif" width="180" alt="Thêm nhạc từ điện thoại vào danh sách" /> |
