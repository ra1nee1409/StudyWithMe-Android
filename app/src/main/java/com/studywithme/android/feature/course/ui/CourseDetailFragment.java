package com.studywithme.android.feature.course.ui;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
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
import com.studywithme.android.databinding.FragmentCourseDetailBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.course.data.CourseDtos;
import com.studywithme.android.feature.course.data.CourseRepository;
import com.studywithme.android.feature.home.data.HomeModels;

import java.math.BigDecimal;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CourseDetailFragment extends Fragment {

    private FragmentCourseDetailBinding binding;
    private CourseRepository repository;
    private TokenManager tokenManager;

    private String courseSlug = "chinh-phuc-diem-9-mon-toan-thpt";
    @Nullable
    private CourseDtos.CourseDetailDto loadedCourse = null;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentCourseDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new CourseRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());

        Bundle args = getArguments();
        if (args != null) {
            String slug = args.getString("courseSlug", "");
            if (slug != null && !slug.trim().isEmpty()) {
                courseSlug = slug.trim();
            }
        }

        binding.btnCourseBuyNow.setOnClickListener(v -> openCheckout());
        binding.btnCourseStartLearning.setOnClickListener(v -> openLearningPlayer(null));

        loadCourseDetail();
    }

    private void loadCourseDetail() {
        binding.progressCourseDetail.setVisibility(View.VISIBLE);
        showError(null);

        repository.getCourseDetail(courseSlug).enqueue(new Callback<ApiResponse<CourseDtos.CourseDetailDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<CourseDtos.CourseDetailDto>> call,
                    @NonNull Response<ApiResponse<CourseDtos.CourseDetailDto>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.progressCourseDetail.setVisibility(View.GONE);
                ApiResponse<CourseDtos.CourseDetailDto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    loadedCourse = body.getData();
                    bindCourse(loadedCourse);
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể tải chi tiết khóa học"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<CourseDtos.CourseDetailDto>> call, @NonNull Throwable t) {
                if (binding == null) {
                    return;
                }
                binding.progressCourseDetail.setVisibility(View.GONE);
                showError(ApiErrorParser.fromThrowable(t));
            }
        });
    }

    private void bindCourse(@NonNull CourseDtos.CourseDetailDto course) {
        if (course.anhDaiDienKhoaHoc != null && !course.anhDaiDienKhoaHoc.trim().isEmpty()) {
            NetworkImageLoader.load(binding.ivCourseDetailCover, course.anhDaiDienKhoaHoc, R.drawable.ic_book);
        }
        String cat = (course.danhMuc != null && course.danhMuc.tenDanhMuc != null)
                ? course.danhMuc.tenDanhMuc
                : (course.thePhanLoai != null ? course.thePhanLoai : "Khóa học video");
        binding.tvCourseDetailBadge.setText(cat);
        binding.tvCourseDetailTitle.setText(course.tieuDe != null ? course.tieuDe : "Khóa học StudyWithMe");

        int students = course.tongSoHocVien != null ? course.tongSoHocVien : 0;
        String ratingStr = course.diemDanhGiaTrungBinh != null && course.diemDanhGiaTrungBinh.compareTo(BigDecimal.ZERO) > 0
                ? "★ " + course.diemDanhGiaTrungBinh.stripTrailingZeros().toPlainString()
                : "★ 5.0";
        binding.tvCourseDetailMeta.setText(ratingStr + " • " + students + " học viên đã tham gia");

        BigDecimal effective = course.getEffectivePrice();
        binding.tvCourseDetailPrice.setText(
                effective.compareTo(BigDecimal.ZERO) <= 0 ? "Miễn phí" : HomeModels.formatVnd(effective)
        );
        if (course.giaGoc != null && course.giaGoc.compareTo(effective) > 0) {
            binding.tvCourseDetailOriginalPrice.setVisibility(View.VISIBLE);
            binding.tvCourseDetailOriginalPrice.setText(HomeModels.formatVnd(course.giaGoc));
            binding.tvCourseDetailOriginalPrice.setPaintFlags(
                    binding.tvCourseDetailOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
            );
        } else {
            binding.tvCourseDetailOriginalPrice.setVisibility(View.GONE);
        }

        binding.tvCourseDetailDesc.setText(
                course.moTaChiTiet != null && !course.moTaChiTiet.trim().isEmpty()
                        ? course.moTaChiTiet.trim()
                        : "Lộ trình bài giảng video bài bản giúp học viên nắm chắc kiến thức trọng tâm."
        );

        bindCurriculum(course.danhSachChuongHoc);
    }

    private void bindCurriculum(@Nullable List<CourseDtos.ChapterDto> chapters) {
        binding.layoutCourseCurriculum.removeAllViews();
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        if (chapters == null || chapters.isEmpty()) {
            TextView tv = new TextView(ctx);
            tv.setText("Đề cương đang được cập nhật.");
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
            binding.layoutCourseCurriculum.addView(tv);
            return;
        }

        for (int i = 0; i < chapters.size(); i++) {
            CourseDtos.ChapterDto ch = chapters.get(i);
            if (ch == null) {
                continue;
            }
            MaterialCardView card = new MaterialCardView(ctx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = (int) (10 * dp);
            card.setLayoutParams(lp);
            card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card));
            card.setRadius(12 * dp);
            card.setCardElevation(1 * dp);
            card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
            card.setStrokeWidth((int) dp);

            LinearLayout box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * dp);
            box.setPadding(pad, pad, pad, pad);

            TextView tvChapter = new TextView(ctx);
            tvChapter.setText(CourseDtos.formatChapterTitle(i, ch.tieuDeChuong));
            tvChapter.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
            tvChapter.setTextSize(14f);
            tvChapter.setTypeface(null, Typeface.BOLD);
            box.addView(tvChapter);

            if (ch.danhSachBaiHoc != null) {
                for (CourseDtos.LessonDto lesson : ch.danhSachBaiHoc) {
                    if (lesson == null) {
                        continue;
                    }
                    TextView tvLesson = new TextView(ctx);
                    boolean preview = Boolean.TRUE.equals(lesson.choPhepHocThu);
                    String prefix = preview ? "▶ [Học thử] " : "• ";
                    String title = lesson.tieuDeBaiHoc != null ? lesson.tieuDeBaiHoc : "Bài học";
                    String dur = CourseDtos.formatDuration(lesson.thoiLuongGiay);
                    tvLesson.setText(prefix + title + " (" + dur + ")");
                    tvLesson.setTextColor(ContextCompat.getColor(
                            ctx, preview ? R.color.primary : R.color.on_surface_variant
                    ));
                    tvLesson.setTextSize(13f);
                    tvLesson.setPadding(0, (int) (6 * dp), 0, 0);
                    if (preview && lesson.id != null) {
                        final String previewUrl = lesson.linkVideo != null ? lesson.linkVideo.trim() : "";
                        final String previewTitle = title;
                        tvLesson.setOnClickListener(v -> openPreviewLesson(lesson.id, previewTitle, previewUrl));
                    }
                    box.addView(tvLesson);
                }
            }
            card.addView(box);
            binding.layoutCourseCurriculum.addView(card);
        }
    }

    private void openCheckout() {
        if (binding == null || loadedCourse == null || loadedCourse.id == null) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để mua khóa học");
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_detail_to_login, null);
            return;
        }
        Bundle args = new Bundle();
        args.putLong("courseId", loadedCourse.id);
        args.putString("itemTitle", loadedCourse.tieuDe != null ? loadedCourse.tieuDe : "Khóa học StudyWithMe");
        args.putString("itemSubtitle", "Truy cập trọn đời • Học trên Web & Android");
        BigDecimal price = loadedCourse.getEffectivePrice();
        args.putString("itemPrice", price.compareTo(BigDecimal.ZERO) <= 0 ? "Miễn phí" : HomeModels.formatVnd(price));
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_detail_to_checkout, args);
    }

    private void openPreviewLesson(long lessonId, @NonNull String lessonTitle, @NonNull String videoUrl) {
        if (binding == null) {
            return;
        }
        if (videoUrl.isEmpty()) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Bài học thử này hiện chưa có video.");
            return;
        }
        Bundle args = new Bundle();
        args.putString("courseSlug", courseSlug);
        args.putLong("lessonId", lessonId);
        args.putString("previewVideoUrl", videoUrl);
        args.putString("previewLessonTitle", lessonTitle);
        if (loadedCourse != null && loadedCourse.tieuDe != null) {
            args.putString("previewCourseTitle", loadedCourse.tieuDe);
        }
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_detail_to_player, args);
    }

    private void openLearningPlayer(@Nullable Long lessonId) {
        if (binding == null) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để vào phòng học");
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_detail_to_login, null);
            return;
        }
        Bundle args = new Bundle();
        args.putString("courseSlug", courseSlug);
        if (lessonId != null && lessonId > 0L) {
            args.putLong("lessonId", lessonId);
        }
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_course_detail_to_player, args);
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.courseDetailErrorBanner.errorBannerContainer,
                    binding.courseDetailErrorBanner.errorBannerText,
                    msg
            );
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
