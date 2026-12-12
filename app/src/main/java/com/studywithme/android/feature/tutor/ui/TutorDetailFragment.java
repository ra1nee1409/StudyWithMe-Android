package com.studywithme.android.feature.tutor.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.NetworkImageLoader;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentTutorDetailBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.home.data.HomeModels;
import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.data.TutorRepository;

import java.math.BigDecimal;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TutorDetailFragment extends Fragment {

    private FragmentTutorDetailBinding binding;
    private TutorRepository repository;
    private TokenManager tokenManager;

    private long tutorId = 0L;
    private long tutorUserId = 0L;
    private String tutorName = "Gia sư StudyWithMe";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentTutorDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new TutorRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());

        Bundle args = getArguments();
        if (args != null) {
            tutorId = args.getLong("tutorId", 0L);
        }

        binding.btnTutorDetailBook.setOnClickListener(v -> openBooking(0L));
        binding.btnTutorDetailChat.setOnClickListener(v -> openChatWithTutor());

        if (tutorId <= 0L) {
            showError("Không tìm thấy mã giảng viên.");
            return;
        }
        loadTutorDetail();
    }

    private void loadTutorDetail() {
        binding.progressTutorDetail.setVisibility(View.VISIBLE);
        showError(null);

        repository.getTutorDetail(tutorId).enqueue(new Callback<ApiResponse<TutorDtos.TutorProfileDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<TutorDtos.TutorProfileDto>> call,
                    @NonNull Response<ApiResponse<TutorDtos.TutorProfileDto>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.progressTutorDetail.setVisibility(View.GONE);
                ApiResponse<TutorDtos.TutorProfileDto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    bindProfile(body.getData());
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể tải hồ sơ gia sư"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<TutorDtos.TutorProfileDto>> call, @NonNull Throwable t) {
                if (binding == null) {
                    return;
                }
                binding.progressTutorDetail.setVisibility(View.GONE);
                showError(ApiErrorParser.fromThrowable(t));
            }
        });

        repository.getTutorSchedule(tutorId).enqueue(new Callback<ApiResponse<List<TutorDtos.ScheduleSlotDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> call,
                    @NonNull Response<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<TutorDtos.ScheduleSlotDto>> body = response.body();
                List<TutorDtos.ScheduleSlotDto> slots = (response.isSuccessful() && body != null && body.isSuccess())
                        ? body.getData()
                        : null;
                bindScheduleSlots(slots);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> call, @NonNull Throwable t) {
                if (binding != null) {
                    bindScheduleSlots(null);
                }
            }
        });

        repository.getTutorClasses(tutorId).enqueue(new Callback<ApiResponse<List<TutorDtos.OnlineClassDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<TutorDtos.OnlineClassDto>>> call,
                    @NonNull Response<ApiResponse<List<TutorDtos.OnlineClassDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<TutorDtos.OnlineClassDto>> body = response.body();
                List<TutorDtos.OnlineClassDto> classes = (response.isSuccessful() && body != null && body.isSuccess())
                        ? body.getData()
                        : null;
                bindOnlineClasses(classes);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<TutorDtos.OnlineClassDto>>> call, @NonNull Throwable t) {
                if (binding != null) {
                    bindOnlineClasses(null);
                }
            }
        });

        repository.getTutorCourses(tutorId).enqueue(new Callback<ApiResponse<List<TutorDtos.TutorCourseDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<TutorDtos.TutorCourseDto>>> call,
                    @NonNull Response<ApiResponse<List<TutorDtos.TutorCourseDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<TutorDtos.TutorCourseDto>> body = response.body();
                List<TutorDtos.TutorCourseDto> courses = (response.isSuccessful() && body != null && body.isSuccess())
                        ? body.getData()
                        : null;
                bindCourses(courses);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<TutorDtos.TutorCourseDto>>> call, @NonNull Throwable t) {
                if (binding != null) {
                    bindCourses(null);
                }
            }
        });
    }

    private void bindProfile(@NonNull TutorDtos.TutorProfileDto profile) {
        if (profile.nguoiDung != null) {
            if (profile.nguoiDung.id != null) {
                tutorUserId = profile.nguoiDung.id;
            }
            if (profile.nguoiDung.hoTen != null && !profile.nguoiDung.hoTen.trim().isEmpty()) {
                tutorName = profile.nguoiDung.hoTen.trim();
            }
            if (profile.nguoiDung.anhDaiDien != null && !profile.nguoiDung.anhDaiDien.trim().isEmpty()) {
                NetworkImageLoader.load(binding.ivTutorDetailAvatar, profile.nguoiDung.anhDaiDien, R.drawable.ic_person);
            }
        }
        binding.tvTutorDetailName.setText(tutorName);
        binding.tvTutorDetailSpecialty.setText(
                profile.tieuDeChuyenMon != null && !profile.tieuDeChuyenMon.trim().isEmpty()
                        ? profile.tieuDeChuyenMon.trim()
                        : "Giảng viên chuyên môn StudyWithMe"
        );
        binding.tvTutorDetailBio.setText(
                profile.gioiThieuBanThan != null && !profile.gioiThieuBanThan.trim().isEmpty()
                        ? profile.gioiThieuBanThan.trim()
                        : "Đồng hành học tập 1-kèm-1 theo lộ trình cá nhân hóa."
        );
        bindCertificates(profile.danhSachChungChi);
    }

    private void bindCertificates(@Nullable List<TutorDtos.CertificateDto> certs) {
        binding.layoutTutorCerts.removeAllViews();
        if (certs == null || certs.isEmpty()) {
            binding.layoutTutorCerts.addView(emptyHint("Chưa cập nhật chứng chỉ công khai."));
            return;
        }
        for (TutorDtos.CertificateDto cert : certs) {
            if (cert == null) {
                continue;
            }
            String title = cert.tenChungChi != null ? cert.tenChungChi : "Chứng chỉ chuyên môn";
            String detail = "";
            if (cert.diemSoHoacXepLoai != null && !cert.diemSoHoacXepLoai.trim().isEmpty()) {
                detail += "Kết quả: " + cert.diemSoHoacXepLoai.trim();
            }
            if (cert.noiCap != null && !cert.noiCap.trim().isEmpty()) {
                detail += (detail.isEmpty() ? "" : " • ") + cert.noiCap.trim();
            }
            binding.layoutTutorCerts.addView(infoCard(title, detail.isEmpty() ? "Đã xác thực" : detail, null, null));
        }
    }

    private void bindScheduleSlots(@Nullable List<TutorDtos.ScheduleSlotDto> slots) {
        binding.layoutTutorSlots.removeAllViews();
        if (slots == null || slots.isEmpty()) {
            binding.layoutTutorSlots.addView(emptyHint("Gia sư chưa mở khung giờ cố định — bấm Đặt lịch 1-1 để gửi yêu cầu."));
            return;
        }
        for (TutorDtos.ScheduleSlotDto slot : slots) {
            if (slot == null) {
                continue;
            }
            String price = slot.hocPhiMoiGio != null && slot.hocPhiMoiGio.compareTo(BigDecimal.ZERO) > 0
                    ? HomeModels.formatVnd(slot.hocPhiMoiGio) + "/giờ"
                    : "Liên hệ";
            String subtitle = (slot.ghiChu != null && !slot.ghiChu.trim().isEmpty())
                    ? slot.ghiChu.trim()
                    : "Chạm để đặt khung giờ này";
            long slotId = slot.id != null ? slot.id : 0L;
            binding.layoutTutorSlots.addView(infoCard(slot.displayLabel(), subtitle, price, v -> openBooking(slotId)));
        }
    }

    private void bindOnlineClasses(@Nullable List<TutorDtos.OnlineClassDto> classes) {
        binding.layoutTutorClasses.removeAllViews();
        if (classes == null || classes.isEmpty()) {
            binding.layoutTutorClasses.addView(emptyHint("Hiện chưa có lớp nhóm trực tuyến đang mở đăng ký."));
            return;
        }
        for (TutorDtos.OnlineClassDto cls : classes) {
            if (cls == null) {
                continue;
            }
            binding.layoutTutorClasses.addView(buildOnlineClassCard(cls));
        }
    }

    @NonNull
    private View buildOnlineClassCard(@NonNull TutorDtos.OnlineClassDto cls) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (10 * dp);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card));
        card.setRadius(14 * dp);
        card.setCardElevation(2 * dp);
        card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        card.setStrokeWidth((int) dp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * dp);
        box.setPadding(pad, pad, pad, pad);

        LinearLayout badges = new LinearLayout(ctx);
        badges.setOrientation(LinearLayout.HORIZONTAL);
        badges.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView tvBadge = new TextView(ctx);
        tvBadge.setText("LỚP TRỰC TUYẾN • ĐANG MỞ");
        tvBadge.setTextSize(10f);
        tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_success));
        tvBadge.setBackgroundResource(R.drawable.bg_pill_chip);
        tvBadge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.accent_cyan_subtle)
        ));
        tvBadge.setPadding((int) (8 * dp), (int) (3 * dp), (int) (8 * dp), (int) (3 * dp));
        badges.addView(tvBadge);

        if (cls.danhMuc != null && cls.danhMuc.tenDanhMuc != null && !cls.danhMuc.tenDanhMuc.trim().isEmpty()) {
            TextView tvCat = new TextView(ctx);
            tvCat.setText(" • " + cls.danhMuc.tenDanhMuc.trim());
            tvCat.setTextSize(11f);
            tvCat.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
            badges.addView(tvCat);
        }
        box.addView(badges);

        String title = cls.tieuDeLop != null ? cls.tieuDeLop : "Lớp học trực tuyến";
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setPadding(0, (int) (6 * dp), 0, 0);
        box.addView(tvTitle);

        if (cls.moTaLop != null && !cls.moTaLop.trim().isEmpty()) {
            TextView tvDesc = new TextView(ctx);
            tvDesc.setText(cls.moTaLop.trim());
            tvDesc.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
            tvDesc.setTextSize(12f);
            tvDesc.setMaxLines(2);
            tvDesc.setPadding(0, (int) (4 * dp), 0, 0);
            box.addView(tvDesc);
        }

        String schedule = (cls.lichHocTrongTuan != null && !cls.lichHocTrongTuan.trim().isEmpty())
                ? cls.lichHocTrongTuan.trim()
                : "Lịch học linh hoạt qua Google Meet / Zoom";
        String capacity = cls.siSoToiDa != null && cls.siSoToiDa > 0
                ? ("Sĩ số tối đa " + cls.siSoToiDa + " học viên")
                : "Lớp nhóm tương tác 2 chiều";
        String meta = "Lịch: " + schedule + " • " + capacity;

        TextView tvMeta = new TextView(ctx);
        tvMeta.setText(meta);
        tvMeta.setTextColor(ContextCompat.getColor(ctx, R.color.primary));
        tvMeta.setTextSize(12f);
        tvMeta.setPadding(0, (int) (6 * dp), 0, 0);
        box.addView(tvMeta);

        View divider = new View(ctx);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) Math.max(1f, dp)
        );
        divLp.topMargin = (int) (10 * dp);
        divLp.bottomMargin = (int) (10 * dp);
        divider.setLayoutParams(divLp);
        divider.setBackgroundColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        box.addView(divider);

        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(android.view.Gravity.CENTER_VERTICAL);

        String price = (cls.hocPhiMoiHocVien == null || cls.hocPhiMoiHocVien.compareTo(BigDecimal.ZERO) <= 0)
                ? "Miễn phí"
                : HomeModels.formatVnd(cls.hocPhiMoiHocVien);
        TextView tvPrice = new TextView(ctx);
        tvPrice.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvPrice.setText(price);
        tvPrice.setTextColor(ContextCompat.getColor(ctx, R.color.tertiary_container));
        tvPrice.setTextSize(16f);
        tvPrice.setTypeface(null, android.graphics.Typeface.BOLD);
        footer.addView(tvPrice);

        com.google.android.material.button.MaterialButton btnPay =
                new com.google.android.material.button.MaterialButton(ctx);
        btnPay.setText("Đăng ký • PayOS");
        btnPay.setAllCaps(false);
        btnPay.setTextSize(12f);
        btnPay.setTypeface(null, android.graphics.Typeface.BOLD);
        btnPay.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btnPay.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.tertiary_container)
        ));
        btnPay.setCornerRadius((int) (20 * dp));
        btnPay.setInsetTop(0);
        btnPay.setInsetBottom(0);
        View.OnClickListener openClassCheckout = v -> {
            if (cls.id == null) {
                return;
            }
            if (!tokenManager.isLoggedIn()) {
                UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để đăng ký lớp học");
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_tutor_detail_to_login, null);
                return;
            }
            Bundle args = new Bundle();
            args.putLong("classId", cls.id);
            args.putString("itemTitle", title);
            args.putString("itemSubtitle", tutorName + " • " + meta);
            args.putString("itemPrice", price);
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_tutor_detail_to_checkout, args);
        };
        btnPay.setOnClickListener(openClassCheckout);
        card.setOnClickListener(openClassCheckout);
        footer.addView(btnPay);

        box.addView(footer);
        card.addView(box);
        return card;
    }

    private void bindCourses(@Nullable List<TutorDtos.TutorCourseDto> courses) {
        binding.layoutTutorCourses.removeAllViews();
        if (courses == null || courses.isEmpty()) {
            binding.layoutTutorCourses.addView(emptyHint("Gia sư chưa xuất bản khóa học video nào."));
            return;
        }
        for (TutorDtos.TutorCourseDto c : courses) {
            if (c == null || c.duongDanSlug == null || c.duongDanSlug.trim().isEmpty()) {
                continue;
            }
            BigDecimal current = c.giaKhuyenMai != null ? c.giaKhuyenMai : c.giaGoc;
            String price = (current == null || current.compareTo(BigDecimal.ZERO) <= 0)
                    ? "Miễn phí"
                    : HomeModels.formatVnd(current);
            int students = c.tongSoHocVien != null ? c.tongSoHocVien : 0;
            String sub = students + " học viên • Chạm để xem đề cương";
            String slug = c.duongDanSlug.trim();
            long courseId = c.id != null ? c.id : 0L;
            binding.layoutTutorCourses.addView(infoCard(
                    c.tieuDe != null ? c.tieuDe : "Khóa học video",
                    sub,
                    price,
                    v -> {
                        Bundle args = new Bundle();
                        args.putString("courseSlug", slug);
                        args.putLong("courseId", courseId);
                        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_tutor_detail_to_course_detail, args);
                    }
            ));
        }
    }

    private void openBooking(long preselectedSlotId) {
        if (binding == null) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong("tutorId", tutorId);
        args.putString("tutorName", tutorName);
        if (preselectedSlotId > 0L) {
            args.putLong("slotId", preselectedSlotId);
        }
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_tutor_detail_to_booking, args);
    }

    private void openChatWithTutor() {
        if (binding == null) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để nhắn tin với gia sư");
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_tutor_detail_to_login, null);
            return;
        }
        if (tutorUserId <= 0L) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Đang tải thông tin gia sư, vui lòng thử lại");
            return;
        }
        Bundle args = new Bundle();
        args.putLong("targetUserId", tutorUserId);
        args.putString("peerName", tutorName);
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_tutor_detail_to_chat, args);
    }

    @NonNull
    private View infoCard(
            @NonNull String title,
            @NonNull String subtitle,
            @Nullable String trailingBadge,
            @Nullable View.OnClickListener clickListener
    ) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (8 * dp);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card));
        card.setRadius(12 * dp);
        card.setCardElevation(1 * dp);
        card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        card.setStrokeWidth((int) dp);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        int pad = (int) (12 * dp);
        row.setPadding(pad, pad, pad, pad);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(tvTitle);

        TextView tvSub = new TextView(ctx);
        tvSub.setText(subtitle);
        tvSub.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
        tvSub.setTextSize(12f);
        tvSub.setPadding(0, (int) (3 * dp), 0, 0);
        col.addView(tvSub);

        row.addView(col);

        if (trailingBadge != null && !trailingBadge.isEmpty()) {
            TextView tvTrail = new TextView(ctx);
            tvTrail.setText(trailingBadge);
            tvTrail.setTextColor(ContextCompat.getColor(ctx, R.color.tertiary_container));
            tvTrail.setTextSize(13f);
            tvTrail.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTrail.setPadding((int) (8 * dp), 0, 0, 0);
            row.addView(tvTrail);
        }

        card.addView(row);
        if (clickListener != null) {
            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(clickListener);
        }
        return card;
    }

    @NonNull
    private TextView emptyHint(@NonNull String text) {
        Context ctx = requireContext();
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
        tv.setTextSize(13f);
        return tv;
    }

    private void showError(@Nullable String msg) {
        if (binding == null) {
            return;
        }
        UiComponentHelper.showErrorBanner(
                binding.tutorDetailErrorBanner.errorBannerContainer,
                binding.tutorDetailErrorBanner.errorBannerText,
                msg
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
