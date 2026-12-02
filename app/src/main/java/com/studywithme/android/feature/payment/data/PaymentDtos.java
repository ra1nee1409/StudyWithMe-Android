package com.studywithme.android.feature.payment.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * DTOs matching StudyWithMe Spring Boot PaymentApiController (/api/payment/**).
 */
public final class PaymentDtos {

    private PaymentDtos() {
    }

    public static class CheckoutRequest {
        @SerializedName("courseIds")
        @NonNull
        public final List<Long> courseIds;

        @SerializedName("classIds")
        @NonNull
        public final List<Long> classIds;

        @SerializedName("paymentMethod")
        @NonNull
        public final String paymentMethod = "PAYOS";

        @SerializedName("ghiChu")
        @Nullable
        public final String ghiChu;

        public CheckoutRequest(
                @Nullable List<Long> courseIds,
                @Nullable List<Long> classIds,
                @Nullable String note
        ) {
            this.courseIds = courseIds != null ? courseIds : new ArrayList<>();
            this.classIds = classIds != null ? classIds : new ArrayList<>();
            this.ghiChu = (note != null && !note.trim().isEmpty()) ? note.trim() : null;
        }
    }

    public static class PaymentResultDto {
        @SerializedName("thanhCong")
        public boolean thanhCong;

        @SerializedName("maDonHang")
        @Nullable
        public String maDonHang;

        @SerializedName("maGiaoDich")
        @Nullable
        public String maGiaoDich;

        @SerializedName("soTien")
        @Nullable
        public BigDecimal soTien;

        @SerializedName("nganHang")
        @Nullable
        public String nganHang;

        @SerializedName("thoiGianThanhToan")
        @Nullable
        public String thoiGianThanhToan;

        @SerializedName("thongDiep")
        @Nullable
        public String thongDiep;

        @SerializedName("maLoi")
        @Nullable
        public String maLoi;

        @SerializedName("danhSachKhoaHoc")
        @Nullable
        public List<String> danhSachKhoaHoc;
    }

    public static boolean isSafeHttpUrl(@Nullable String url) {
        if (url == null) {
            return false;
        }
        String lower = url.trim().toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://");
    }

    /**
     * Extracts numeric orderCode from a PayOS return/callback URL query string, or returns null.
     */
    @Nullable
    public static Long extractOrderCodeFromUrl(@Nullable String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        int qIdx = url.indexOf('?');
        if (qIdx < 0 || qIdx + 1 >= url.length()) {
            return null;
        }
        String[] pairs = url.substring(qIdx + 1).split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && "orderCode".equalsIgnoreCase(kv[0].trim())) {
                try {
                    return Long.parseLong(kv[1].trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }
}
