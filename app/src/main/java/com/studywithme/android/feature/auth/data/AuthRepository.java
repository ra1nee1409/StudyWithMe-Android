package com.studywithme.android.feature.auth.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.di.NetworkModule;

import java.util.Map;

import retrofit2.Call;

public class AuthRepository {

    private final AuthApi authApi;
    private final TokenManager tokenManager;

    public AuthRepository(@NonNull Context context) {
        this.authApi = NetworkModule.createService(context, AuthApi.class);
        this.tokenManager = NetworkModule.provideTokenManager(context);
    }

    @NonNull
    public Call<ApiResponse<AuthDtos.AuthData>> login(@NonNull String email, @NonNull String password) {
        return authApi.login(new AuthDtos.LoginRequest(email, password));
    }

    @NonNull
    public Call<ApiResponse<String>> register(
            @NonNull String fullName,
            @NonNull String email,
            @NonNull String password,
            @Nullable String phone
    ) {
        return authApi.register(new AuthDtos.RegisterRequest(fullName, email, password, phone));
    }

    @NonNull
    public Call<ApiResponse<AuthDtos.CheckEmailData>> checkEmail(@NonNull String email) {
        return authApi.checkEmail(email.trim().toLowerCase());
    }

    @NonNull
    public Call<ApiResponse<Map<String, Object>>> getCurrentUser() {
        return authApi.getCurrentUser();
    }

    public void saveSession(@NonNull AuthDtos.AuthData data) {
        if (data.accessToken != null && !data.accessToken.trim().isEmpty()) {
            tokenManager.saveFullSession(
                    data.accessToken,
                    data.getUserIdAsString(),
                    data.email,
                    data.hoTen,
                    data.getPrimaryRole(),
                    data.anhDaiDien
            );
        }
    }

    public boolean isLoggedIn() {
        return tokenManager.isLoggedIn();
    }

    public void logout() {
        tokenManager.clearSession();
    }
}
