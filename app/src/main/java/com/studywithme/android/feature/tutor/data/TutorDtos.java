package com.studywithme.android.feature.tutor.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;
import com.studywithme.android.feature.home.data.HomeModels;
import com.studywithme.android.feature.tutor.ui.TutorSearchAdapter;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DTOs matching StudyWithMe Spring Boot PublicApiController & StudentDatLichApiController.
 */
public final class TutorDtos {

    private TutorDtos() {
    }

    public static class TutorUserDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("hoTen")
        @Nullable
        public String hoTen;
        @SerializedName("anhDaiDien")
        @Nullable
        public String anhDaiDien;
    }

    public static class CertificateDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("loaiChungChi")
        @Nullable
        public String loaiChungChi;
        @SerializedName("tenChungChi")
        @Nullable
        public String tenChungChi;
        @SerializedName("diemSoHoacXepLoai")
        @Nullable
        public String diemSoHoacXepLoai;
        @SerializedName("noiCap")
        @Nullable
        public String noiCap;
        @SerializedName("trangThaiXacThuc")
        @Nullable
        public String trangThaiXacThuc;
    }

    public static class TutorProfileDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("nguoiDung")
        @Nullable
        public TutorUserDto nguoiDung;
        @SerializedName("tieuDeChuyenMon")
        @Nullable
        public String tieuDeChuyenMon;
        @SerializedName("gioiThieuBanThan")
        @Nullable
        public String gioiThieuBanThan;
        @SerializedName("linkVideoDayThu")
        @Nullable
        public String linkVideoDayThu;
        @SerializedName("trangThaiDuyet")
        @Nullable
        public String trangThaiDuyet;
        @SerializedName("danhSachChungChi")
        @Nullable
        public List<CertificateDto> danhSachChungChi;
        @SerializedName("giaThapNhat")
        @Nullable
        public BigDecimal giaThapNhat;
        @SerializedName("lichTrongGanNhat")
        @Nullable
        public String lichTrongGanNhat;
        @SerializedName("soLopDangMo")
        @Nullable
        public Integer soLopDangMo;
    }

    public static class SimpleCategoryDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tenDanhMuc")
        @Nullable
        public String tenDanhMuc;
    }

    public static class OnlineClassDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tieuDeLop")
        @Nullable
        public String tieuDeLop;
        @SerializedName("moTaLop")
        @Nullable
        public String moTaLop;
        @SerializedName("siSoToiDa")
        @Nullable
        public Integer siSoToiDa;
        @SerializedName("hocPhiMoiHocVien")
        @Nullable
        public BigDecimal hocPhiMoiHocVien;
        @SerializedName("lichHocTrongTuan")
        @Nullable
        public String lichHocTrongTuan;
        @SerializedName("trangThai")
        @Nullable
        public String trangThai;
        @SerializedName("danhMuc")
        @Nullable
        public SimpleCategoryDto danhMuc;
    }

    public static class ScheduleSlotDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("giangVienId")
        @Nullable
        public Long giangVienId;
        @SerializedName("tenGiangVien")
        @Nullable
        public String tenGiangVien;
        @SerializedName("thuTrongTuan")
        @Nullable
        public String thuTrongTuan;
        @SerializedName("thuTrongTuanMoTa")
        @Nullable
        public String thuTrongTuanMoTa;
        @SerializedName("gioBatDau")
        @Nullable
        public String gioBatDau;
        @SerializedName("gioKetThuc")
        @Nullable
        public String gioKetThuc;
        @SerializedName("loaiLich")
        @Nullable
        public String loaiLich;
        @SerializedName("trangThai")
        @Nullable
        public String trangThai;
        @SerializedName("hocPhiMoiGio")
        @Nullable
        public BigDecimal hocPhiMoiGio;
        @SerializedName("ghiChu")
        @Nullable
        public String ghiChu;

        @NonNull
        public String displayLabel() {
            String day = (thuTrongTuanMoTa != null && !thuTrongTuanMoTa.trim().isEmpty())
                    ? thuTrongTuanMoTa.trim()
                    : formatDayEnum(thuTrongTuan);
            String start = shortTime(gioBatDau);
            String end = shortTime(gioKetThuc);
            return day + " • " + start + " - " + end;
        }
    }

    public static class TutorCourseDto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("tieuDe")
        @Nullable
        public String tieuDe;
        @SerializedName("duongDanSlug")
        @Nullable
        public String duongDanSlug;
        @SerializedName("anhDaiDienKhoaHoc")
        @Nullable
        public String anhDaiDienKhoaHoc;
        @SerializedName("giaGoc")
        @Nullable
        public BigDecimal giaGoc;
        @SerializedName("giaKhuyenMai")
        @Nullable
        public BigDecimal giaKhuyenMai;
        @SerializedName("tongSoHocVien")
        @Nullable
        public Integer tongSoHocVien;
        @SerializedName("diemDanhGiaTrungBinh")
        @Nullable
        public BigDecimal diemDanhGiaTrungBinh;
        @SerializedName("trinhDo")
        @Nullable
        public String trinhDo;
    }

    public static class BookingCreateRequest {
        @SerializedName("giangVienId")
        public final long giangVienId;
        @SerializedName("monHocId")
        @Nullable
        public final Long monHocId;
        @SerializedName("lichDayId")
        @Nullable
        public final Long lichDayId;
        @SerializedName("thoiGianBatDau")
        @NonNull
        public final String thoiGianBatDau;
        @SerializedName("thoiGianKetThuc")
        @NonNull
        public final String thoiGianKetThuc;
        @SerializedName("hocPhiCaHoc")
        @NonNull
        public final BigDecimal hocPhiCaHoc;
        @SerializedName("ghiChuHocVien")
        @Nullable
        public final String ghiChuHocVien;

        public BookingCreateRequest(
                long giangVienId,
                @Nullable Long monHocId,
                @Nullable Long lichDayId,
                @NonNull String thoiGianBatDau,
                @NonNull String thoiGianKetThuc,
                @NonNull BigDecimal hocPhiCaHoc,
                @Nullable String ghiChuHocVien
        ) {
            this.giangVienId = giangVienId;
            this.monHocId = monHocId;
            this.lichDayId = lichDayId;
            this.thoiGianBatDau = thoiGianBatDau;
            this.thoiGianKetThuc = thoiGianKetThuc;
            this.hocPhiCaHoc = hocPhiCaHoc;
            this.ghiChuHocVien = ghiChuHocVien;
        }
    }

    public static class Booking1k1Dto {
        @SerializedName("id")
        @Nullable
        public Long id;
        @SerializedName("maDatLich")
        @Nullable
        public String maDatLich;
        @SerializedName("giangVienId")
        @Nullable
        public Long giangVienId;
        @SerializedName("tenGiangVien")
        @Nullable
        public String tenGiangVien;
        @SerializedName("avatarGiangVien")
        @Nullable
        public String avatarGiangVien;
        @SerializedName("tieuDeChuyenMonGiangVien")
        @Nullable
        public String tieuDeChuyenMonGiangVien;
        @SerializedName("tenMonHoc")
        @Nullable
        public String tenMonHoc;
        @SerializedName("thoiGianBatDau")
        @Nullable
        public String thoiGianBatDau;
        @SerializedName("thoiGianKetThuc")
        @Nullable
        public String thoiGianKetThuc;
        @SerializedName("hocPhiCaHoc")
        @Nullable
        public BigDecimal hocPhiCaHoc;
        @SerializedName("trangThai")
        @Nullable
        public String trangThai;
        @SerializedName("trangThaiMoTa")
        @Nullable
        public String trangThaiMoTa;
        @SerializedName("linkPhongHoc")
        @Nullable
        public String linkPhongHoc;
        @SerializedName("ghiChuHocVien")
        @Nullable
        public String ghiChuHocVien;
        @SerializedName("lyDoHuy")
        @Nullable
        public String lyDoHuy;
        @SerializedName("orderCodePayos")
        @Nullable
        public Long orderCodePayos;
        @SerializedName("danhGiaSao")
        @Nullable
        public Integer danhGiaSao;
        @SerializedName("nhanXetHocVien")
        @Nullable
        public String nhanXetHocVien;
    }

    public static class ReviewBookingRequest {
        @SerializedName("soSao")
        public final int soSao;
        @SerializedName("nhanXet")
        @NonNull
        public final String nhanXet;

        public ReviewBookingRequest(int soSao, @NonNull String nhanXet) {
            this.soSao = soSao;
            this.nhanXet = nhanXet;
        }
    }

    @NonNull
    public static List<TutorSearchAdapter.TutorCardModel> mapTutorProfilesToCards(
            @Nullable List<TutorProfileDto> profiles,
            @NonNull Map<Long, BigDecimal> lowestFeeByTutorId,
            @NonNull Map<Long, String> nextSlotByTutorId
    ) {
        if (profiles == null || profiles.isEmpty()) {
            return TutorSearchAdapter.sampleTutors();
        }
        List<TutorSearchAdapter.TutorCardModel> result = new ArrayList<>();
        for (int i = 0; i < profiles.size(); i++) {
            TutorProfileDto p = profiles.get(i);
            if (p == null || p.id == null) {
                continue;
            }
            String name = (p.nguoiDung != null && p.nguoiDung.hoTen != null && !p.nguoiDung.hoTen.trim().isEmpty())
                    ? p.nguoiDung.hoTen.trim()
                    : "Gia sư StudyWithMe";
            String avatar = p.nguoiDung != null ? p.nguoiDung.anhDaiDien : null;
            String specialty = (p.tieuDeChuyenMon != null && !p.tieuDeChuyenMon.trim().isEmpty())
                    ? p.tieuDeChuyenMon.trim()
                    : "Giảng viên kiểm duyệt";
            String bio = p.gioiThieuBanThan != null ? p.gioiThieuBanThan.trim() : "";

            List<String> certTags = new ArrayList<>();
            if (p.danhSachChungChi != null) {
                for (CertificateDto c : p.danhSachChungChi) {
                    if (c != null && c.tenChungChi != null && !c.tenChungChi.trim().isEmpty()) {
                        certTags.add(c.tenChungChi.trim());
                    }
                }
            }
            String[] specParts = specialty.split("[|•,/\\-–]+");
            String tag1 = specParts.length > 0 && !specParts[0].trim().isEmpty()
                    ? truncate(specParts[0].trim(), 24)
                    : "Gia sư 1-1";
            String tag2 = specParts.length > 1 && !specParts[1].trim().isEmpty()
                    ? truncate(specParts[1].trim(), 24)
                    : (!certTags.isEmpty() ? truncate(certTags.get(0), 24) : "Lộ trình cá nhân");
            String tag3 = certTags.size() > 1
                    ? truncate(certTags.get(1), 24)
                    : (bio.isEmpty() ? "Kèm 1-kèm-1" : "Học trực tuyến");

            BigDecimal fee = lowestFeeByTutorId.get(p.id);
            int priceVal = (fee != null && fee.compareTo(BigDecimal.ZERO) > 0) ? fee.intValue() : 30000;
            String priceText = (fee != null && fee.compareTo(BigDecimal.ZERO) > 0)
                    ? HomeModels.formatVnd(fee)
                    : "30.000đ";
            String nextSlot = nextSlotByTutorId.getOrDefault(p.id, "Đặt lịch linh hoạt");
            String subjectKey = inferSubjectKey(specialty + " " + bio + " " + String.join(" ", certTags));
            String badge = !certTags.isEmpty() ? truncate(certTags.get(0), 18) : "Đã xác thực";

            result.add(new TutorSearchAdapter.TutorCardModel(
                    p.id,
                    badge,
                    i % 2 == 0,
                    name,
                    specialty,
                    5.0,
                    "5.0 • Giảng viên kiểm duyệt",
                    tag1,
                    tag2,
                    tag3,
                    "1-kèm-1",
                    "Chứng chỉ",
                    certTags.isEmpty() ? "Đã duyệt" : certTags.size() + " bằng cấp",
                    nextSlot,
                    fee != null && fee.compareTo(BigDecimal.ZERO) > 0 ? "Học phí từ" : "Học phí dự kiến",
                    priceText,
                    priceVal,
                    subjectKey,
                    avatar
            ));
        }
        return result.isEmpty() ? TutorSearchAdapter.sampleTutors() : result;
    }

    /**
     * Computes next future ISO LocalDateTime pair [startIso, endIso] for a weekly schedule slot.
     */
    @NonNull
    public static String[] computeNextSlotIsoRange(@NonNull ScheduleSlotDto slot, @NonNull LocalDateTime now) {
        DayOfWeek targetDay = parseDayOfWeek(slot.thuTrongTuan);
        LocalTime startTime = parseLocalTime(slot.gioBatDau, LocalTime.of(19, 0));
        LocalTime endTime = parseLocalTime(slot.gioKetThuc, startTime.plusMinutes(90));
        if (!endTime.isAfter(startTime)) {
            endTime = startTime.plusMinutes(60);
        }

        LocalDate candidateDate = now.toLocalDate().with(TemporalAdjusters.nextOrSame(targetDay));
        LocalDateTime startDt = LocalDateTime.of(candidateDate, startTime);
        if (!startDt.isAfter(now.plusMinutes(15))) {
            startDt = startDt.plusWeeks(1);
        }
        LocalDateTime endDt = LocalDateTime.of(startDt.toLocalDate(), endTime);
        DateTimeFormatter iso = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        return new String[]{startDt.format(iso), endDt.format(iso)};
    }

    @NonNull
    public static String inferSubjectKey(@NonNull String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("toán") || lower.contains("math")) {
            return "Môn Toán";
        }
        if (lower.contains("ielts") || lower.contains("anh") || lower.contains("english") || lower.contains("toeic")) {
            return "Tiếng Anh / IELTS";
        }
        if (lower.contains("hóa") || lower.contains("chem")) {
            return "Hóa Học";
        }
        if (lower.contains("lý") || lower.contains("vật lý") || lower.contains("khtn")) {
            return "Vật Lý";
        }
        return "Khác";
    }

    @NonNull
    public static String shortTime(@Nullable String time) {
        if (time == null || time.trim().isEmpty()) {
            return "19:00";
        }
        String clean = time.trim();
        return clean.length() >= 5 ? clean.substring(0, 5) : clean;
    }

    @NonNull
    public static String formatIsoDateTime(@Nullable String iso) {
        if (iso == null || iso.trim().isEmpty()) {
            return "";
        }
        String clean = iso.trim();
        int tIdx = clean.indexOf('T');
        if (tIdx > 0 && clean.length() >= tIdx + 6) {
            String datePart = clean.substring(0, tIdx);
            String timePart = clean.substring(tIdx + 1, tIdx + 6);
            String[] ymd = datePart.split("-");
            if (ymd.length == 3) {
                return timePart + " • " + ymd[2] + "/" + ymd[1] + "/" + ymd[0];
            }
            return timePart + " • " + datePart;
        }
        return clean;
    }

    @NonNull
    private static DayOfWeek parseDayOfWeek(@Nullable String thu) {
        if (thu == null) {
            return DayOfWeek.MONDAY;
        }
        switch (thu.trim().toUpperCase(Locale.ROOT)) {
            case "THU_BA":
                return DayOfWeek.TUESDAY;
            case "THU_TU":
                return DayOfWeek.WEDNESDAY;
            case "THU_NAM":
                return DayOfWeek.THURSDAY;
            case "THU_SAU":
                return DayOfWeek.FRIDAY;
            case "THU_BAY":
                return DayOfWeek.SATURDAY;
            case "CHU_NHAT":
                return DayOfWeek.SUNDAY;
            case "THU_HAI":
            default:
                return DayOfWeek.MONDAY;
        }
    }

    @NonNull
    private static String formatDayEnum(@Nullable String thu) {
        if (thu == null) {
            return "Lịch rảnh";
        }
        switch (thu.trim().toUpperCase(Locale.ROOT)) {
            case "THU_HAI":
                return "Thứ 2";
            case "THU_BA":
                return "Thứ 3";
            case "THU_TU":
                return "Thứ 4";
            case "THU_NAM":
                return "Thứ 5";
            case "THU_SAU":
                return "Thứ 6";
            case "THU_BAY":
                return "Thứ 7";
            case "CHU_NHAT":
                return "Chủ Nhật";
            default:
                return thu;
        }
    }

    @NonNull
    private static LocalTime parseLocalTime(@Nullable String raw, @NonNull LocalTime fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            return LocalTime.parse(raw.trim());
        } catch (Exception ignored) {
            try {
                return LocalTime.parse(shortTime(raw));
            } catch (Exception ignored2) {
                return fallback;
            }
        }
    }

    @NonNull
    private static String truncate(@NonNull String s, int max) {
        return s.length() > max ? s.substring(0, max - 1).trim() + "…" : s;
    }
}
