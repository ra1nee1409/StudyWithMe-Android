package com.studywithme.android.feature.profile.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.studywithme.android.MainActivity;
import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentProfileBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.course.data.CourseDtos;
import com.studywithme.android.feature.course.data.CourseRepository;
import com.studywithme.android.feature.home.data.HomeModels;
import com.studywithme.android.feature.profile.data.ProfileDtos;
import com.studywithme.android.feature.profile.data.ProfileRepository;
import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.data.TutorRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private TokenManager tokenManager;
    private ProfileRepository profileRepository;
    private CourseRepository courseRepository;
    private TutorRepository tutorRepository;
    private final List<CourseDtos.OrderDto> cachedOrders = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tokenManager = NetworkModule.provideTokenManager(requireContext());
        profileRepository = new ProfileRepository(requireContext());
        courseRepository = new CourseRepository(requireContext());
        tutorRepository = new TutorRepository(requireContext());

        renderSessionState();

        View.OnClickListener openEdit = v -> {
            if (!requireLoggedIn()) {
                return;
            }
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_profile_to_edit, null);
        };
        binding.btnEditAvatar.setOnClickListener(openEdit);
        binding.rowEditProfile.setOnClickListener(openEdit);

        binding.rowTutorReports.setOnClickListener(v -> switchTab(R.id.courseListFragment));
        binding.rowFavoriteTutors.setOnClickListener(v -> switchTab(R.id.tutorListFragment));
        binding.btnTopUpSessions.setOnClickListener(v -> switchTab(R.id.tutorListFragment));

        View.OnClickListener openOrders = v -> {
            if (!requireLoggedIn()) {
                return;
            }
            showOrderHistoryDialog();
        };
        binding.btnWalletPromos.setOnClickListener(openOrders);
        binding.rowPaymentHistory.setOnClickListener(openOrders);
        binding.tvProfileOrderCount.setOnClickListener(openOrders);

        binding.rowPolicy.setOnClickListener(v ->
                UiComponentHelper.showToastMessage(binding.getRoot(), "Cam kết hoàn tiền 100% trong 30 ngày đầu")
        );
        binding.switchReminders.setChecked(tokenManager.isRemindersEnabled());
        binding.switchReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tokenManager.setRemindersEnabled(isChecked);
            UiComponentHelper.showToastMessage(
                    binding.getRoot(),
                    isChecked ? "Đã bật nhắc lịch học trước 30 phút" : "Đã tắt nhắc lịch học"
            );
        });

        binding.rowChangePassword.setOnClickListener(v -> {
            if (!requireLoggedIn()) {
                return;
            }
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_profile_to_change_password, null);
        });

        binding.btnLogout.setOnClickListener(v -> {
            if (tokenManager.isLoggedIn()) {
                tokenManager.clearSession();
                cachedOrders.clear();
                UiComponentHelper.showToastMessage(binding.getRoot(), "Đã đăng xuất tài khoản");
            }
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_profile_to_login, null);
        });

        binding.rowSupportHotline.setOnClickListener(v ->
                UiComponentHelper.openDialer(requireContext(), getString(R.string.hotline_uri))
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && tokenManager != null) {
            renderSessionState();
            if (tokenManager.isLoggedIn()) {
                syncLiveProfileAndStats();
            }
        }
    }

    private void syncLiveProfileAndStats() {
        profileRepository.getProfile().enqueue(new Callback<ApiResponse<ProfileDtos.ProfileDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<ProfileDtos.ProfileDto>> call,
                    @NonNull Response<ApiResponse<ProfileDtos.ProfileDto>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<ProfileDtos.ProfileDto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    ProfileDtos.ProfileDto p = body.getData();
                    String token = tokenManager.getAccessToken();
                    if (token != null && p.hoTen != null) {
                        tokenManager.saveFullSession(
                                token,
                                p.id != null ? String.valueOf(p.id) : tokenManager.getUserId(),
                                p.email != null ? p.email : tokenManager.getEmail(),
                                p.hoTen,
                                tokenManager.getRole(),
                                p.anhDaiDien
                        );
                    }
                    renderSessionState();
                } else if (response.code() == 401) {
                    renderSessionState();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<ProfileDtos.ProfileDto>> call, @NonNull Throwable t) {
            }
        });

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
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    binding.tvStatBookingsCount.setText(String.format(Locale.US, "%d ca học", body.getData().size()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<TutorDtos.Booking1k1Dto>>> call, @NonNull Throwable t) {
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
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    binding.tvStatCoursesCount.setText(String.format(Locale.US, "%d khóa học", body.getData().size()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<CourseDtos.EnrolledCourseDto>>> call, @NonNull Throwable t) {
            }
        });

        courseRepository.getOrderHistory().enqueue(new Callback<ApiResponse<List<CourseDtos.OrderDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<CourseDtos.OrderDto>>> call,
                    @NonNull Response<ApiResponse<List<CourseDtos.OrderDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<CourseDtos.OrderDto>> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    cachedOrders.clear();
                    cachedOrders.addAll(body.getData());
                    binding.tvProfileOrderCount.setText(String.format(Locale.US, "%d đơn hàng ›", cachedOrders.size()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<CourseDtos.OrderDto>>> call, @NonNull Throwable t) {
            }
        });
    }

    private void showOrderHistoryDialog() {
        StringBuilder sb = new StringBuilder();
        if (cachedOrders.isEmpty()) {
            sb.append("Bạn chưa có đơn hàng khóa học nào.");
        } else {
            for (CourseDtos.OrderDto order : cachedOrders) {
                if (order == null) {
                    continue;
                }
                sb.append("• ").append(order.maDonHang != null ? order.maDonHang : ("#" + order.id))
                        .append("\n  Số tiền: ").append(HomeModels.formatVnd(order.tongTienThanhToan))
                        .append(" | ").append(order.trangThaiThanhToan != null ? order.trangThaiThanhToan : "");
                if (order.chiTiet != null && !order.chiTiet.isEmpty()) {
                    for (CourseDtos.OrderItemDto item : order.chiTiet) {
                        if (item != null && item.tenSanPham != null) {
                            sb.append("\n  - ").append(item.tenSanPham);
                        }
                    }
                }
                sb.append("\n\n");
            }
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Lịch sử đơn hàng")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void renderSessionState() {
        Context ctx = requireContext();
        if (tokenManager.isLoggedIn()) {
            String name = tokenManager.getFullName();
            String email = tokenManager.getEmail();
            binding.tvProfileName.setText(name != null && !name.isEmpty() ? name : "Học viên StudyWithMe");
            binding.tvProfileSubtitle.setText("Học viên đã đăng nhập");
            binding.tvProfileContact.setText(email != null && !email.isEmpty() ? email : "Tài khoản đã xác thực");
            binding.ivProfileVerified.setVisibility(View.VISIBLE);
            String avatarUrl = tokenManager.getAvatarUrl();
            if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
                binding.ivProfileAvatar.setImageTintList(null);
                binding.ivProfileAvatar.setPadding(0, 0, 0, 0);
                com.studywithme.android.core.ui.NetworkImageLoader.load(
                        binding.ivProfileAvatar, avatarUrl, R.drawable.ic_person
                );
            } else {
                int pad = Math.round(16f * ctx.getResources().getDisplayMetrics().density);
                binding.ivProfileAvatar.setPadding(pad, pad, pad, pad);
                binding.ivProfileAvatar.setImageResource(R.drawable.ic_person);
                binding.ivProfileAvatar.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary)));
            }

            binding.btnLogout.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.error_container))
            );
            binding.tvLogoutLabel.setText("Đăng xuất tài khoản");
            binding.tvLogoutLabel.setTextColor(ContextCompat.getColor(ctx, R.color.error));
            binding.ivLogoutIcon.setImageTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.error))
            );
        } else {
            binding.tvProfileName.setText("Khách StudyWithMe");
            binding.tvProfileSubtitle.setText("Đăng nhập để đồng bộ lớp học & lịch 1-1");
            binding.tvProfileContact.setText("Chế độ xem thử");
            binding.ivProfileVerified.setVisibility(View.GONE);
            int pad = Math.round(16f * ctx.getResources().getDisplayMetrics().density);
            binding.ivProfileAvatar.setPadding(pad, pad, pad, pad);
            binding.ivProfileAvatar.setImageResource(R.drawable.ic_person);
            binding.ivProfileAvatar.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary)));
            binding.tvStatBookingsCount.setText("0 ca học");
            binding.tvStatCoursesCount.setText("0 khóa học");
            binding.tvProfileOrderCount.setText("0 đơn hàng ›");

            binding.btnLogout.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary))
            );
            binding.tvLogoutLabel.setText("Đăng nhập / Đăng ký");
            binding.tvLogoutLabel.setTextColor(ContextCompat.getColor(ctx, R.color.on_primary));
            binding.ivLogoutIcon.setImageTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.on_primary))
            );
        }
    }

    private boolean requireLoggedIn() {
        if (tokenManager.isLoggedIn()) {
            return true;
        }
        UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để sử dụng tính năng này");
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_profile_to_login, null);
        return false;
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
