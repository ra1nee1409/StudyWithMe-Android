package com.studywithme.android.feature.profile.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.di.NetworkModule;

import retrofit2.Call;

public class ProfileRepository {

    private final ProfileApi profileApi;

    public ProfileRepository(@NonNull Context context) {
        this.profileApi = NetworkModule.createService(context, ProfileApi.class);
    }

    @NonNull
    public ProfileApi getApi() {
        return profileApi;
    }

    @NonNull
    public Call<ApiResponse<ProfileDtos.ProfileDto>> getProfile() {
        return profileApi.getProfile();
    }

    @NonNull
    public Call<ApiResponse<String>> updateProfile(
            @NonNull String fullName,
            @Nullable String phone,
            @Nullable String avatarUrl
    ) {
        return profileApi.updateProfile(new ProfileDtos.UpdateProfileRequest(fullName, phone, avatarUrl));
    }

    @NonNull
    public Call<ApiResponse<String>> changePassword(
            @NonNull String currentPassword,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        return profileApi.changePassword(
                new ProfileDtos.ChangePasswordRequest(currentPassword, newPassword, confirmPassword)
        );
    }

    @NonNull
    public Call<ApiResponse<String>> deleteMyAccount(@NonNull String currentPassword) {
        return profileApi.deleteMyAccount(java.util.Collections.singletonMap("matKhauHienTai", currentPassword));
    }
}
