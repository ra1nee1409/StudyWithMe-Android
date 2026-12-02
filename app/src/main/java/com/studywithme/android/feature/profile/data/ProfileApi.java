package com.studywithme.android.feature.profile.data;

import com.studywithme.android.core.network.ApiResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;

/**
 * Retrofit endpoints matching StudyWithMe Spring Boot ProfileApiController (/api/profile/**).
 */
public interface ProfileApi {

    @GET("api/profile/me")
    Call<ApiResponse<ProfileDtos.ProfileDto>> getProfile();

    @PUT("api/profile/cap-nhat")
    Call<ApiResponse<String>> updateProfile(@Body ProfileDtos.UpdateProfileRequest body);

    @POST("api/profile/doi-mat-khau")
    Call<ApiResponse<String>> changePassword(@Body ProfileDtos.ChangePasswordRequest body);
}
