# StudyWithMe Android

Ứng dụng Android cho phía **Học viên** trong hệ thống gia sư 1-kèm-1 và khóa học trực tuyến **StudyWithMe** (đồ án tốt nghiệp). App gọi trực tiếp API và WebSocket từ backend Spring Boot của dự án web `StudyWithMe`, dùng chung cơ sở dữ liệu SQL Server và MongoDB.

Về phân quyền, mình tách rõ ngay từ đầu: **ứng dụng di động chỉ phục vụ Học viên (`ROLE_HOC_VIEN`)**, còn các chức năng quản trị của Admin và quản lý giảng dạy của Giảng viên sẽ thao tác trực tiếp trên bản Web.

---

## Giao diện thực tế

Ảnh chụp trực tiếp trên Android Emulator khi kết nối với backend `localhost:8080`:

<table>
  <tr>
    <td align="center"><b>Trang chủ (dữ liệu live)</b></td>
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
    <td align="center"><b>Đăng nhập</b></td>
    <td align="center"><b>Đăng ký học viên</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/chat.png" width="210" alt="Danh sách tin nhắn" /></td>
    <td><img src="docs/screenshots/login.png" width="210" alt="Đăng nhập" /></td>
    <td><img src="docs/screenshots/register.png" width="210" alt="Đăng ký tài khoản" /></td>
  </tr>
</table>

---

## Các tính năng chính

- **Xác thực & Phiên đăng nhập (JWT):**
  - Đăng ký tài khoản học viên (`POST /api/auth/dang-ky`), tự kiểm tra trùng email khi rời khỏi ô nhập (`GET /api/auth/check-email`), đăng ký xong tự điền sẵn email sang màn đăng nhập.
  - Đăng nhập lấy JWT (`POST /api/auth/dang-nhap`), lưu phiên bằng `TokenManager`, tự gắn header `Authorization: Bearer` qua `AuthInterceptor` và tự xóa phiên nếu server trả `401`.
  - Hỗ trợ xem thử ở chế độ khách và chặn điều hướng sang màn đăng nhập khi người dùng mở các mục yêu cầu xác thực.
- **Trang chủ & Khám phá:**
  - Hiển thị banner, danh mục nổi bật, gia sư tiêu biểu (kèm giá thấp nhất từ lớp đang mở) và danh sách **Khóa học nổi bật** lấy từ API public của web; có fallback dữ liệu mẫu khi mất kết nối server.
  - Tìm kiếm nhanh theo từ khóa và lọc theo tag môn học/chương trình.
- **Tìm gia sư & Chi tiết gia sư:**
  - Tải danh sách gia sư phân trang từ `/api/public/giang-vien`, ghép học phí và khung giờ rảnh thực tế.
  - Hỗ trợ tìm kiếm, lọc môn học, **sắp xếp 4 chiều** (*Đánh giá cao nhất*, *Đánh giá thấp nhất*, *Giá thấp → cao*, *Giá cao → thấp*) và khung nhập **khoảng học phí tự chọn** (tự chuẩn hóa khi người dùng nhập `Từ > Đến`).
  - Màn chi tiết gia sư hiển thị giới thiệu, chứng chỉ, lịch dạy 1-1 khả dụng, lớp nhóm đang mở và các khóa học video của giảng viên.
- **Đặt lịch 1-kèm-1 & Thanh toán PayOS:**
  - Chọn gia sư và khung giờ rảnh (tự tính ngày giờ tương lai theo thứ trong tuần), nhập ghi chú mục tiêu học tập và tạo yêu cầu đặt lịch (`POST /api/hoc-vien/dat-lich-1k1`).
  - Màn thanh toán hỗ trợ tạo link VietQR PayOS cho khóa học/lớp học/ký quỹ ca 1-1, mở trang thanh toán trong `WebView`, bắt callback `orderCode` và kiểm tra trạng thái đơn (`GET /api/payment/kiem-tra/{orderCode}`).
- **Lớp của tôi & Phòng học Video LMS:**
  - Khi đã đăng nhập, đồng bộ danh sách ca học 1-1 (hỗ trợ thanh toán, mở link phòng học, hủy ca, đánh giá sao sau buổi học) và các khóa học video đã ghi danh.
  - Màn chi tiết khóa học xem mô tả và đề cương chương/bài; phòng học video phát bài giảng nhúng, chuyển bài trước/tiếp và tích hoàn thành bài học để cập nhật `%` tiến độ lên DB (`POST /api/hoc-vien/tien-do`).
