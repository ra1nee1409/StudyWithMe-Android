package com.studywithme.android.feature.auth.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.studywithme.android.R;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    public static final String ARG_PREFILL_EMAIL = "prefill_email";

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        Bundle args = getArguments();
        if (args != null) {
            String prefill = args.getString(ARG_PREFILL_EMAIL);
            if (prefill != null && !prefill.trim().isEmpty()) {
                binding.etLoginEmail.setText(prefill.trim());
            }
        }

        binding.btnLoginSubmit.setOnClickListener(v -> submitLogin());
        binding.etLoginPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitLogin();
                return true;
            }
            return false;
        });

        binding.btnGoToRegister.setOnClickListener(v ->
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_login_to_register, null)
        );
        binding.btnContinueGuest.setOnClickListener(v ->
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_login_to_home, null)
        );

        viewModel.authState.observe(getViewLifecycleOwner(), state -> {
            if (state == null || binding == null) {
                return;
            }
            boolean loading = state.isLoading();
            setLoadingUi(loading);

            if (state.isError()) {
                UiComponentHelper.showErrorBanner(
                        binding.loginErrorBanner.errorBannerContainer,
                        binding.loginErrorBanner.errorBannerText,
                        state.getErrorMessage()
                );
            } else {
                UiComponentHelper.showErrorBanner(
                        binding.loginErrorBanner.errorBannerContainer,
                        binding.loginErrorBanner.errorBannerText,
                        null
                );
            }

            if (state.isSuccess() && state.getData() != null) {
                String greetingName = state.getData().hoTen != null ? state.getData().hoTen : "học viên";
                UiComponentHelper.showToastMessage(binding.getRoot(), "Xin chào " + greetingName + "!");
                viewModel.resetLoginState();
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_login_to_home, null);
            }
        });
    }

    private void submitLogin() {
        if (binding == null) {
            return;
        }
        UiComponentHelper.hideKeyboard(binding.etLoginPassword);
        String email = binding.etLoginEmail.getText() != null
                ? binding.etLoginEmail.getText().toString()
                : "";
        String password = binding.etLoginPassword.getText() != null
                ? binding.etLoginPassword.getText().toString()
                : "";
        viewModel.login(email, password);
    }

    private void setLoadingUi(boolean loading) {
        binding.btnLoginSubmit.setEnabled(!loading);
        binding.btnLoginSubmit.setText(loading ? "" : getString(R.string.title_login));
        binding.progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.etLoginEmail.setEnabled(!loading);
        binding.etLoginPassword.setEnabled(!loading);
        binding.btnGoToRegister.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
