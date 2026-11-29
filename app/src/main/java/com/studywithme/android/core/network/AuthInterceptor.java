package com.studywithme.android.core.network;

import androidx.annotation.NonNull;

import com.studywithme.android.core.storage.TokenManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Attaches Authorization: Bearer <JWT> header and clears stale sessions on 401 responses.
 */
public class AuthInterceptor implements Interceptor {

    private final TokenManager tokenManager;

    public AuthInterceptor(@NonNull TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();
        String path = originalRequest.url().encodedPath();
        boolean isAuthEndpoint = path.contains("/api/auth/dang-nhap")
                || path.contains("/api/auth/dang-ky")
                || path.contains("/api/auth/check-email");

        String token = tokenManager.getAccessToken();
        if (isAuthEndpoint || token == null || token.trim().isEmpty()) {
            return chain.proceed(originalRequest);
        }

        Request authenticatedRequest = originalRequest.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        Response response = chain.proceed(authenticatedRequest);
        if (response.code() == 401) {
            // Clear expired or invalid JWT so the app prompts re-authentication cleanly.
            tokenManager.clearSession();
        }
        return response;
    }
}
