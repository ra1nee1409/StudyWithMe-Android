package com.studywithme.android.feature.notification.data;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * DTO matching StudyWithMe Spring Boot ThongBaoDto (/api/notifications/**).
 */
public final class NotificationDtos {

    private NotificationDtos() {
    }

    public static class NotificationDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tieuDe")
        @Nullable
        public String tieuDe;
        @SerializedName("noiDung")
        @Nullable
        public String noiDung;
        @SerializedName("loaiThongBao")
        @Nullable
        public String loaiThongBao;
        @SerializedName("duongDanLienKet")
        @Nullable
        public String duongDanLienKet;
        @SerializedName("daDoc")
        @Nullable
        public Boolean daDoc;
        @SerializedName("thoiGianTao")
        @Nullable
        public String thoiGianTao;
        @SerializedName("thoiGianTaoFormatted")
        @Nullable
        public String thoiGianTaoFormatted;
    }
}