- **Nhắn tin Realtime & Thông báo:**
  - Nhắn tin 1-1 với gia sư qua REST (`/api/chat/**`) kết hợp **STOMP 1.2 WebSocket** (`/ws-chat`) nhận tin nhắn mới không cần tải lại trang.
  - Danh sách thông báo hỗ trợ đánh dấu đọc từng mục, đọc tất cả (`POST /api/notifications/read-all`) và đồng bộ chấm đỏ trên thanh header.
- **Hồ sơ cá nhân & Đơn hàng:**
  - Đồng bộ thông tin từ `/api/profile/me`, thống kê số ca học 1-1, khóa học đã ghi danh và xem lịch sử đơn hàng (`/api/hoc-vien/don-hang`).
  - Cập nhật thông tin cá nhân (`PUT /api/profile/cap-nhat`) và đổi mật khẩu (`POST /api/profile/doi-mat-khau`).

---

## Công nghệ & Cấu trúc dự án

- **Ngôn ngữ & Giao diện:** Java 11, Android XML Layouts, ViewBinding, Material Components 3, `RecyclerView` (`ListAdapter` + `DiffUtil`)
- **Kiến trúc:** Jetpack Navigation Component (Single Activity + Fragments), ViewModel + LiveData, Repository pattern
- **Mạng & Realtime:** Retrofit 2, Gson, OkHttp 4, STOMP 1.2 over WebSocket (`StompChatClient`)
- **Cấu hình SDK:** `minSdk 26`, `targetSdk 36`, `compileSdk 37`

```text
app/src/main/java/com/studywithme/android/
├── core/
│   ├── navigation/   # Quy tắc ẩn/hiện header & bottom bar theo destination
│   ├── network/      # ApiResponse, PageResponse, AuthInterceptor, ApiErrorParser, StompChatClient
│   ├── storage/      # TokenManager (SharedPreferences lưu JWT & thông tin học viên)
│   └── ui/           # UiState, NetworkImageLoader, UiComponentHelper
├── di/               # NetworkModule (Retrofit, OkHttpClient, TokenManager, StompChatClient)
└── feature/
    ├── auth/         # Đăng nhập, Đăng ký, Check email
    ├── home/         # Trang chủ (Banner, Danh mục, Gia sư tiêu biểu, Khóa học nổi bật)
    ├── tutor/        # Tìm gia sư, Chi tiết gia sư, Đặt lịch 1-1
    ├── payment/      # Checkout & PayOS WebView
    ├── course/       # Lớp của tôi, Chi tiết khóa học, Phòng học Video LMS
    ├── chat/         # Danh sách cuộc trò chuyện & Phòng chat realtime
    ├── notification/ # Thông báo học viên
    └── profile/      # Tài khoản, Sửa hồ sơ, Đổi mật khẩu, Lịch sử đơn hàng
```

---

## Các nhóm API kết nối với Backend Web

Mặc định bản debug trỏ về `http://10.0.2.2:8080/` và `ws://10.0.2.2:8080/ws-chat` (trong `app/build.gradle.kts`):

| Phân hệ | Endpoint chính |
|---|---|
| **Auth** | `POST /api/auth/dang-nhap`, `POST /api/auth/dang-ky`, `GET /api/auth/check-email`, `GET /api/auth/me` |
| **Public** | `GET /api/public/banners`, `/danh-muc/noi-bat`, `/khoa-hoc/noi-bat`, `/khoa-hoc/{slug}`, `/giang-vien/tieu-bieu`, `/giang-vien`, `/giang-vien/{id}`, `/lop-hoc`, `/khoa-hoc`, `/gia-su/{id}/lich-day` |
| **Đặt lịch 1-1** | `GET/POST /api/hoc-vien/dat-lich-1k1`, `PUT .../huy`, `POST .../thanh-toan-payos`, `POST .../thanh-toan-ky-quy-ngay`, `POST .../danh-gia` |
| **Khóa học & Đơn hàng** | `GET /api/hoc-vien/khoa-hoc`, `GET /api/hoc-vien/hoc-tap/{slug}`, `POST /api/hoc-vien/tien-do`, `GET /api/hoc-vien/don-hang` |
| **Thanh toán** | `POST /api/payment/tao-don-hang`, `GET /api/payment/kiem-tra/{orderCode}` |
| **Chat & Thông báo** | `/api/chat/conversations/**`, `POST /api/chat/messages`, `/api/notifications/**`, WebSocket STOMP `/ws-chat` |
| **Hồ sơ** | `GET /api/profile/me`, `PUT /api/profile/cap-nhat`, `POST /api/profile/doi-mat-khau` |

