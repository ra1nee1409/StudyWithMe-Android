package com.studywithme.android.feature.chat.data;

import com.studywithme.android.core.network.ApiResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * Retrofit endpoints matching StudyWithMe Spring Boot ChatApiController (/api/chat/**).
 */
public interface ChatApi {

    @GET("api/chat/conversations")
    Call<ApiResponse<List<ChatDtos.ConversationDto>>> getConversations();

    @GET("api/chat/conversations/{id}/messages")
    Call<ApiResponse<List<ChatDtos.MessageDto>>> getMessages(@Path("id") String conversationId);

    @POST("api/chat/messages")
    Call<ApiResponse<ChatDtos.MessageDto>> sendMessage(@Body ChatDtos.SendMessageRequest request);

    @POST("api/chat/conversations/{id}/read")
    Call<ApiResponse<Integer>> markConversationRead(@Path("id") String conversationId);

    @POST("api/chat/conversations/with-user/{targetUserId}")
    Call<ApiResponse<ChatDtos.ConversationDto>> getOrCreateWithUser(@Path("targetUserId") long targetUserId);
}
