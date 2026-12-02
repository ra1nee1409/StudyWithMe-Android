package com.studywithme.android.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/**
 * Extracts user-facing Vietnamese error messages from Spring Boot GlobalExceptionHandler payloads.
 */
public final class ApiErrorParser {

    private ApiErrorParser() {
    }

    @NonNull
    public static String fromResponse(@Nullable Response<?> response, @NonNull String fallback) {
        if (response == null) {
            return fallback;
        }
        try (ResponseBody errorBody = response.errorBody()) {
            if (errorBody != null) {
                String raw = errorBody.string();
                String parsed = parseErrorJson(raw);
                if (parsed != null) {
                    return parsed;
                }
            }
        } catch (IOException ignored) {
        }
        if (response.code() == 401) {
            return "Phiên đăng nhập hết hạn hoặc thông tin xác thực không đúng.";
        }
        if (response.code() == 403) {
            return "Bạn không có quyền thực hiện thao tác này.";
        }
        return fallback + " (HTTP " + response.code() + ")";
    }

    @Nullable
    public static String parseErrorJson(@Nullable String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return null;
        }
        try {
            JsonElement element = JsonParser.parseString(rawJson);
            if (!element.isJsonObject()) {
                return null;
            }
            JsonObject obj = element.getAsJsonObject();
            String msg = readNonBlankString(obj, "thongBao");
            if (msg != null) {
                return msg;
            }
            msg = readNonBlankString(obj, "message");
            if (msg != null) {
                return msg;
            }
            return readNonBlankString(obj, "error");
        } catch (Exception ignored) {
            return null;
        }
    }

    @NonNull
    public static String fromThrowable(@Nullable Throwable t) {
        if (t instanceof ConnectException || t instanceof UnknownHostException) {
            return "Không thể kết nối tới máy chủ. Vui lòng kiểm tra mạng hoặc server backend.";
        }
        if (t instanceof SocketTimeoutException) {
            return "Kết nối quá thời gian chờ. Vui lòng thử lại.";
        }
        if (t instanceof IOException) {
            return "Lỗi kết nối mạng. Vui lòng kiểm tra đường truyền và thử lại.";
        }
        if (t != null && t.getMessage() != null && !t.getMessage().trim().isEmpty()) {
            return t.getMessage();
        }
        return "Đã xảy ra lỗi kết nối. Vui lòng thử lại.";
    }

    @Nullable
    private static String readNonBlankString(@NonNull JsonObject obj, @NonNull String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        try {
            String value = obj.get(key).getAsString();
            return value != null && !value.trim().isEmpty() ? value.trim() : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}
