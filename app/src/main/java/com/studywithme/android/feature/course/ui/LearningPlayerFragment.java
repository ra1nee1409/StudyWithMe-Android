package com.studywithme.android.feature.course.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentLearningPlayerBinding;
import com.studywithme.android.feature.course.data.CourseDtos;
import com.studywithme.android.feature.course.data.CourseRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LearningPlayerFragment extends Fragment {

    private FragmentLearningPlayerBinding binding;
    private CourseRepository repository;

    private String courseSlug = "";
    @Nullable
    private Long currentLessonId = null;
    @Nullable
    private Long prevLessonId = null;
    @Nullable
    private Long nextLessonId = null;
    private final Set<Long> completedLessonIds = new HashSet<>();
    private final List<CourseDtos.ChapterDto> loadedChapters = new ArrayList<>();
    private String previewVideoUrl = "";
    private String previewLessonTitle = "";
    private String previewCourseTitle = "";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentLearningPlayerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new CourseRepository(requireContext());

        Bundle args = getArguments();
        if (args != null) {
            courseSlug = args.getString("courseSlug", "");
            long lid = args.getLong("lessonId", 0L);
            currentLessonId = lid > 0L ? lid : null;
            previewVideoUrl = args.getString("previewVideoUrl", "");
            previewLessonTitle = args.getString("previewLessonTitle", "");
            previewCourseTitle = args.getString("previewCourseTitle", "");
        }

        WebSettings settings = binding.webViewLessonVideo.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        binding.webViewLessonVideo.setBackgroundColor(android.graphics.Color.BLACK);
        binding.webViewLessonVideo.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request != null && request.getUrl() != null ? request.getUrl().toString() : "";
                return !(url.startsWith("https://") || url.startsWith("http://"));
            }
        });
        binding.webViewLessonVideo.setWebChromeClient(new WebChromeClient() {
            @Nullable
            @Override
            public android.graphics.Bitmap getDefaultVideoPoster() {
                android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888);
                bmp.eraseColor(android.graphics.Color.BLACK);
                return bmp;
            }
        });

        binding.btnToggleLessonComplete.setOnClickListener(v -> toggleCurrentLessonComplete());
        binding.btnPrevLesson.setOnClickListener(v -> {
            if (prevLessonId != null) {
                loadRoom(prevLessonId);
            }
        });
        binding.btnNextLesson.setOnClickListener(v -> {
            if (nextLessonId != null) {
                loadRoom(nextLessonId);
            }
        });

        if (previewVideoUrl != null && !previewVideoUrl.trim().isEmpty()) {
            bindPreviewLesson(previewVideoUrl.trim());
            return;
        }

        if (courseSlug.isEmpty()) {
            showError("Không tìm thấy khóa học để mở phòng học.");
            return;
        }
        loadRoom(currentLessonId);
    }

    private void bindPreviewLesson(@NonNull String videoUrl) {
        binding.progressPlayerLoad.setVisibility(View.GONE);
        binding.tvPlayerCourseTitle.setText(
                previewCourseTitle != null && !previewCourseTitle.isEmpty() ? previewCourseTitle : courseSlug
        );
        binding.tvPlayerLessonTitle.setText(
                "[Học thử] " + (previewLessonTitle != null && !previewLessonTitle.isEmpty() ? previewLessonTitle : "Bài giảng xem trước")
        );
        binding.btnPrevLesson.setEnabled(false);
        binding.btnNextLesson.setEnabled(false);
        binding.btnToggleLessonComplete.setVisibility(View.GONE);
        binding.tvPlayerProgressText.setText("Chế độ xem thử miễn phí");
        binding.progressCourseCompletion.setProgress(0);

        String embedHtml = CourseDtos.buildEmbedHtml(videoUrl);
        if (!embedHtml.isEmpty()) {
            binding.tvVideoPlaceholder.setVisibility(View.GONE);
            binding.webViewLessonVideo.loadDataWithBaseURL(
                    "https://www.youtube.com",
                    embedHtml,
                    "text/html",
                    "UTF-8",
                    null
            );
        } else {
            binding.webViewLessonVideo.loadUrl("about:blank");
            binding.tvVideoPlaceholder.setVisibility(View.VISIBLE);
            binding.tvVideoPlaceholder.setText("Video học thử không hợp lệ.");
        }
    }

    private void loadRoom(@Nullable Long lessonId) {
        if (binding == null) {
            return;
        }
        binding.progressPlayerLoad.setVisibility(View.VISIBLE);
        showError(null);

        repository.getLearningRoom(courseSlug, lessonId)
                .enqueue(new Callback<ApiResponse<CourseDtos.LearningRoomDto>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<CourseDtos.LearningRoomDto>> call,
                            @NonNull Response<ApiResponse<CourseDtos.LearningRoomDto>> response
                    ) {
                        if (binding == null) {
                            return;
                        }
                        binding.progressPlayerLoad.setVisibility(View.GONE);
                        ApiResponse<CourseDtos.LearningRoomDto> body = response.body();
                        if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                            bindRoom(body.getData());
                        } else {
                            binding.tvVideoPlaceholder.setVisibility(View.VISIBLE);
                            binding.tvVideoPlaceholder.setText("Bạn cần ghi danh khóa học này để xem video bài giảng.");
                            showError(ApiErrorParser.fromResponse(response, "Không thể tải phòng học"));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<CourseDtos.LearningRoomDto>> call, @NonNull Throwable t) {
                        if (binding == null) {
                            return;
                        }
                        binding.progressPlayerLoad.setVisibility(View.GONE);
                        showError(ApiErrorParser.fromThrowable(t));
                    }
                });
    }

    private void bindRoom(@NonNull CourseDtos.LearningRoomDto room) {
        completedLessonIds.clear();
        completedLessonIds.addAll(room.safeCompletedIds());

        binding.tvPlayerCourseTitle.setText(
                room.khoaHoc != null && room.khoaHoc.tieuDe != null ? room.khoaHoc.tieuDe : courseSlug
        );
        CourseDtos.LessonDto current = room.baiHocHienTai;
        currentLessonId = current != null ? current.id : null;
        prevLessonId = room.baiHocTruoc != null ? room.baiHocTruoc.id : null;
        nextLessonId = room.baiHocTiepTheo != null ? room.baiHocTiepTheo.id : null;

        binding.tvPlayerLessonTitle.setText(
                current != null && current.tieuDeBaiHoc != null ? current.tieuDeBaiHoc : "Bài học"
        );
        binding.btnPrevLesson.setEnabled(prevLessonId != null);
        binding.btnNextLesson.setEnabled(nextLessonId != null);

        updateProgressUi(
                room.phanTramTienDo != null ? room.phanTramTienDo : 0,
                room.soBaiDaHoanThanh != null ? room.soBaiDaHoanThanh : 0L,
                room.tongSoBaiHoc != null ? room.tongSoBaiHoc : 0L
        );
        updateCompleteButtonUi();

        String videoUrl = (room.embedVideoUrl != null && !room.embedVideoUrl.trim().isEmpty())
                ? room.embedVideoUrl.trim()
                : (current != null && current.linkVideo != null ? current.linkVideo.trim() : "");
        String embedHtml = !videoUrl.isEmpty() ? CourseDtos.buildEmbedHtml(videoUrl) : "";
        if (!embedHtml.isEmpty()) {
            binding.tvVideoPlaceholder.setVisibility(View.GONE);
            binding.webViewLessonVideo.loadDataWithBaseURL(
                    "https://www.youtube.com",
                    embedHtml,
                    "text/html",
                    "UTF-8",
                    null
            );
        } else {
            binding.webViewLessonVideo.loadUrl("about:blank");
            binding.tvVideoPlaceholder.setVisibility(View.VISIBLE);
            binding.tvVideoPlaceholder.setText("Bài học này chưa có video hợp lệ.");
        }

        loadedChapters.clear();
        loadedChapters.addAll(room.safeChapters());
        renderCurriculum(loadedChapters);
    }

    private void toggleCurrentLessonComplete() {
        if (binding == null || currentLessonId == null) {
            return;
        }
        final long toggledLessonId = currentLessonId;
        boolean currentlyCompleted = completedLessonIds.contains(toggledLessonId);
        boolean nextState = !currentlyCompleted;
        binding.btnToggleLessonComplete.setEnabled(false);

        repository.updateLessonProgress(toggledLessonId, nextState)
                .enqueue(new Callback<ApiResponse<CourseDtos.CourseProgressResponse>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<CourseDtos.CourseProgressResponse>> call,
                            @NonNull Response<ApiResponse<CourseDtos.CourseProgressResponse>> response
                    ) {
                        if (binding == null) {
                            return;
                        }
                        binding.btnToggleLessonComplete.setEnabled(true);
                        ApiResponse<CourseDtos.CourseProgressResponse> body = response.body();
                        if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                            CourseDtos.CourseProgressResponse data = body.getData();
                            if (Boolean.TRUE.equals(data.daHoanThanh)) {
                                completedLessonIds.add(toggledLessonId);
                            } else {
                                completedLessonIds.remove(toggledLessonId);
                            }
                            updateProgressUi(
                                    data.phanTramTienDo != null ? data.phanTramTienDo : 0,
                                    data.soBaiDaHoanThanh != null ? data.soBaiDaHoanThanh : 0L,
                                    data.tongSoBaiHoc != null ? data.tongSoBaiHoc : 0L
                            );
                            updateCompleteButtonUi();
                            renderCurriculum(loadedChapters);
                            UiComponentHelper.showToastMessage(
                                    binding.getRoot(),
                                    data.thongBao != null ? data.thongBao : "Đã cập nhật tiến độ bài học"
                            );
                        } else {
                            showError(ApiErrorParser.fromResponse(response, "Không thể cập nhật tiến độ"));
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ApiResponse<CourseDtos.CourseProgressResponse>> call,
                            @NonNull Throwable t
                    ) {
                        if (binding != null) {
                            binding.btnToggleLessonComplete.setEnabled(true);
                            showError(ApiErrorParser.fromThrowable(t));
                        }
                    }
                });
    }

    private void updateProgressUi(int percent, long done, long total) {
        binding.progressCourseCompletion.setProgress(Math.max(0, Math.min(100, percent)));
        binding.tvPlayerProgressText.setText(String.format(Locale.US, "%d%% (%d/%d bài)", percent, done, total));
    }

    private void updateCompleteButtonUi() {
        boolean done = currentLessonId != null && completedLessonIds.contains(currentLessonId);
        binding.btnToggleLessonComplete.setText(done ? "✓ Đã hoàn thành (bấm để bỏ chọn)" : "Đánh dấu hoàn thành bài học");
        binding.btnToggleLessonComplete.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), done ? R.color.primary : R.color.status_success
        )));
    }

    private void renderCurriculum(@NonNull List<CourseDtos.ChapterDto> chapters) {
        binding.layoutPlayerCurriculum.removeAllViews();
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        for (int i = 0; i < chapters.size(); i++) {
            CourseDtos.ChapterDto ch = chapters.get(i);
            if (ch == null) {
                continue;
            }
            TextView tvChapter = new TextView(ctx);
            tvChapter.setText(CourseDtos.formatChapterTitle(i, ch.tieuDeChuong));
            tvChapter.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
            tvChapter.setTextSize(14f);
            tvChapter.setTypeface(null, Typeface.BOLD);
            tvChapter.setPadding(0, (int) (10 * dp), 0, (int) (4 * dp));
            binding.layoutPlayerCurriculum.addView(tvChapter);

            if (ch.danhSachBaiHoc == null) {
                continue;
            }
            for (CourseDtos.LessonDto lesson : ch.danhSachBaiHoc) {
                if (lesson == null || lesson.id == null) {
                    continue;
                }
                boolean isCurrent = lesson.id.equals(currentLessonId);
                boolean isDone = completedLessonIds.contains(lesson.id);

                TextView tvLesson = new TextView(ctx);
                String prefix = isDone ? "✓ " : (isCurrent ? "▶ " : "• ");
                tvLesson.setText(prefix + (lesson.tieuDeBaiHoc != null ? lesson.tieuDeBaiHoc : "Bài học")
                        + " (" + CourseDtos.formatDuration(lesson.thoiLuongGiay) + ")");
                tvLesson.setTextSize(13f);
                tvLesson.setPadding((int) (12 * dp), (int) (10 * dp), (int) (12 * dp), (int) (10 * dp));
                tvLesson.setTextColor(ContextCompat.getColor(
                        ctx, isCurrent ? R.color.primary : (isDone ? R.color.status_success : R.color.on_surface_variant)
                ));
                if (isCurrent) {
                    tvLesson.setTypeface(null, Typeface.BOLD);
                    tvLesson.setBackgroundResource(R.drawable.bg_rounded_12);
                    tvLesson.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.accent_cyan_subtle)));
                }
                final long lid = lesson.id;
                tvLesson.setOnClickListener(v -> loadRoom(lid));
                binding.layoutPlayerCurriculum.addView(tvLesson);
            }
        }
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.playerErrorBanner.errorBannerContainer,
                    binding.playerErrorBanner.errorBannerText,
                    msg
            );
        }
    }

    @Override
    public void onPause() {
        if (binding != null) {
            binding.webViewLessonVideo.onPause();
        }
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            binding.webViewLessonVideo.onResume();
        }
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            android.webkit.WebView wv = binding.webViewLessonVideo;
            wv.stopLoading();
            wv.setWebViewClient(new WebViewClient());
            android.view.ViewParent parent = wv.getParent();
            if (parent instanceof ViewGroup) {
                ((ViewGroup) parent).removeView(wv);
            }
            wv.destroy();
            binding = null;
        }
        super.onDestroyView();
    }
}
