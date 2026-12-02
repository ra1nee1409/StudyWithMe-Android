package com.studywithme.android.feature.notification.data;

import com.studywithme.android.core.network.ApiResponse;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit endpoints matching StudyWithMe Spring Boot ThongBaoApiController (/api/notifications/**).
 */
public interface NotificationApi {

    @GET("api/notifications")
    Call<ApiResponse<List<NotificationDtos.NotificationDto>>> getNotifications(@Query("limit") int limit);

    @GET("api/notifications/unread-count")
    Call<ApiResponse<Map<String, Long>>> getUnreadCount();

    @POST("api/notifications/{id}/read")
    Call<ApiResponse<Boolean>> markAsRead(@Path("id") long notificationId);

    @POST("api/notifications/read-all")
    Call<ApiResponse<Integer>> markAllAsRead();
}
