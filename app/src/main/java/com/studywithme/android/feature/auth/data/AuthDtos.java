package com.studywithme.android.feature.auth.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Request/Response DTOs and validation matching StudyWithMe Spring Boot AuthController.
 */
public final class AuthDtos {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,63}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,11}$");

    private AuthDtos() {
    }

    public static class LoginRequest {
        @SerializedName("email")
        public final String email;

        @SerializedName("matKhau")
        public final String matKhau;

        public LoginRequest(@NonNull String email, @NonNull String password) {
            this.email = email.trim().toLowerCase();
            this.matKhau = password;
        }
    }

    public static class RegisterRequest {
        @SerializedName("hoTen")
        public final String hoTen;

        @SerializedName("email")
        public final String email;

        @SerializedName("matKhau")
        public final String matKhau;

        @SerializedName("soDienThoai")
        @Nullable
        public final String soDienThoai;

        @SerializedName("dangKyLamGiangVien")
        public final boolean dangKyLamGiangVien;

        public RegisterRequest(
                @NonNull String fullName,
                @NonNull String email,
                @NonNull String password,
                @Nullable String phone
        ) {
            this.hoTen = fullName.trim();
            this.email = email.trim().toLowerCase();
            this.matKhau = password;
            String normalizedPhone = phone != null ? phone.trim() : "";
            this.soDienThoai = normalizedPhone.isEmpty() ? null : normalizedPhone;
            this.dangKyLamGiangVien = false;
        }
    }

    public static class AuthData {
        @SerializedName("tokenType")
        @Nullable
        public String tokenType;

        @SerializedName(value = "accessToken", alternate = {"token"})
        @Nullable
        public String accessToken;

        @SerializedName(value = "id", alternate = {"userId"})
        @Nullable
        public Long id;

        @SerializedName("email")
        @Nullable
        public String email;

        @SerializedName("hoTen")
        @Nullable
        public String hoTen;

        @SerializedName("anhDaiDien")
        @Nullable
        public String anhDaiDien;

        @SerializedName("danhSachVaiTro")
        @Nullable
        public List<String> danhSachVaiTro;

        @Nullable
        public String getPrimaryRole() {
            if (danhSachVaiTro == null || danhSachVaiTro.isEmpty()) {
                return "ROLE_HOC_VIEN";
            }
            return danhSachVaiTro.get(0);
        }

        @Nullable
        public String getUserIdAsString() {
            return id != null ? String.valueOf(id) : null;
        }
    }

    public static class CheckEmailData {
        @SerializedName("exists")
        public boolean exists;

        @SerializedName("available")
        public boolean available;

        @SerializedName("email")
        @Nullable
        public String email;
    }

    @Nullable
    public static String validateLogin(@Nullable String email, @Nullable String password) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (normalizedEmail.isEmpty()) {
            return "Email không được để trống";
        }
        if (normalizedEmail.length() < 5 || normalizedEmail.length() > 50
                || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            return "Email không đúng định dạng chuẩn (VD: user@example.com)";
        }
        String pwd = password == null ? "" : password;
        if (pwd.isEmpty()) {
            return "Mật khẩu không được để trống";
        }
        if (pwd.length() > 32) {
            return "Mật khẩu không được vượt quá 32 ký tự";
        }
        return null;
    }

    @Nullable
    public static String validateRegister(
            @Nullable String fullName,
            @Nullable String email,
            @Nullable String phone,
            @Nullable String password,
            @Nullable String confirmPassword
    ) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.length() < 2 || name.length() > 50) {
            return "Họ và tên phải từ 2 đến 50 ký tự";
        }
        String emailErr = validateLogin(email, "placeholder");
        if (emailErr != null) {
            return emailErr;
        }
        String normalizedPhone = phone == null ? "" : phone.trim();
        if (!normalizedPhone.isEmpty() && !PHONE_PATTERN.matcher(normalizedPhone).matches()) {
            return "Số điện thoại phải gồm 10 đến 11 chữ số";
        }
        String pwd = password == null ? "" : password;
        if (pwd.length() < 6 || pwd.length() > 32) {
            return "Mật khẩu phải từ 6 đến 32 ký tự";
        }
        if (!pwd.equals(confirmPassword == null ? "" : confirmPassword)) {
            return "Mật khẩu xác nhận không khớp";
        }
        return null;
    }
}
