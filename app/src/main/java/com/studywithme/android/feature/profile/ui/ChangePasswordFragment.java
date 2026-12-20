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
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentChangePasswordBinding;
import com.studywithme.android.feature.profile.data.ProfileDtos;
import com.studywithme.android.feature.profile.data.ProfileRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChangePasswordFragment extends Fragment {

    private FragmentChangePasswordBinding binding;
    private ProfileRepository repository;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentChangePasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ProfileRepository(requireContext());
        binding.btnSubmitChangePassword.setOnClickListener(v -> submitChangePassword());
    }

    private void submitChangePassword() {
        if (binding == null) {
            return;
        }
        UiComponentHelper.hideKeyboard(binding.etConfirmNewPassword);
        String cur = binding.etCurrentPassword.getText() != null ? binding.etCurrentPassword.getText().toString() : "";
        String next = binding.etNewPassword.getText() != null ? binding.etNewPassword.getText().toString() : "";
        String conf = binding.etConfirmNewPassword.getText() != null ? binding.etConfirmNewPassword.getText().toString() : "";

        String err = ProfileDtos.validateChangePassword(cur, next, conf);
        if (err != null) {
            showError(err);
            return;
        }

        showError(null);
        setLoading(true);
        repository.changePassword(cur, next, conf).enqueue(new Callback<ApiResponse<String>>() {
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
                    if (body.getData() != null && !body.getData().trim().isEmpty()) {
                        com.studywithme.android.di.NetworkModule.provideTokenManager(requireContext())
                                .updateAccessToken(body.getData().trim());
                    }
                    UiComponentHelper.showToastMessage(binding.getRoot(), "Đổi mật khẩu thành công!");
                    if (isAdded()) {
                        try {
                            Navigation.findNavController(binding.getRoot()).navigateUp();
                        } catch (IllegalStateException ignored) {
                        }
                    }
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể đổi mật khẩu"));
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
        binding.btnSubmitChangePassword.setEnabled(!loading);
        binding.btnSubmitChangePassword.setText(loading ? "" : "Đổi mật khẩu");
        binding.progressChangePassword.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.changePasswordErrorBanner.errorBannerContainer,
                    binding.changePasswordErrorBanner.errorBannerText,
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
