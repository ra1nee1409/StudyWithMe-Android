package com.studywithme.android.feature.chat.data;

import android.content.Context;

import androidx.annotation.NonNull;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.di.NetworkModule;

import java.util.List;

import retrofit2.Call;

public class ChatRepository {

    private final ChatApi chatApi;

    public ChatRepository(@NonNull Context context) {
        this.chatApi = NetworkModule.createService(context, ChatApi.class);
    }

    @NonNull
    public ChatApi getApi() {
        return chatApi;
    }

    @NonNull
    public Call<ApiResponse<List<ChatDtos.ConversationDto>>> getConversations() {
        return chatApi.getConversations();
    }

    @NonNull
    public Call<ApiResponse<List<ChatDtos.MessageDto>>> getMessages(@NonNull String conversationId) {
        return chatApi.getMessages(conversationId);
    }

    @NonNull
    public Call<ApiResponse<ChatDtos.MessageDto>> sendMessage(long receiverId, @NonNull String content) {
        return chatApi.sendMessage(new ChatDtos.SendMessageRequest(receiverId, content));
    }

    @NonNull
    public Call<ApiResponse<Integer>> markConversationRead(@NonNull String conversationId) {
        return chatApi.markConversationRead(conversationId);
    }

    @NonNull
    public Call<ApiResponse<ChatDtos.ConversationDto>> getOrCreateWithUser(long targetUserId) {
        return chatApi.getOrCreateWithUser(targetUserId);
    }
}
