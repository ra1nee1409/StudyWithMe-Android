package com.studywithme.android.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.BuildConfig;
import com.studywithme.android.core.storage.TokenManager;

import java.io.IOException;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Attaches Authorization: Bearer <JWT> header to first-party API requests and clears stale sessions on 401.
 */
public class AuthInterceptor implements Interceptor {

    public interface SessionExpiredListener {
        void onSessionExpired();
    }

    @Nullable
    private static volatile SessionExpiredListener sessionExpiredListener;

    public static void setSessionExpiredListener(@Nullable SessionExpiredListener listener) {
        sessionExpiredListener = listener;
    }

    private final TokenManager tokenManager;
    @Nullable
    private final String apiHost;

    public AuthInterceptor(@NonNull TokenManager tokenManager) {
        this(tokenManager, BuildConfig.API_BASE_URL);
    }

    public AuthInterceptor(@NonNull TokenManager tokenManager, @NonNull String apiBaseUrl) {
        this.tokenManager = tokenManager;
        HttpUrl parsed = HttpUrl.parse(apiBaseUrl);
        this.apiHost = parsed != null ? parsed.host() : null;
    }

    public static boolean isPublicAuthPath(@Nullable String path) {
        if (path == null) {
            return false;
        }
        return path.contains("/api/auth/dang-nhap")
                || path.contains("/api/auth/dang-ky")
                || path.contains("/api/auth/check-email");
    }

    public static boolean isSameHost(@Nullable String expectedHost, @Nullable String requestHost) {
        return expectedHost != null && requestHost != null && expectedHost.equalsIgnoreCase(requestHost);
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();
        if (!isSameHost(apiHost, originalRequest.url().host())) {
            return chain.proceed(originalRequest);
        }

        boolean isAuthEndpoint = isPublicAuthPath(originalRequest.url().encodedPath());
        String token = tokenManager.getAccessToken();
        if (isAuthEndpoint || token == null || token.trim().isEmpty()) {
            return chain.proceed(originalRequest);
        }

        Request authenticatedRequest = originalRequest.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        Response response = chain.proceed(authenticatedRequest);
        if (response.code() == 401) {
            // Clear expired or invalid JWT so the app prompts re-authentication cleanly (once across parallel requests).
            if (tokenManager.clearSession()) {
                SessionExpiredListener listener = sessionExpiredListener;
                if (listener != null) {
                    listener.onSessionExpired();
                }
            }
        }
        return response;
    }
}
