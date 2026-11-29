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
import com.studywithme.android.databinding.FragmentRegisterBinding;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.etRegEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus && binding != null && binding.etRegEmail.getText() != null) {
                viewModel.checkEmailAvailability(binding.etRegEmail.getText().toString());
            }
        });

        binding.btnRegisterSubmit.setOnClickListener(v -> submitRegister());
        binding.etRegConfirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitRegister();
                return true;
            }
            return false;
        });

        binding.btnBackToLogin.setOnClickListener(v ->
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_register_to_login, null)
        );

        viewModel.emailCheckHint.observe(getViewLifecycleOwner(), hint -> {
            if (binding != null) {
                binding.tilRegEmail.setError(hint);
            }
        });

        viewModel.registerState.observe(getViewLifecycleOwner(), state -> {
            if (state == null || binding == null) {
                return;
            }
            boolean loading = state.isLoading();
            setLoadingUi(loading);

            if (state.isError()) {
                UiComponentHelper.showErrorBanner(
                        binding.registerErrorBanner.errorBannerContainer,
                        binding.registerErrorBanner.errorBannerText,
                        state.getErrorMessage()
                );
            } else {
                UiComponentHelper.showErrorBanner(
                        binding.registerErrorBanner.errorBannerContainer,
                        binding.registerErrorBanner.errorBannerText,
                        null
                );
            }

            if (state.isSuccess()) {
                String message = state.getData() != null
                        ? state.getData()
                        : "Đăng ký thành công! Vui lòng đăng nhập.";
                UiComponentHelper.showToastMessage(binding.getRoot(), message);
                String registeredEmail = binding.etRegEmail.getText() != null
                        ? binding.etRegEmail.getText().toString().trim()
                        : "";
                viewModel.resetRegisterState();
                Bundle args = new Bundle();
                args.putString(LoginFragment.ARG_PREFILL_EMAIL, registeredEmail);
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_register_to_login, args);
            }
        });
    }

    private void submitRegister() {
        if (binding == null) {
            return;
        }
        UiComponentHelper.hideKeyboard(binding.etRegConfirmPassword);
        String fullName = textOf(binding.etRegFullName.getText());
        String email = textOf(binding.etRegEmail.getText());
        String phone = textOf(binding.etRegPhone.getText());
        String password = textOf(binding.etRegPassword.getText());
        String confirm = textOf(binding.etRegConfirmPassword.getText());
        viewModel.register(fullName, email, phone, password, confirm);
    }

    @NonNull
    private static String textOf(@Nullable CharSequence cs) {
        return cs != null ? cs.toString() : "";
    }

    private void setLoadingUi(boolean loading) {
        binding.btnRegisterSubmit.setEnabled(!loading);
        binding.btnRegisterSubmit.setText(loading ? "" : "Đăng ký tài khoản");
        binding.progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.etRegFullName.setEnabled(!loading);
        binding.etRegEmail.setEnabled(!loading);
        binding.etRegPhone.setEnabled(!loading);
        binding.etRegPassword.setEnabled(!loading);
        binding.etRegConfirmPassword.setEnabled(!loading);
        binding.btnBackToLogin.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
