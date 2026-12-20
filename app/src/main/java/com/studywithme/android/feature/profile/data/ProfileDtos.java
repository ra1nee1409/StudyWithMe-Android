package com.studywithme.android.feature.profile.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.regex.Pattern;

/**
 * DTOs and validators matching StudyWithMe Spring Boot ProfileApiController (/api/profile/**).
 */
public final class ProfileDtos {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,11}$");

    private ProfileDtos() {
    }

    public static class ProfileDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("email")
        @Nullable
        public String email;
        @SerializedName("hoTen")
        @Nullable
        public String hoTen;
        @SerializedName("soDienThoai")
        @Nullable
        public String soDienThoai;
        @SerializedName("anhDaiDien")
        @Nullable
        public String anhDaiDien;
        @SerializedName("trangThai")
        @Nullable
        public String trangThai;
        // /api/profile/me returns Set<VaiTro> objects, so use List<Object> to avoid String-only deserialization failure
        @SerializedName("danhSachVaiTro")
        @Nullable
        public List<Object> danhSachVaiTro;
    }

    public static class UpdateProfileRequest {
        @SerializedName("hoTen")
        @NonNull
        public final String hoTen;
        @SerializedName("soDienThoai")
        @Nullable
        public final String soDienThoai;
        @SerializedName("anhDaiDien")
        @Nullable
        public final String anhDaiDien;

        public UpdateProfileRequest(
                @NonNull String fullName,
                @Nullable String phone,
                @Nullable String avatarUrl
        ) {
            this.hoTen = fullName.trim();
            String p = phone != null ? phone.trim() : "";
            this.soDienThoai = p.isEmpty() ? null : p;
            String a = avatarUrl != null ? avatarUrl.trim() : "";
            this.anhDaiDien = a.isEmpty() ? null : a;
        }
    }

    public static class ChangePasswordRequest {
        @SerializedName("matKhauHienTai")
        @NonNull
        public final String matKhauHienTai;
        @SerializedName("matKhauMoi")
        @NonNull
        public final String matKhauMoi;
        @SerializedName("xacNhanMatKhau")
        @NonNull
        public final String xacNhanMatKhau;

        public ChangePasswordRequest(
                @NonNull String currentPassword,
                @NonNull String newPassword,
                @NonNull String confirmPassword
        ) {
            this.matKhauHienTai = currentPassword;
            this.matKhauMoi = newPassword;
            this.xacNhanMatKhau = confirmPassword;
        }
    }

    @Nullable
    public static String validateUpdateProfile(@Nullable String fullName, @Nullable String phone) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty()) {
            return "Họ và tên không được để trống";
        }
        if (name.length() < 2 || name.length() > 50) {
            return "Họ và tên phải từ 2 đến 50 ký tự";
        }
        String p = phone == null ? "" : phone.trim();
        if (!p.isEmpty() && !PHONE_PATTERN.matcher(p).matches()) {
            return "Số điện thoại phải gồm 10 đến 11 chữ số";
        }
        return null;
    }

    @Nullable
    public static String validateChangePassword(
            @Nullable String currentPassword,
            @Nullable String newPassword,
            @Nullable String confirmPassword
    ) {
        String cur = currentPassword == null ? "" : currentPassword;
        String next = newPassword == null ? "" : newPassword;
        String conf = confirmPassword == null ? "" : confirmPassword;
        if (cur.isEmpty()) {
            return "Vui lòng nhập mật khẩu hiện tại";
        }
        if (cur.length() > 32) {
            return "Mật khẩu hiện tại không được vượt quá 32 ký tự";
        }
        if (next.length() < 6 || next.length() > 32) {
            return "Mật khẩu mới phải từ 6 đến 32 ký tự";
        }
        if (next.equals(cur)) {
            return "Mật khẩu mới phải khác mật khẩu hiện tại";
        }
        if (!next.equals(conf)) {
            return "Mật khẩu xác nhận không khớp";
        }
        return null;
    }
}