---

## Hướng dẫn chạy dự án

### 1. Yêu cầu môi trường
- Android Studio (JDK 11+ để build Android) và một máy ảo AVD (API 26–37) hoặc thiết bị thật.
- Backend web **StudyWithMe** đang chạy ở cổng `8080` cùng SQL Server (và MongoDB ở cổng `27017` nếu muốn dùng tính năng nhắn tin realtime).

### 2. Chạy ứng dụng
1. Khởi động backend web `StudyWithMe` (`run.bat` hoặc `.\gradlew.bat bootRun`).
2. Mở thư mục `StudyWithMe-Android` trong Android Studio và nhấn **Run**, hoặc build trực tiếp bằng terminal:

```powershell
# Build file APK debug
.\gradlew.bat assembleDebug
```

> **Lưu ý cấu hình mạng:** Trên Android Emulator, `10.0.2.2` tự động map về `localhost` của máy tính. Mình giữ `targetSdk = 36` để tránh cơ chế Local Network Protection của Android 17 chặn request cục bộ tới `10.0.2.2:8080`. Nếu chạy trên điện thoại thật cùng mạng Wi-Fi, đổi `API_BASE_URL` và `WS_CHAT_URL` trong `app/build.gradle.kts` sang IP LAN của máy chạy backend.

---

## Kiểm thử (Testing)

Mình chia kiểm thử thành 2 lớp tách biệt để dễ chạy cả khi có lẫn không có server:

```powershell
# Chạy kiểm tra Lint và toàn bộ 22 JVM Unit Tests (~0.5s)
.\gradlew.bat lintDebug testDebugUnitTest

# Chạy bộ Instrumented UI & Live E2E Tests trên Emulator đang bật
.\gradlew.bat connectedDebugAndroidTest
```

- **Unit tests (`22 tests`):** kiểm tra DTO/JSON contract (`AuthLogicTest`, `HomeModelsTest`), lọc/sắp xếp & tính khung giờ đặt lịch (`TutorSearchFilterTest`), parser khung STOMP 1.2, tách `orderCode` PayOS, escape HTML iframe và kiểm tra URL an toàn (`WbsFeaturesUnitTest`).
- **UI tests offline (`HomeScreenUiTest`):** kiểm tra giao diện 5 tab, lọc/sắp xếp, khoảng giá tự chọn & validation form Đăng nhập/Đăng ký mà không phụ thuộc backend.
- **E2E tests live (`FullFeatureE2ETest`):** tự chạy khi `localhost:8080` đang bật (tự skip nếu server tắt), test xuyên suốt từ đăng ký tài khoản thật, check trùng email, đăng nhập JWT, đồng bộ trang chủ, tạo & hủy ca 1-1, tải khóa học/thông báo, sửa hồ sơ, đổi mật khẩu và đăng nhập lại bằng mật khẩu mới.

---

## Tiến độ triển khai (WBS)

- [x] **WBS 1:** Thiết kế hệ thống giao diện Material 3, logo thương hiệu và khung 5 tab chính
- [x] **WBS 2:** Chuẩn hóa tầng Network (`PageResponse`, `ApiErrorParser`), xác thực JWT & xử lý hết hạn `401`
- [x] **WBS 3:** Tích hợp Public API thật cho Trang chủ (gồm Khóa học nổi bật), Tìm gia sư & Chi tiết gia sư
- [x] **WBS 4:** Đặt lịch 1-kèm-1 & Thanh toán VietQR PayOS (Checkout + PayOS WebView)
- [x] **WBS 5:** Đồng bộ Lớp của tôi, Chi tiết khóa học & Phòng học Video LMS
- [x] **WBS 6:** Nhắn tin Realtime (REST + STOMP 1.2 WebSocket) & Thông báo
- [x] **WBS 7:** Đồng bộ Hồ sơ cá nhân, Chỉnh sửa hồ sơ, Đổi mật khẩu, Lịch sử đơn hàng & Tối ưu bộ kiểm thử E2E

### Một vài lưu ý khi dùng thử
- Tính năng **Chat realtime** cần dịch vụ MongoDB đang chạy ở máy chủ backend; nếu MongoDB chưa bật, app sẽ báo trạng thái tạm ngưng nhẹ nhàng thay vì crash.
- Giao dịch chuyển khoản thật qua **VietQR PayOS** yêu cầu cấu hình khóa `PAYOS_*` hợp lệ trong file `.env` phía backend.
