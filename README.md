# StudyWithMe Android (Student App)

Ứng dụng di động Android dành riêng cho **Học viên** của nền tảng gia sư trực tuyến 1-kèm-1 & khóa học **StudyWithMe**, kết nối trực tiếp tới backend Spring Boot của dự án web `StudyWithMe`.

> **Phạm vi vai trò:** Ứng dụng chỉ phục vụ **Học viên (`ROLE_HOC_VIEN`)**. Quản trị viên (`ROLE_ADMIN`) và Giảng viên (`ROLE_GIANG_VIEN`) sử dụng hệ thống trên nền tảng Web.

## Công nghệ chính

- **Ngôn ngữ & UI:** Java 11, Android XML Views, ViewBinding, Material Design 3
- **Kiến trúc:** Jetpack Navigation, ViewModel + LiveData, Repository pattern
- **Mạng & Xác thực:** Retrofit 2, OkHttp 4, JWT Bearer (`AuthInterceptor` + `TokenManager`)
- **SDK:** `minSdk 26`, `targetSdk 36`, `compileSdk 37`

## Cấu trúc thư mục chính

```text
app/src/main/java/com/studywithme/android/
├── core/        # Network (ApiResponse, PageResponse, AuthInterceptor, ApiErrorParser), Storage (TokenManager), UI helpers
├── di/          # NetworkModule (Retrofit, OkHttp, TokenManager, StompChatClient)
└── feature/     # auth, home, tutor, course, payment, chat, notification, profile
```

## Hướng dẫn chạy nhanh

1. Khởi chạy backend web `StudyWithMe` ở cổng mặc định `http://localhost:8080` (Emulator Android tự trỏ tới `http://10.0.2.2:8080/` qua `BuildConfig.API_BASE_URL`).
2. Mở thư mục `StudyWithMe-Android` bằng Android Studio hoặc chạy bằng Gradle:

```powershell
# Build APK debug
.\gradlew.bat assembleDebug

# Chạy kiểm tra Lint + Unit tests
.\gradlew.bat lintDebug testDebugUnitTest

# Chạy kiểm thử UI & E2E trên Emulator đang bật
.\gradlew.bat connectedDebugAndroidTest
```

## Tiến độ triển khai (WBS)

- [x] **WBS 1:** Hệ thống giao diện Material 3, logo thương hiệu, 5 tab chính (`Trang chủ`, `Tìm gia sư`, `Lớp của tôi`, `Tin nhắn`, `Tài khoản`)
- [x] **WBS 2:** Chuẩn hóa tầng Network (`PageResponse`, `ApiErrorParser`), xác thực JWT thật (`Đăng nhập`, `Đăng ký`, `Check email`, `401 auto-clear`) và kiểm thử E2E live với backend
- [x] **WBS 3:** Tích hợp Public API thật cho Trang chủ (Khóa học nổi bật), Tìm gia sư & Chi tiết gia sư
- [x] **WBS 4:** Đặt lịch 1-kèm-1 & Thanh toán VietQR PayOS (Checkout + PayOS WebView)
- [x] **WBS 5:** Đồng bộ Lớp của tôi (Ca 1-1 + Khóa học ghi danh + Hủy/Đánh giá), Chi tiết khóa học & Trình học Video LMS
- [x] **WBS 6:** Nhắn tin Realtime (REST + STOMP 1.2 WebSocket) & Thông báo
- [x] **WBS 7:** Đồng bộ Hồ sơ cá nhân (`/api/profile/me`), Chỉnh sửa hồ sơ, Đổi mật khẩu, Lịch sử đơn hàng & Kiểm thử E2E tổng thể
