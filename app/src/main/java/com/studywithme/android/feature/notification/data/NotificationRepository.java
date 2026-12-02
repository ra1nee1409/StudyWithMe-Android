package com.studywithme.android.feature.notification.data;

import android.content.Context;

import androidx.annotation.NonNull;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.di.NetworkModule;

import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class NotificationRepository {

    private final NotificationApi notificationApi;

    public NotificationRepository(@NonNull Context context) {
        this.notificationApi = NetworkModule.createService(context, NotificationApi.class);
    }

    @NonNull
    public NotificationApi getApi() {
        return notificationApi;
    }

    @NonNull
    public Call<ApiResponse<List<NotificationDtos.NotificationDto>>> getNotifications(int limit) {
        return notificationApi.getNotifications(limit);
    }

    @NonNull
    public Call<ApiResponse<Map<String, Long>>> getUnreadCount() {
        return notificationApi.getUnreadCount();
    }

    @NonNull
    public Call<ApiResponse<Boolean>> markAsRead(long notificationId) {
        return notificationApi.markAsRead(notificationId);
    }

    @NonNull
    public Call<ApiResponse<Integer>> markAllAsRead() {
        return notificationApi.markAllAsRead();
    }
}
