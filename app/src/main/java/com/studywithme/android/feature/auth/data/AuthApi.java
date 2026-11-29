package com.studywithme.android.feature.auth.data;

import com.studywithme.android.core.network.ApiResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit endpoints matching StudyWithMe Spring Boot AuthController (/api/auth/**).
 */
public interface AuthApi {

    @POST("api/auth/dang-nhap")
    Call<ApiResponse<AuthDtos.AuthData>> login(@Body AuthDtos.LoginRequest request);

    @POST("api/auth/dang-ky")
    Call<ApiResponse<String>> register(@Body AuthDtos.RegisterRequest request);

    @GET("api/auth/check-email")
    Call<ApiResponse<AuthDtos.CheckEmailData>> checkEmail(@Query("email") String email);

    @GET("api/auth/me")
    Call<ApiResponse<Map<String, Object>>> getCurrentUser();
}
