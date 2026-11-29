package com.studywithme.android.feature.profile.ui;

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
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentProfileBinding;
import com.studywithme.android.di.NetworkModule;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private TokenManager tokenManager;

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

        binding.btnWalletPromos.setOnClickListener(v ->
                UiComponentHelper.showToastMessage(binding.getRoot(), "Bạn có 250.000đ xu ưu đãi khả dụng")
        );
        binding.rowPaymentHistory.setOnClickListener(v ->
                UiComponentHelper.showToastMessage(binding.getRoot(), "Lịch sử học phí sẽ đồng bộ ở WBS 7")
        );
        binding.rowPolicy.setOnClickListener(v ->
                UiComponentHelper.showToastMessage(binding.getRoot(), "Cam kết hoàn tiền 100% trong 30 ngày đầu")
        );
        binding.switchReminders.setOnCheckedChangeListener((buttonView, isChecked) ->
                UiComponentHelper.showToastMessage(
                        binding.getRoot(),
                        isChecked ? "Đã bật nhắc lịch học trước 30 phút" : "Đã tắt nhắc lịch học"
                )
        );

        binding.rowChangePassword.setOnClickListener(v -> {
            if (!requireLoggedIn()) {
                return;
            }
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_profile_to_change_password, null);
        });

        binding.btnLogout.setOnClickListener(v -> {
            if (tokenManager.isLoggedIn()) {
                tokenManager.clearSession();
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
        }
    }

    private void renderSessionState() {
        Context ctx = requireContext();
        if (tokenManager.isLoggedIn()) {
            String name = tokenManager.getFullName();
            String email = tokenManager.getEmail();
            binding.tvProfileName.setText(name != null && !name.isEmpty() ? name : "Học viên StudyWithMe");
            binding.tvProfileSubtitle.setText("Học viên đã đăng nhập");
            binding.tvProfileContact.setText(email != null && !email.isEmpty() ? email + " •" : "Tài khoản xác thực •");
            binding.ivProfileVerified.setVisibility(View.VISIBLE);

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
            binding.tvProfileContact.setText("Chế độ xem thử •");
            binding.ivProfileVerified.setVisibility(View.GONE);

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
