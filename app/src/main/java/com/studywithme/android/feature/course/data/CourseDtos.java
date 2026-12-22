package com.studywithme.android.feature.course.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * DTOs matching StudyWithMe Spring Boot PublicApiController & StudentApiController.
 */
public final class CourseDtos {

    private CourseDtos() {
    }

    public static class SimpleCategoryDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tenDanhMuc")
        @Nullable
        public String tenDanhMuc;
    }

    public static class LessonDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tieuDeBaiHoc")
        @Nullable
        public String tieuDeBaiHoc;
        @SerializedName("linkVideo")
        @Nullable
        public String linkVideo;
        @SerializedName("thoiLuongGiay")
        @Nullable
        public Integer thoiLuongGiay;
        @SerializedName("choPhepHocThu")
        @Nullable
        public Boolean choPhepHocThu;
        @SerializedName("thuTuSapXep")
        @Nullable
        public Integer thuTuSapXep;
    }

    public static class ChapterDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tieuDeChuong")
        @Nullable
        public String tieuDeChuong;
        @SerializedName("thuTuSapXep")
        @Nullable
        public Integer thuTuSapXep;
        @SerializedName("danhSachBaiHoc")
        @Nullable
        public List<LessonDto> danhSachBaiHoc;
    }

    public static class CourseDetailDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tieuDe")
        @Nullable
        public String tieuDe;
        @SerializedName("duongDanSlug")
        @Nullable
        public String duongDanSlug;
        @SerializedName("moTaChiTiet")
        @Nullable
        public String moTaChiTiet;
        @SerializedName("anhDaiDienKhoaHoc")
        @Nullable
        public String anhDaiDienKhoaHoc;
        @SerializedName("giaGoc")
        @Nullable
        public BigDecimal giaGoc;
        @SerializedName("giaKhuyenMai")
        @Nullable
        public BigDecimal giaKhuyenMai;
        @SerializedName("trinhDo")
        @Nullable
        public String trinhDo;
        @SerializedName("thePhanLoai")
        @Nullable
        public String thePhanLoai;
        @SerializedName("tongSoHocVien")
        @Nullable
        public Integer tongSoHocVien;
        @SerializedName("diemDanhGiaTrungBinh")
        @Nullable
        public BigDecimal diemDanhGiaTrungBinh;
        @SerializedName("tongSoDanhGia")
        @Nullable
        public Integer tongSoDanhGia;
        @SerializedName("danhMuc")
        @Nullable
        public SimpleCategoryDto danhMuc;
        @SerializedName("danhSachChuongHoc")
        @Nullable
        public List<ChapterDto> danhSachChuongHoc;

        @NonNull
        public BigDecimal getEffectivePrice() {
            if (giaKhuyenMai != null && giaKhuyenMai.compareTo(BigDecimal.ZERO) >= 0) {
                return giaKhuyenMai;
            }
            return giaGoc != null ? giaGoc : BigDecimal.ZERO;
        }
    }

    public static class EnrolledCourseDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("khoaHocId")
        @Nullable
        public Long khoaHocId;
        @SerializedName("tieuDe")
        @Nullable
        public String tieuDe;
        @SerializedName("duongDanSlug")
        @Nullable
        public String duongDanSlug;
        @SerializedName("anhDaiDien")
        @Nullable
        public String anhDaiDien;
        @SerializedName("tenDanhMuc")
        @Nullable
        public String tenDanhMuc;
        @SerializedName("tenGiangVien")
        @Nullable
        public String tenGiangVien;
        @SerializedName("phanTramTienDo")
        @Nullable
        public Integer phanTramTienDo;
        @SerializedName("ngayGhiDanh")
        @Nullable
        public String ngayGhiDanh;
    }

    public static class EnrolledClassDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("lopHocId")
        @Nullable
        public Long lopHocId;
        @SerializedName("tieuDeLop")
        @Nullable
        public String tieuDeLop;
        @SerializedName("lichHocTrongTuan")
        @Nullable
        public String lichHocTrongTuan;
        @SerializedName("linkPhongHoc")
        @Nullable
        public String linkPhongHoc;
        @SerializedName("tenDanhMuc")
        @Nullable
        public String tenDanhMuc;
        @SerializedName("tenGiangVien")
        @Nullable
        public String tenGiangVien;
        @SerializedName("trangThaiThamGia")
        @Nullable
        public String trangThaiThamGia;
    }

    public static class LearningRoomDto {
        @SerializedName("khoaHoc")
        @Nullable
        public CourseDetailDto khoaHoc;
        @SerializedName("danhSachChuongHoc")
        @Nullable
        public List<ChapterDto> danhSachChuongHoc;
        @SerializedName("baiHocHienTai")
        @Nullable
        public LessonDto baiHocHienTai;
        @SerializedName("baiHocTruoc")
        @Nullable
        public LessonDto baiHocTruoc;
        @SerializedName("baiHocTiepTheo")
        @Nullable
        public LessonDto baiHocTiepTheo;
        @SerializedName("tapHopBaiHocDaHoanThanh")
        @Nullable
        public Set<Long> tapHopBaiHocDaHoanThanh;
        @SerializedName("phanTramTienDo")
        @Nullable
        public Integer phanTramTienDo;
        @SerializedName("soBaiDaHoanThanh")
        @Nullable
        public Long soBaiDaHoanThanh;
        @SerializedName("tongSoBaiHoc")
        @Nullable
        public Long tongSoBaiHoc;
        @SerializedName("embedVideoUrl")
        @Nullable
        public String embedVideoUrl;

        @NonNull
        public Set<Long> safeCompletedIds() {
            return tapHopBaiHocDaHoanThanh != null ? tapHopBaiHocDaHoanThanh : new HashSet<>();
        }

        @NonNull
        public List<ChapterDto> safeChapters() {
            if (danhSachChuongHoc != null && !danhSachChuongHoc.isEmpty()) {
                return danhSachChuongHoc;
            }
            if (khoaHoc != null && khoaHoc.danhSachChuongHoc != null) {
                return khoaHoc.danhSachChuongHoc;
            }
            return new ArrayList<>();
        }
    }

    public static class LessonProgressRequest {
        @SerializedName("baiHocId")
        public final long baiHocId;
        @SerializedName("daHoanThanh")
        public final boolean daHoanThanh;
        @SerializedName("giayDungLai")
        public final int giayDungLai;

        public LessonProgressRequest(long baiHocId, boolean completed, int stopSeconds) {
            this.baiHocId = baiHocId;
            this.daHoanThanh = completed;
            this.giayDungLai = Math.max(0, stopSeconds);
        }
    }

    public static class CourseProgressResponse {
        @SerializedName("baiHocId")
        @Nullable
        public Long baiHocId;
        @SerializedName("daHoanThanh")
        @Nullable
        public Boolean daHoanThanh;
        @SerializedName("phanTramTienDo")
        @Nullable
        public Integer phanTramTienDo;
        @SerializedName("soBaiDaHoanThanh")
        @Nullable
        public Long soBaiDaHoanThanh;
        @SerializedName("tongSoBaiHoc")
        @Nullable
        public Long tongSoBaiHoc;
        @SerializedName("thongBao")
        @Nullable
        public String thongBao;
    }

    public static class OrderItemDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("loaiSanPham")
        @Nullable
        public String loaiSanPham;
        @SerializedName("sanPhamId")
        @Nullable
        public Long sanPhamId;
        @SerializedName("tenSanPham")
        @Nullable
        public String tenSanPham;
        @SerializedName("donGia")
        @Nullable
        public BigDecimal donGia;
    }

    public static class OrderDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("maDonHang")
        @Nullable
        public String maDonHang;
        @SerializedName("tongTienThanhToan")
        @Nullable
        public BigDecimal tongTienThanhToan;
        @SerializedName("phuongThucThanhToan")
        @Nullable
        public String phuongThucThanhToan;
        @SerializedName("trangThaiThanhToan")
        @Nullable
        public String trangThaiThanhToan;
        @SerializedName("ngayTaoDon")
        @Nullable
        public String ngayTaoDon;
        @SerializedName("orderCodePayos")
        @Nullable
        public Long orderCodePayos;
        @SerializedName("chiTiet")
        @Nullable
        public List<OrderItemDto> chiTiet;
    }

    @NonNull
    public static String formatDuration(@Nullable Integer seconds) {
        if (seconds == null || seconds <= 0) {
            return "Video";
        }
        int mins = seconds / 60;
        int secs = seconds % 60;
        return String.format(Locale.US, "%02d:%02d", mins, secs);
    }

    @NonNull
    public static String formatChapterTitle(int index, @Nullable String rawTitle) {
        String trimmed = rawTitle != null ? rawTitle.trim() : "";
        if (trimmed.isEmpty()) {
            return "Chương " + (index + 1);
        }
        if (trimmed.toLowerCase(Locale.ROOT).startsWith("chương ")) {
            return trimmed;
        }
        return "Chương " + (index + 1) + ": " + trimmed;
    }

    @NonNull
    public static String normalizeEmbedUrl(@Nullable String rawUrl) {
        if (rawUrl == null) {
            return "";
        }
        String trimmed = rawUrl.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
            return "";
        }
        String videoId = extractYouTubeVideoId(trimmed);
        if (videoId != null && !videoId.isEmpty()) {
            return "https://www.youtube.com/embed/" + videoId + "?rel=0&playsinline=1&modestbranding=1";
        }
        return trimmed;
    }

    @Nullable
    private static String extractYouTubeVideoId(@NonNull String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (!lower.contains("youtube.com") && !lower.contains("youtu.be") && !lower.contains("youtube-nocookie.com")) {
            return null;
        }
        String[] markers = {"/embed/", "youtu.be/", "/shorts/", "v="};
        for (String marker : markers) {
            int idx = url.indexOf(marker);
            if (idx >= 0) {
                String tail = url.substring(idx + marker.length());
                int end = tail.length();
                for (int i = 0; i < tail.length(); i++) {
                    char ch = tail.charAt(i);
                    if (ch == '&' || ch == '?' || ch == '#' || ch == '/' || Character.isWhitespace(ch)) {
                        end = i;
                        break;
                    }
                }
                String candidate = tail.substring(0, end);
                if (candidate.length() >= 8 && candidate.length() <= 20) {
                    return candidate;
                }
            }
        }
        return null;
    }

    @NonNull
    public static String buildEmbedHtml(@Nullable String embedUrl) {
        String normalized = normalizeEmbedUrl(embedUrl);
        if (normalized.isEmpty()) {
            return "";
        }
        String safeUrl = normalized
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        return "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1.0'></head>"
                + "<body style='margin:0;padding:0;background:#000;overflow:hidden;'>"
                + "<iframe width='100%' height='100%' style='position:fixed;top:0;left:0;width:100%;height:100%;border:0;' "
                + "src=\"" + safeUrl + "\" referrerpolicy='strict-origin-when-cross-origin' "
                + "allow='accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen' allowfullscreen></iframe>"
                + "</body></html>";
    }
}
