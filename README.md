# 📱 StudyWithMe Android

Ứng dụng di động Android dành cho **Học viên (`ROLE_HOC_VIEN`)** trong hệ thống học trực tuyến và kết nối gia sư 1-kèm-1 **StudyWithMe** (Đồ án Tốt nghiệp). App kết nối trực tiếp với Backend Spring Boot qua REST API và STOMP WebSocket, dùng chung hệ thống dữ liệu SQL Server và MongoDB.

👉 **Repository Backend & Web:** [StudyWithMe](https://github.com/ra1nee1409/StudyWithMe)

> Các nghiệp vụ quản trị (`ADMIN`) và quản lý giảng dạy (`GIANG_VIEN`) được tách riêng trên phiên bản Web để giữ app di động gọn nhẹ và tập trung vào trải nghiệm học tập của Học viên.

---

## 📸 Giao Diện Thực Tế

Ảnh chụp màn hình trực tiếp trên Android Emulator khi kết nối với backend `localhost:8080`:

<table>
  <tr>
    <td align="center"><b>Trang chủ (Live API)</b></td>
    <td align="center"><b>Khóa học nổi bật</b></td>
    <td align="center"><b>Tìm gia sư &amp; Lọc giá</b></td>
    <td align="center"><b>Lớp của tôi</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/home.png" width="210" alt="Trang chủ StudyWithMe" /></td>
    <td><img src="docs/screenshots/home_courses.png" width="210" alt="Khóa học nổi bật" /></td>
    <td><img src="docs/screenshots/tutors.png" width="210" alt="Tìm gia sư và bộ lọc" /></td>
    <td><img src="docs/screenshots/classes.png" width="210" alt="Lớp của tôi" /></td>
  </tr>
</table>

<table>
  <tr>
    <td align="center"><b>Tin nhắn</b></td>
    <td align="center"><b>Tài khoản</b></td>
    <td align="center"><b>Đăng nhập</b></td>
    <td align="center"><b>Đăng ký học viên</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/chat.png" width="210" alt="Danh sách tin nhắn" /></td>
    <td><img src="docs/screenshots/profile.png" width="210" alt="Tài khoản học viên" /></td>
    <td><img src="docs/screenshots/login.png" width="210" alt="Đăng nhập" /></td>
    <td><img src="docs/screenshots/register.png" width="210" alt="Đăng ký tài khoản" /></td>
  </tr>
</table>

---

## ✨ Tính Năng Chính

- **Xác thực & Quản lý phiên JWT:**
  - Đăng ký tài khoản học viên (`POST /api/auth/dang-ky`), kiểm tra trùng email tự động khi rời ô nhập (`GET /api/auth/check-email`), điền sẵn email sang màn đăng nhập.
  - Đăng nhập (`POST /api/auth/dang-nhap`), lưu phiên bằng `TokenManager`, tự gắn `Authorization: Bearer` qua `AuthInterceptor` (chỉ gửi tới host API chính chủ, không rò rỉ token ra domain ảnh ngoài) và tự xóa phiên khi server trả `401`.
  - Hỗ trợ chế độ khách xem trước và điều hướng sang màn Đăng nhập khi truy cập tính năng cần xác thực.
- **Trang chủ & Khám phá:**
  - Hiển thị banner, danh mục nổi bật, gia sư tiêu biểu (kèm giá thấp nhất) và danh sách khóa học nổi bật từ API public; có fallback dữ liệu mẫu khi mất kết nối.
  - Tìm kiếm nhanh theo từ khóa và lọc theo tag môn học/chương trình.
- **Tìm gia sư & Chi tiết gia sư:**
  - Tải danh sách gia sư phân trang từ `/api/public/giang-vien` kèm khung giờ rảnh thực tế.
  - Hỗ trợ tìm kiếm, lọc môn học, **sắp xếp 4 chiều** (*Đánh giá cao nhất*, *Đánh giá thấp nhất*, *Giá thấp → cao*, *Giá cao → thấp*) và nhập **khoảng học phí tự chọn** (tự chuẩn hóa nếu nhập `Từ > Đến`).
  - Màn chi tiết gia sư hiển thị giới thiệu, chứng chỉ, lịch dạy 1-1 khả dụng, lớp nhóm đang mở và các khóa học video.
- **Đặt lịch 1-kèm-1 & Thanh toán PayOS:**
  - Chọn khung giờ rảnh của gia sư (tự tính ngày giờ tương lai theo thứ), nhập ghi chú và gửi yêu cầu đặt lịch (`POST /api/hoc-vien/dat-lich-1k1`).
  - Tạo link VietQR PayOS cho khóa học/lớp học/ký quỹ ca 1-1, mở thanh toán trong `WebView` (chặn truy cập file nội bộ, xử lý callback `orderCode` và deep-link an toàn) và kiểm tra trạng thái đơn (`GET /api/payment/kiem-tra/{orderCode}`).
- **Lớp của tôi & Phòng học Video LMS:**
  - Đồng bộ danh sách ca học 1-1 (thanh toán ký quỹ, mở link phòng học `http/https`, hủy ca, đánh giá sao sau buổi học) và khóa học video đã ghi danh.
  - Xem đề cương chương/bài học, hỗ trợ phát thử bài giảng miễn phí, chuẩn hóa URL YouTube embed, tự tạm dừng video khi chạy nền, chuyển bài trước/tiếp và tích hoàn thành bài học (`POST /api/hoc-vien/tien-do`).
- **Nhắn tin Realtime & Thông báo:**
  - Nhắn tin 1-1 qua REST (`/api/chat/**`) kết hợp **STOMP 1.2 WebSocket** (`/ws-chat`) với heartbeat, reconnect backoff và xác thực JWT.
  - Xem thông báo, đánh dấu đã đọc từng mục hoặc tất cả (`POST /api/notifications/read-all`) và đồng bộ chấm đỏ trên thanh tiêu đề.
- **Hồ sơ cá nhân & Đơn hàng:**
  - Đồng bộ thông tin từ `/api/profile/me`, xem lịch sử đơn hàng (`/api/hoc-vien/don-hang`), cập nhật hồ sơ (`PUT /api/profile/cap-nhat`), đổi mật khẩu kèm làm mới JWT (`POST /api/profile/doi-mat-khau`) và tự xóa tài khoản (`DELETE /api/profile/me`).

---

## 🛠️ Công Nghệ & Cấu Trúc Mã Nguồn

- **Ngôn ngữ & UI:** Java 11, Android XML Layouts, ViewBinding, Material Components 3, `RecyclerView` (`ListAdapter` + `DiffUtil`)
- **Kiến trúc:** Single Activity + Fragments (Jetpack Navigation Component), ViewModel + LiveData, Repository Pattern
- **Mạng & Realtime:** Retrofit `3.0.0`, Gson, OkHttp `5.5.1`, STOMP 1.2 over WebSocket (`StompChatClient`)
- **Cấu hình Build:** AGP `9.5.3`, `minSdk 26`, `targetSdk 36`, `compileSdk 37`

```text
app/src/main/java/com/studywithme/android/
├── core/
│   ├── navigation/   # Quy tắc ẩn/hiện header & bottom bar theo màn hình
│   ├── network/      # ApiResponse, PageResponse, AuthInterceptor, ApiErrorParser, StompChatClient
│   ├── storage/      # TokenManager (lưu JWT & thông tin người dùng)
│   └── ui/           # UiState, NetworkImageLoader (giảm phân giải chống OOM), UiComponentHelper
├── di/               # NetworkModule (Retrofit, OkHttpClient, TokenManager, StompChatClient)
└── feature/
    ├── auth/         # Đăng nhập, Đăng ký, Check email
    ├── home/         # Trang chủ (Banner, Danh mục, Gia sư tiêu biểu, Khóa học nổi bật)
    ├── tutor/        # Tìm gia sư, Chi tiết gia sư, Đặt lịch 1-1
    ├── payment/      # Checkout & PayOS WebView
    ├── course/       # Lớp của tôi, Chi tiết khóa học, Phòng học Video LMS
    ├── chat/         # Danh sách hội thoại & Phòng chat realtime
    ├── notification/ # Thông báo học viên
    └── profile/      # Tài khoản, Sửa hồ sơ, Đổi mật khẩu, Lịch sử đơn hàng
```

---

## 🔗 Nhóm API Kết Nối Backend

Bản `debug` mặc định trỏ tới `http://10.0.2.2:8080/` và `ws://10.0.2.2:8080/ws-chat` (cấu hình trong [`app/build.gradle.kts`](app/build.gradle.kts), chỉ mở cleartext HTTP cho `10.0.2.2` / `localhost` trong [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml)):

| Phân hệ | Endpoint chính |
|---|---|
| **Auth** | `POST /api/auth/dang-nhap`, `POST /api/auth/dang-ky`, `GET /api/auth/check-email`, `GET /api/auth/me` |
| **Public** | `GET /api/public/banners`, `/danh-muc/noi-bat`, `/khoa-hoc/noi-bat`, `/khoa-hoc/{slug}`, `/giang-vien/tieu-bieu`, `/giang-vien`, `/giang-vien/{id}`, `/lop-hoc`, `/khoa-hoc`, `/gia-su/{id}/lich-day` |
| **Đặt lịch 1-1** | `GET/POST /api/hoc-vien/dat-lich-1k1`, `PUT .../huy`, `POST .../thanh-toan-payos`, `POST .../thanh-toan-ky-quy-ngay`, `POST .../danh-gia` |
| **Khóa học & Đơn hàng** | `GET /api/hoc-vien/khoa-hoc`, `GET /api/hoc-vien/hoc-tap/{slug}`, `POST /api/hoc-vien/tien-do`, `GET /api/hoc-vien/don-hang` |
| **Thanh toán** | `POST /api/payment/tao-don-hang`, `GET /api/payment/kiem-tra/{orderCode}` |
| **Chat & Thông báo** | `/api/chat/conversations/**`, `POST /api/chat/messages`, `/api/notifications/**`, WebSocket STOMP `/ws-chat` |
| **Hồ sơ** | `GET /api/profile/me`, `PUT /api/profile/cap-nhat`, `POST /api/profile/doi-mat-khau`, `DELETE /api/profile/me` |

---

## 🚀 Hướng Dẫn Cài Đặt & Chạy

### 1. Yêu cầu môi trường
- Android Studio (JDK 11+ để build Gradle Android) và AVD Emulator (API 26–37) hoặc thiết bị Android thật.
- Backend **[StudyWithMe](https://github.com/ra1nee1409/StudyWithMe)** đang chạy tại cổng `8080` cùng SQL Server (và MongoDB nếu dùng Chat realtime).

### 2. Build & Chạy
1. Khởi chạy Backend `StudyWithMe` (`.\gradlew.bat bootRun`).
2. Mở `StudyWithMe-Android` trong Android Studio và nhấn **Run**, hoặc build qua terminal:

```powershell
# Build APK debug
.\gradlew.bat assembleDebug

# Build APK release với domain thật (HTTPS / WSS)
.\gradlew.bat assembleRelease -PAPI_BASE_URL="https://api.studywithme.vn/" -PWS_CHAT_URL="wss://api.studywithme.vn/ws-chat"
```

> **Lưu ý mạng cục bộ:** Trên Android Emulator, `10.0.2.2` ánh xạ về `localhost` của máy host. Dự án đặt `targetSdk = 36` để tránh cơ chế Local Network Protection trên Android 17 chặn kết nối cục bộ tới `10.0.2.2:8080`. Nếu chạy trên điện thoại thật qua Wi-Fi, hãy dùng IP LAN của máy chạy backend hoặc cấu hình HTTPS.

---

## 🧪 Kiểm Thử (Testing)

```powershell
# Chạy kiểm tra Lint và 25 JVM Unit Tests
.\gradlew.bat lintDebug testDebugUnitTest

# Chạy UI Tests & Live E2E Tests trên Emulator đang mở
.\gradlew.bat connectedDebugAndroidTest
```

- **Unit tests (`25 tests` / 4 suites):** Kiểm tra logic đăng nhập/đăng ký (`AuthLogicTest`), model & quy đổi dữ liệu (`HomeModelsTest`), lọc/sắp xếp & tính khung giờ đặt lịch (`TutorSearchFilterTest`), parser STOMP 1.2, tách `orderCode` PayOS, kiểm tra host `AuthInterceptor`, hiển thị tin nhắn STOMP và URL an toàn (`WbsFeaturesUnitTest`).
- **UI tests offline (`HomeScreenUiTest` — 2 tests):** Kiểm tra 5 tab điều hướng, tìm kiếm, lọc/sắp xếp, khoảng giá tự chọn và validation form Đăng nhập/Đăng ký.
- **E2E tests live (`FullFeatureE2ETest` — 2 tests):** Kết nối trực tiếp backend `http://10.0.2.2:8080/` (tự skip nếu server tắt), kiểm thử xuyên suốt từ đăng ký tài khoản thật, check trùng email, đăng nhập JWT, đồng bộ trang chủ, tạo & hủy ca 1-1, tải khóa học/thông báo, sửa hồ sơ, đổi mật khẩu, đăng nhập lại và dọn tài khoản test.

---

## 📋 Tiến Độ Triển Khai (WBS)

- [x] **WBS 1:** Hệ thống giao diện Material 3, nhận diện thương hiệu và khung điều hướng 5 tab
- [x] **WBS 2:** Chuẩn hóa tầng Network (`PageResponse`, `ApiErrorParser`), JWT `AuthInterceptor` & xử lý `401`
- [x] **WBS 3:** Tích hợp Public API thật cho Trang chủ, Tìm gia sư, Lọc/Sắp xếp & Chi tiết gia sư
- [x] **WBS 4:** Đặt lịch 1-kèm-1 & Thanh toán VietQR PayOS (Checkout + PayOS WebView)
- [x] **WBS 5:** Đồng bộ Lớp của tôi, Chi tiết khóa học & Phòng học Video LMS
- [x] **WBS 6:** Nhắn tin Realtime (REST + STOMP 1.2 WebSocket) & Thông báo
- [x] **WBS 7:** Đồng bộ Hồ sơ, Sửa hồ sơ, Đổi mật khẩu, Xóa tài khoản E2E, Lịch sử đơn hàng & Bộ test hoàn chỉnh

---

## 📜 Bản Quyền
Dự án thuộc Đồ án Tốt nghiệp (ĐATN) chuyên ngành Kỹ thuật Phần mềm / Công nghệ Thông tin.  
**StudyWithMe © 2025 - 2026**.
