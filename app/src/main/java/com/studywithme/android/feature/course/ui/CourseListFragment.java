package com.studywithme.android.feature.course.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.studywithme.android.MainActivity;
import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentCourseListBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.course.data.CourseDtos;
import com.studywithme.android.feature.course.data.CourseRepository;
import com.studywithme.android.feature.home.data.HomeModels;
import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.data.TutorRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CourseListFragment extends Fragment {

    private FragmentCourseListBinding binding;
    private TokenManager tokenManager;
    private TutorRepository tutorRepository;
    private CourseRepository courseRepository;

    private int selectedTabIndex = 0;
    private final List<TutorDtos.Booking1k1Dto> activeBookings = new ArrayList<>();
    private final List<TutorDtos.Booking1k1Dto> finishedBookings = new ArrayList<>();
    private final List<CourseDtos.EnrolledCourseDto> enrolledCourses = new ArrayList<>();
    private final List<CourseDtos.EnrolledClassDto> enrolledClasses = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentCourseListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tokenManager = NetworkModule.provideTokenManager(requireContext());
        tutorRepository = new TutorRepository(requireContext());
        courseRepository = new CourseRepository(requireContext());

        binding.tabActiveClasses.setOnClickListener(v -> selectTab(0));
        binding.tabUpcomingClasses.setOnClickListener(v -> selectTab(1));
        binding.tabCompletedClasses.setOnClickListener(v -> selectTab(2));

        binding.btnReschedule.setOnClickListener(v ->
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_list_to_booking, null)
        );
        View.OnClickListener openDetail = v -> {
            Bundle args = new Bundle();
            args.putString("courseSlug", "chinh-phuc-diem-9-mon-toan-thpt");
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_list_to_detail, args);
        };
        binding.btnJoinStudyRoom.setOnClickListener(openDetail);
        binding.btnClassMaterials.setOnClickListener(openDetail);
        binding.btnViewRoadmap1.setOnClickListener(openDetail);
        binding.btnSubmitHomework.setOnClickListener(openDetail);
        binding.btnReportDetailHeader.setOnClickListener(openDetail);
        binding.btnViewScoreSheet.setOnClickListener(openDetail);

        View.OnClickListener openChat = v -> switchTab(R.id.conversationListFragment);
        binding.btnClassChatTutor.setOnClickListener(openChat);
        binding.btnClassChat1.setOnClickListener(openChat);
        binding.btnClassChat2.setOnClickListener(openChat);

        binding.btnExploreMoreSubjects.setOnClickListener(v -> switchTab(R.id.tutorListFragment));
        binding.btnEmptyExploreTutors.setOnClickListener(v -> switchTab(R.id.tutorListFragment));
        binding.btnEmptyBookTrial.setOnClickListener(v ->
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_list_to_booking, null)
        );

        selectTab(selectedTabIndex);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        if (tokenManager.isLoggedIn()) {
            loadLiveStudentLearningData();
        } else {
            resetGuestLabels();
            selectTab(selectedTabIndex);
        }
    }

    private void resetGuestLabels() {
        binding.tabActiveClasses.setText("Đang học (2)");
        binding.tabUpcomingClasses.setText("Sắp tới (0)");
        binding.tabCompletedClasses.setText("Đã xong (0)");
        binding.layoutLiveSyncContainer.setVisibility(View.GONE);
    }

    private void loadLiveStudentLearningData() {
        binding.progressCourseList.setVisibility(View.VISIBLE);
        final java.util.concurrent.atomic.AtomicInteger pendingCalls = new java.util.concurrent.atomic.AtomicInteger(3);
        final java.util.concurrent.atomic.AtomicBoolean errorShown = new java.util.concurrent.atomic.AtomicBoolean(false);
        Runnable finishOne = () -> {
            if (pendingCalls.decrementAndGet() <= 0 && binding != null) {
                binding.progressCourseList.setVisibility(View.GONE);
            }
        };
        Runnable notifyNetworkError = () -> {
            if (binding != null && errorShown.compareAndSet(false, true)) {
                UiComponentHelper.showToastMessage(binding.getRoot(), "Không thể tải đầy đủ dữ liệu học tập. Vui lòng kiểm tra kết nối mạng.");
            }
        };

        tutorRepository.getMyBookings().enqueue(new Callback<ApiResponse<List<TutorDtos.Booking1k1Dto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<TutorDtos.Booking1k1Dto>>> call,
                    @NonNull Response<ApiResponse<List<TutorDtos.Booking1k1Dto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<TutorDtos.Booking1k1Dto>> body = response.body();
                activeBookings.clear();
                finishedBookings.clear();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    for (TutorDtos.Booking1k1Dto item : body.getData()) {
                        if (item == null) {
                            continue;
                        }
                        if ("HOAN_THANH".equals(item.trangThai) || "DA_HUY".equals(item.trangThai)) {
                            finishedBookings.add(item);
                        } else {
                            activeBookings.add(item);
                        }
                    }
                }
                finishOne.run();
                updateLiveTabCountsAndRender();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<TutorDtos.Booking1k1Dto>>> call, @NonNull Throwable t) {
                finishOne.run();
                notifyNetworkError.run();
                if (binding != null) {
                    updateLiveTabCountsAndRender();
                }
            }
        });

        courseRepository.getMyCourses().enqueue(new Callback<ApiResponse<List<CourseDtos.EnrolledCourseDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<CourseDtos.EnrolledCourseDto>>> call,
                    @NonNull Response<ApiResponse<List<CourseDtos.EnrolledCourseDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<CourseDtos.EnrolledCourseDto>> body = response.body();
                enrolledCourses.clear();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    enrolledCourses.addAll(body.getData());
                }
                finishOne.run();
                updateLiveTabCountsAndRender();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<CourseDtos.EnrolledCourseDto>>> call, @NonNull Throwable t) {
                finishOne.run();
                notifyNetworkError.run();
                if (binding != null) {
                    updateLiveTabCountsAndRender();
                }
            }
        });

        courseRepository.getMyClasses().enqueue(new Callback<ApiResponse<List<CourseDtos.EnrolledClassDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<CourseDtos.EnrolledClassDto>>> call,
                    @NonNull Response<ApiResponse<List<CourseDtos.EnrolledClassDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<CourseDtos.EnrolledClassDto>> body = response.body();
                enrolledClasses.clear();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    enrolledClasses.addAll(body.getData());
                }
                finishOne.run();
                updateLiveTabCountsAndRender();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<CourseDtos.EnrolledClassDto>>> call, @NonNull Throwable t) {
                finishOne.run();
                notifyNetworkError.run();
                if (binding != null) {
                    updateLiveTabCountsAndRender();
                }
            }
        });
    }

    private void updateLiveTabCountsAndRender() {
        if (binding == null || !tokenManager.isLoggedIn()) {
            return;
        }
        binding.tabActiveClasses.setText(String.format(Locale.US, "Đang học (%d)", activeBookings.size() + enrolledClasses.size()));
        binding.tabUpcomingClasses.setText(String.format(Locale.US, "Khóa học (%d)", enrolledCourses.size()));
        binding.tabCompletedClasses.setText(String.format(Locale.US, "Đã xong (%d)", finishedBookings.size()));
        selectTab(selectedTabIndex);
    }

    private void selectTab(int index) {
        selectedTabIndex = index;
        styleTab(binding.tabActiveClasses, index == 0);
        styleTab(binding.tabUpcomingClasses, index == 1);
        styleTab(binding.tabCompletedClasses, index == 2);

        if (tokenManager != null && tokenManager.isLoggedIn()) {
            renderLiveTab(index);
            return;
        }

        binding.layoutLiveSyncContainer.setVisibility(View.GONE);
        boolean showActive = index == 0;
        binding.layoutActiveClasses.setVisibility(showActive ? View.VISIBLE : View.GONE);
        binding.layoutEmptyClasses.setVisibility(showActive ? View.GONE : View.VISIBLE);

        if (index == 1) {
            binding.tvEmptyClassTitle.setText("Bạn chưa có buổi học nào\nsắp diễn ra");
        } else if (index == 2) {
            binding.tvEmptyClassTitle.setText("Chưa có lớp học nào\nđã hoàn thành");
        }
    }

    private void renderLiveTab(int index) {
        binding.layoutActiveClasses.setVisibility(View.GONE);
        binding.layoutLiveSyncContainer.removeAllViews();

        if (index == 0) {
            if (activeBookings.isEmpty() && enrolledClasses.isEmpty()) {
                binding.layoutLiveSyncContainer.setVisibility(View.GONE);
                binding.layoutEmptyClasses.setVisibility(View.VISIBLE);
                binding.tvEmptyClassTitle.setText("Bạn chưa có lớp học trực tuyến\nhoặc ca 1-1 nào đang diễn ra");
            } else {
                binding.layoutEmptyClasses.setVisibility(View.GONE);
                binding.layoutLiveSyncContainer.setVisibility(View.VISIBLE);
                for (CourseDtos.EnrolledClassDto cls : enrolledClasses) {
                    binding.layoutLiveSyncContainer.addView(buildEnrolledClassCard(cls));
                }
                for (TutorDtos.Booking1k1Dto booking : activeBookings) {
                    binding.layoutLiveSyncContainer.addView(buildBookingCard(booking));
                }
            }
        } else if (index == 1) {
            if (enrolledCourses.isEmpty()) {
                binding.layoutLiveSyncContainer.setVisibility(View.GONE);
                binding.layoutEmptyClasses.setVisibility(View.VISIBLE);
                binding.tvEmptyClassTitle.setText("Bạn chưa ghi danh khóa học\nvideo nào");
            } else {
                binding.layoutEmptyClasses.setVisibility(View.GONE);
                binding.layoutLiveSyncContainer.setVisibility(View.VISIBLE);
                for (CourseDtos.EnrolledCourseDto course : enrolledCourses) {
                    binding.layoutLiveSyncContainer.addView(buildEnrolledCourseCard(course));
                }
            }
        } else {
            if (finishedBookings.isEmpty()) {
                binding.layoutLiveSyncContainer.setVisibility(View.GONE);
                binding.layoutEmptyClasses.setVisibility(View.VISIBLE);
                binding.tvEmptyClassTitle.setText("Chưa có ca học nào\nđã hoàn thành");
            } else {
                binding.layoutEmptyClasses.setVisibility(View.GONE);
                binding.layoutLiveSyncContainer.setVisibility(View.VISIBLE);
                for (TutorDtos.Booking1k1Dto booking : finishedBookings) {
                    binding.layoutLiveSyncContainer.addView(buildBookingCard(booking));
                }
            }
        }
    }

    @NonNull
    private View buildBookingCard(@NonNull TutorDtos.Booking1k1Dto item) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (12 * dp);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card));
        card.setRadius(16 * dp);
        card.setCardElevation(2 * dp);
        card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        card.setStrokeWidth((int) dp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView tvStatus = new TextView(ctx);
        tvStatus.setText(item.trangThaiMoTa != null && !item.trangThaiMoTa.isEmpty()
                ? item.trangThaiMoTa
                : (item.trangThai != null ? item.trangThai : "Đặt lịch 1-1"));
        tvStatus.setTextColor(ContextCompat.getColor(ctx,
                "DA_HUY".equals(item.trangThai) ? R.color.error : R.color.primary));
        tvStatus.setTextSize(11f);
        tvStatus.setTypeface(null, Typeface.BOLD);
        box.addView(tvStatus);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText("Gia sư: " + (item.tenGiangVien != null ? item.tenGiangVien : "StudyWithMe"));
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setPadding(0, (int) (4 * dp), 0, 0);
        box.addView(tvTitle);

        TextView tvMeta = new TextView(ctx);
        String timeStr = TutorDtos.formatIsoDateTime(item.thoiGianBatDau);
        String feeStr = HomeModels.formatVnd(item.hocPhiCaHoc);
        tvMeta.setText((item.maDatLich != null ? item.maDatLich + " • " : "") + timeStr + " • " + feeStr);
        tvMeta.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
        tvMeta.setTextSize(12f);
        tvMeta.setPadding(0, (int) (4 * dp), 0, 0);
        box.addView(tvMeta);

        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, (int) (10 * dp), 0, 0);

        if ("CHO_THANH_TOAN".equals(item.trangThai) && item.id != null) {
            actions.addView(actionButton("Thanh toán", R.color.tertiary_container, v -> {
                Bundle args = new Bundle();
                args.putLong("bookingId", item.id);
                args.putString("bookingCode", item.maDatLich != null ? item.maDatLich : "");
                args.putString("bookingStatus", item.trangThai);
                args.putString("itemTitle", "Ca học 1-1 với " + (item.tenGiangVien != null ? item.tenGiangVien : ""));
                args.putString("itemSubtitle", timeStr);
                args.putString("itemPrice", feeStr);
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_list_to_checkout, args);
            }));
        }

        if (item.linkPhongHoc != null && !item.linkPhongHoc.trim().isEmpty()
                && ("DA_THANH_TOAN_KY_QUY".equals(item.trangThai) || "DANG_DIEN_RA".equals(item.trangThai))) {
            actions.addView(actionButton("Vào phòng học", R.color.primary, v -> openExternalLink(item.linkPhongHoc)));
        }

        if (("CHO_XAC_NHAN".equals(item.trangThai) || "CHO_THANH_TOAN".equals(item.trangThai)) && item.id != null) {
            actions.addView(actionButton("Hủy ca", R.color.error, v -> confirmCancelBooking(item.id)));
        }

        if ("HOAN_THANH".equals(item.trangThai) && item.danhGiaSao == null && item.id != null) {
            actions.addView(actionButton("Đánh giá buổi học", R.color.primary, v -> showReviewDialog(item.id)));
        } else if (item.danhGiaSao != null) {
            TextView tvRated = new TextView(ctx);
            tvRated.setText("Đã đánh giá: ★ " + item.danhGiaSao + "/5");
            tvRated.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning));
            tvRated.setTextSize(12f);
            tvRated.setTypeface(null, Typeface.BOLD);
            actions.addView(tvRated);
        }

        if (actions.getChildCount() > 0) {
            box.addView(actions);
        }
        card.addView(box);
        return card;
    }

    @NonNull
    private View buildEnrolledCourseCard(@NonNull CourseDtos.EnrolledCourseDto course) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (12 * dp);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card));
        card.setRadius(16 * dp);
        card.setCardElevation(2 * dp);
        card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        card.setStrokeWidth((int) dp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(course.tieuDe != null ? course.tieuDe : "Khóa học StudyWithMe");
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        box.addView(tvTitle);

        int pct = course.phanTramTienDo != null ? course.phanTramTienDo : 0;
        TextView tvSub = new TextView(ctx);
        tvSub.setText((course.tenGiangVien != null ? course.tenGiangVien + " • " : "") + "Tiến độ: " + pct + "%");
        tvSub.setTextColor(ContextCompat.getColor(ctx, R.color.primary));
        tvSub.setTextSize(12f);
        tvSub.setTypeface(null, Typeface.BOLD);
        tvSub.setPadding(0, (int) (6 * dp), 0, (int) (10 * dp));
        box.addView(tvSub);

        box.addView(actionButton("Vào học ngay", R.color.primary, v -> {
            if (course.duongDanSlug == null || course.duongDanSlug.trim().isEmpty()) {
                return;
            }
            Bundle args = new Bundle();
            args.putString("courseSlug", course.duongDanSlug.trim());
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_list_to_player, args);
        }));

        card.addView(box);
        return card;
    }

    @NonNull
    private View buildEnrolledClassCard(@NonNull CourseDtos.EnrolledClassDto cls) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (12 * dp);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card));
        card.setRadius(16 * dp);
        card.setCardElevation(2 * dp);
        card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        card.setStrokeWidth((int) dp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView tvBadge = new TextView(ctx);
        tvBadge.setText("LỚP TRỰC TUYẾN • ĐÃ GHI DANH");
        tvBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_success));
        tvBadge.setTextSize(11f);
        tvBadge.setTypeface(null, Typeface.BOLD);
        box.addView(tvBadge);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(cls.tieuDeLop != null ? cls.tieuDeLop : "Lớp học trực tuyến");
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setPadding(0, (int) (4 * dp), 0, 0);
        box.addView(tvTitle);

        String sub = (cls.tenGiangVien != null ? cls.tenGiangVien : "Gia sư StudyWithMe")
                + (cls.lichHocTrongTuan != null && !cls.lichHocTrongTuan.trim().isEmpty()
                ? " • " + cls.lichHocTrongTuan.trim() : "");
        TextView tvSub = new TextView(ctx);
        tvSub.setText(sub);
        tvSub.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
        tvSub.setTextSize(12f);
        tvSub.setPadding(0, (int) (4 * dp), 0, (int) (10 * dp));
        box.addView(tvSub);

        if (cls.linkPhongHoc != null && !cls.linkPhongHoc.trim().isEmpty()) {
            box.addView(actionButton("Vào phòng học", R.color.primary, v -> openExternalLink(cls.linkPhongHoc)));
        }

        card.addView(box);
        return card;
    }

    @NonNull
    private MaterialButton actionButton(@NonNull String label, int bgColorRes, @NonNull View.OnClickListener listener) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;
        MaterialButton btn = new MaterialButton(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, (int) (38 * dp)
        );
        lp.rightMargin = (int) (8 * dp);
        btn.setLayoutParams(lp);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(12f);
        btn.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColorRes)));
        btn.setCornerRadius((int) (19 * dp));
        btn.setInsetTop(0);
        btn.setInsetBottom(0);
        btn.setOnClickListener(listener);
        return btn;
    }

    private void confirmCancelBooking(long bookingId) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Hủy ca học 1-1")
                .setMessage("Bạn có chắc chắn muốn hủy yêu cầu đặt lịch này không?")
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Hủy ca", (d, w) -> tutorRepository.cancelBooking(bookingId, "Học viên hủy trên ứng dụng")
                        .enqueue(new Callback<ApiResponse<TutorDtos.Booking1k1Dto>>() {
                            @Override
                            public void onResponse(
                                    @NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call,
                                    @NonNull Response<ApiResponse<TutorDtos.Booking1k1Dto>> response
                            ) {
                                if (binding == null) {
                                    return;
                                }
                                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                    UiComponentHelper.showToastMessage(binding.getRoot(), "Đã hủy ca học thành công");
                                    loadLiveStudentLearningData();
                                } else {
                                    UiComponentHelper.showToastMessage(
                                            binding.getRoot(),
                                            ApiErrorParser.fromResponse(response, "Không thể hủy ca học")
                                    );
                                    if (response.code() >= 500) {
                                        loadLiveStudentLearningData();
                                    }
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call, @NonNull Throwable t) {
                                if (binding != null) {
                                    UiComponentHelper.showToastMessage(binding.getRoot(), ApiErrorParser.fromThrowable(t));
                                }
                            }
                        }))
                .show();
    }

    private void showReviewDialog(long bookingId) {
        Context ctx = requireContext();
        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * ctx.getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad, pad, pad);

        RatingBar ratingBar = new RatingBar(ctx, null, android.R.attr.ratingBarStyle);
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(1f);
        ratingBar.setRating(5f);
        container.addView(ratingBar);

        EditText etComment = new EditText(ctx);
        etComment.setHint("Nhận xét về buổi học của bạn...");
        container.addView(etComment);

        new AlertDialog.Builder(ctx)
                .setTitle("Đánh giá buổi học 1-1")
                .setView(container)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Gửi đánh giá", (d, w) -> {
                    int stars = Math.max(1, Math.min(5, Math.round(ratingBar.getRating())));
                    String comment = etComment.getText() != null ? etComment.getText().toString().trim() : "";
                    tutorRepository.reviewBooking(bookingId, stars, comment)
                            .enqueue(new Callback<ApiResponse<TutorDtos.Booking1k1Dto>>() {
                                @Override
                                public void onResponse(
                                        @NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call,
                                        @NonNull Response<ApiResponse<TutorDtos.Booking1k1Dto>> response
                                ) {
                                    if (binding == null) {
                                        return;
                                    }
                                    if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                        UiComponentHelper.showToastMessage(binding.getRoot(), "Cảm ơn bạn đã gửi đánh giá!");
                                        loadLiveStudentLearningData();
                                    } else {
                                        UiComponentHelper.showToastMessage(
                                                binding.getRoot(),
                                                ApiErrorParser.fromResponse(response, "Không thể gửi đánh giá")
                                        );
                                    }
                                }

                                @Override
                                public void onFailure(@NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call, @NonNull Throwable t) {
                                    if (binding != null) {
                                        UiComponentHelper.showToastMessage(binding.getRoot(), ApiErrorParser.fromThrowable(t));
                                    }
                                }
                            });
                })
                .show();
    }

    private void openExternalLink(@NonNull String url) {
        String trimmed = url.trim();
        if (!com.studywithme.android.feature.payment.data.PaymentDtos.isSafeHttpUrl(trimmed)) {
            if (binding != null) {
                UiComponentHelper.showToastMessage(binding.getRoot(), "Liên kết phòng học không hợp lệ");
            }
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)));
        } catch (Exception e) {
            if (binding != null) {
                UiComponentHelper.showToastMessage(binding.getRoot(), "Không thể mở liên kết phòng học");
            }
        }
    }

    private void styleTab(@NonNull TextView tab, boolean active) {
        Context ctx = requireContext();
        if (active) {
            tab.setBackgroundResource(R.drawable.bg_rounded_12);
            tab.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.surface_card)));
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.primary));
            tab.setTypeface(null, Typeface.BOLD);
            tab.setElevation(2f);
        } else {
            tab.setBackground(null);
            tab.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
            tab.setTypeface(null, Typeface.NORMAL);
            tab.setElevation(0f);
        }
    }

    private void switchTab(int destinationId) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).selectBottomTab(destinationId);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
