package com.studywithme.android.feature.chat.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * DTOs matching StudyWithMe Spring Boot ChatApiController (/api/chat/**).
 */
public final class ChatDtos {

    private ChatDtos() {
    }

    public static class ConversationDto {
        @SerializedName("id")
        @Nullable
        public String id;
        @SerializedName("doiPhuongId")
        @Nullable
        public Long doiPhuongId;
        @SerializedName("tenDoiPhuong")
        @Nullable
        public String tenDoiPhuong;
        @SerializedName("avatarDoiPhuong")
        @Nullable
        public String avatarDoiPhuong;
        @SerializedName("tinNhanCuoi")
        @Nullable
        public String tinNhanCuoi;
        @SerializedName("thoiGianTinNhanCuoi")
        @Nullable
        public String thoiGianTinNhanCuoi;
        @SerializedName("soTinChuaDoc")
        public int soTinChuaDoc;
    }

    public static class MessageDto {
        @SerializedName("id")
        @Nullable
        public String id;
        @SerializedName("cuocTroChuyenId")
        @Nullable
        public String cuocTroChuyenId;
        @SerializedName("nguoiGuiId")
        @Nullable
        public Long nguoiGuiId;
        @SerializedName("tenNguoiGui")
        @Nullable
        public String tenNguoiGui;
        @SerializedName("avatarNguoiGui")
        @Nullable
        public String avatarNguoiGui;
        @SerializedName("nguoiNhanId")
        @Nullable
        public Long nguoiNhanId;
        @SerializedName("noiDung")
        @Nullable
        public String noiDung;
        @SerializedName("loaiTinNhan")
        @Nullable
        public String loaiTinNhan;
        @SerializedName("daDoc")
        public boolean daDoc;
        @SerializedName("thoiGianGui")
        @Nullable
        public String thoiGianGui;
        @SerializedName("laTinNhanCuaToi")
        public boolean laTinNhanCuaToi;
    }

    public static class SendMessageRequest {
        @SerializedName("nguoiNhanId")
        public final long nguoiNhanId;
        @SerializedName("noiDung")
        @NonNull
        public final String noiDung;
        @SerializedName("loaiTinNhan")
        @NonNull
        public final String loaiTinNhan = "VAN_BAN";

        public SendMessageRequest(long receiverId, @NonNull String content) {
            this.nguoiNhanId = receiverId;
            this.noiDung = content.trim();
        }
    }

    @NonNull
    public static String shortTimestamp(@Nullable String iso) {
        if (iso == null || iso.trim().isEmpty()) {
            return "";
        }
        String s = iso.trim();
        int t = s.indexOf('T');
        if (t > 0 && s.length() >= t + 6) {
            return s.substring(t + 1, t + 6);
        }
        return s.length() > 10 ? s.substring(0, 10) : s;
    }
}
