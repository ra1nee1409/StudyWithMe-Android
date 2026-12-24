package com.studywithme.android.feature.profile.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentEditProfileBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.profile.data.ProfileDtos;
import com.studywithme.android.feature.profile.data.ProfileRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditProfileFragment extends Fragment {

    private FragmentEditProfileBinding binding;
    private ProfileRepository repository;
    private TokenManager tokenManager;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ProfileRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());

        if (tokenManager.getEmail() != null) {
            binding.etEditEmail.setText(tokenManager.getEmail());
        }
        if (tokenManager.getFullName() != null) {
            binding.etEditFullName.setText(tokenManager.getFullName());
        }

        binding.btnSaveProfile.setOnClickListener(v -> saveProfile());
        loadCurrentProfile();
    }

    private void loadCurrentProfile() {
        repository.getProfile().enqueue(new Callback<ApiResponse<ProfileDtos.ProfileDto>>() {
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
                    if (p.email != null) {
                        binding.etEditEmail.setText(p.email);
                    }
                    if (p.hoTen != null) {
                        binding.etEditFullName.setText(p.hoTen);
                    }
                    if (p.soDienThoai != null) {
                        binding.etEditPhone.setText(p.soDienThoai);
                    }
                    if (p.anhDaiDien != null) {
                        binding.etEditAvatarUrl.setText(p.anhDaiDien);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<ProfileDtos.ProfileDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private void saveProfile() {
        if (binding == null) {
            return;
        }
        UiComponentHelper.hideKeyboard(binding.etEditFullName);
        String name = binding.etEditFullName.getText() != null ? binding.etEditFullName.getText().toString() : "";
        String phone = binding.etEditPhone.getText() != null ? binding.etEditPhone.getText().toString() : "";
        String avatar = binding.etEditAvatarUrl.getText() != null ? binding.etEditAvatarUrl.getText().toString() : "";

        String validationErr = ProfileDtos.validateUpdateProfile(name, phone);
        if (validationErr != null) {
            showError(validationErr);
            return;
        }

        showError(null);
        setLoading(true);
        repository.updateProfile(name, phone, avatar).enqueue(new Callback<ApiResponse<String>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<String>> call,
                    @NonNull Response<ApiResponse<String>> response
            ) {
                if (binding == null) {
                    return;
                }
                setLoading(false);
                ApiResponse<String> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    String token = tokenManager.getAccessToken();
                    if (token != null) {
                        String effectiveAvatar = !avatar.trim().isEmpty() ? avatar.trim() : tokenManager.getAvatarUrl();
                        tokenManager.saveFullSession(
                                token,
                                tokenManager.getUserId(),
                                tokenManager.getEmail(),
                                name.trim(),
                                tokenManager.getRole(),
                                effectiveAvatar
                        );
                    }
                    UiComponentHelper.showToastMessage(binding.getRoot(), "Cập nhật hồ sơ thành công!");
                    if (isAdded()) {
                        try {
                            Navigation.findNavController(binding.getRoot()).navigateUp();
                        } catch (IllegalStateException ignored) {
                        }
                    }
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể cập nhật hồ sơ"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<String>> call, @NonNull Throwable t) {
                if (binding != null) {
                    setLoading(false);
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnSaveProfile.setEnabled(!loading);
        binding.btnSaveProfile.setText(loading ? "" : "Lưu thay đổi");
        binding.progressEditProfile.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.editProfileErrorBanner.errorBannerContainer,
                    binding.editProfileErrorBanner.errorBannerText,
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
