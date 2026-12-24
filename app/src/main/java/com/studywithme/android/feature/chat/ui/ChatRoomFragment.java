package com.studywithme.android.feature.chat.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.Gson;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.StompChatClient;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentChatRoomBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.chat.data.ChatDtos;
import com.studywithme.android.feature.chat.data.ChatRepository;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatRoomFragment extends Fragment {

    private FragmentChatRoomBinding binding;
    private ChatRepository repository;
    private TokenManager tokenManager;
    private StompChatClient stompClient;
    private ChatMessageAdapter adapter;
    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<ChatDtos.MessageDto> messages = new ArrayList<>();

    @Nullable
    private String serverConversationId = null;
    private long targetUserId = 0L;
    private long currentUserId = 0L;
    private String peerName = "Phòng chat";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentChatRoomBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ChatRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());
        stompClient = new StompChatClient(
                NetworkModule.provideOkHttpClient(requireContext()),
                tokenManager
        );

        Bundle args = getArguments();
        if (args != null) {
            serverConversationId = args.getString("serverConversationId", null);
            targetUserId = args.getLong("targetUserId", 0L);
            peerName = args.getString("peerName", peerName);
        }
        binding.tvChatPeerName.setText(peerName);

        currentUserId = parseLongSafe(tokenManager.getUserId());
        adapter = new ChatMessageAdapter(currentUserId);
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        binding.rvChatMessages.setLayoutManager(lm);
        binding.rvChatMessages.setAdapter(adapter);

        binding.btnSendMessage.setOnClickListener(v -> sendCurrentMessage());
        binding.etChatInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrentMessage();
                return true;
            }
            return false;
        });

        if (!tokenManager.isLoggedIn()) {
            binding.tvChatConnectionStatus.setText("Chế độ xem thử (chưa đăng nhập)");
            binding.tvChatRoomEmpty.setVisibility(View.VISIBLE);
            binding.tvChatRoomEmpty.setText("Đăng nhập để nhắn tin trực tiếp realtime với gia sư.");
            binding.btnSendMessage.setEnabled(false);
            return;
        }

        if (serverConversationId != null && !serverConversationId.trim().isEmpty()) {
            loadHistoryAndSubscribe(serverConversationId);
        } else if (targetUserId > 0L) {
            openOrCreateConversation(targetUserId);
        } else {
            binding.tvChatConnectionStatus.setText("Chưa có phòng chat");
            binding.tvChatRoomEmpty.setVisibility(View.VISIBLE);
        }
    }

    private void openOrCreateConversation(long userId) {
        binding.progressChatRoom.setVisibility(View.VISIBLE);
        repository.getOrCreateWithUser(userId).enqueue(new Callback<ApiResponse<ChatDtos.ConversationDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<ChatDtos.ConversationDto>> call,
                    @NonNull Response<ApiResponse<ChatDtos.ConversationDto>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.progressChatRoom.setVisibility(View.GONE);
                ApiResponse<ChatDtos.ConversationDto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null
                        && body.getData().id != null) {
                    serverConversationId = body.getData().id;
                    if (body.getData().tenDoiPhuong != null && !body.getData().tenDoiPhuong.trim().isEmpty()) {
                        peerName = body.getData().tenDoiPhuong.trim();
                        binding.tvChatPeerName.setText(peerName);
                    }
                    loadHistoryAndSubscribe(serverConversationId);
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể mở cuộc trò chuyện (kiểm tra MongoDB)"));
                    binding.tvChatConnectionStatus.setText("Ngoại tuyến");
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<ChatDtos.ConversationDto>> call, @NonNull Throwable t) {
                if (binding != null) {
                    binding.progressChatRoom.setVisibility(View.GONE);
                    showError(ApiErrorParser.fromThrowable(t));
                    binding.tvChatConnectionStatus.setText("Ngoại tuyến");
                }
            }
        });
    }

    private void loadHistoryAndSubscribe(@NonNull String convId) {
        binding.progressChatRoom.setVisibility(View.VISIBLE);
        repository.getMessages(convId).enqueue(new Callback<ApiResponse<List<ChatDtos.MessageDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<ChatDtos.MessageDto>>> call,
                    @NonNull Response<ApiResponse<List<ChatDtos.MessageDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.progressChatRoom.setVisibility(View.GONE);
                ApiResponse<List<ChatDtos.MessageDto>> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    List<ChatDtos.MessageDto> existing = new java.util.ArrayList<>(messages);
                    messages.clear();
                    messages.addAll(body.getData());
                    for (ChatDtos.MessageDto m : existing) {
                        addIfNotDuplicate(m);
                    }
                    submitMessages();
                    markReadQuietly(convId);
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể tải lịch sử tin nhắn"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<ChatDtos.MessageDto>>> call, @NonNull Throwable t) {
                if (binding != null) {
                    binding.progressChatRoom.setVisibility(View.GONE);
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });

        connectStompRoom(convId);
    }

    private void connectStompRoom(@NonNull String convId) {
        if (stompClient == null) {
            return;
        }
        stompClient.connect(new StompChatClient.Listener() {
            @Override
            public void onConnected() {
                reconnectAttempts = 0;
                stompClient.subscribe("sub-room-" + convId, "/topic/conversations/" + convId);
                mainHandler.post(() -> {
                    if (binding != null) {
                        binding.tvChatConnectionStatus.setText("Trực tuyến • Realtime STOMP");
                    }
                });
            }

            @Override
            public void onMessage(@NonNull String destination, @NonNull String body) {
                try {
                    ChatDtos.MessageDto incoming = gson.fromJson(body, ChatDtos.MessageDto.class);
                    if (incoming != null && incoming.noiDung != null) {
                        mainHandler.post(() -> {
                            if (binding == null) {
                                return;
                            }
                            appendIfNotDuplicate(incoming);
                            if (incoming.nguoiGuiId == null || incoming.nguoiGuiId != currentUserId) {
                                markReadQuietly(convId);
                            }
                        });
                    }
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onError(@NonNull Throwable throwable) {
                mainHandler.post(() -> {
                    if (binding != null) {
                        if (throwable instanceof SecurityException && "HTTP_401".equals(throwable.getMessage())) {
                            binding.tvChatConnectionStatus.setText("Phiên đăng nhập đã hết hạn");
                            return;
                        }
                        binding.tvChatConnectionStatus.setText("Mất kết nối realtime — đang thử lại...");
                        scheduleReconnect(convId);
                    }
                });
            }

            @Override
            public void onDisconnected() {
                mainHandler.post(() -> {
                    if (binding != null) {
                        binding.tvChatConnectionStatus.setText("Đã ngắt kết nối realtime");
                        scheduleReconnect(convId);
                    }
                });
            }
        });
    }

    private boolean roomInitializedOnce = false;
    private boolean reconnectScheduled = false;
    private int reconnectAttempts = 0;
    private static final int MAX_RECONNECT_ATTEMPTS = 5;

    @Override
    public void onPause() {
        mainHandler.removeCallbacksAndMessages(null);
        reconnectScheduled = false;
        if (stompClient != null) {
            stompClient.disconnect();
        }
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        reconnectAttempts = 0;
        if (!roomInitializedOnce) {
            roomInitializedOnce = true;
            return;
        }
        if (binding != null && tokenManager != null && tokenManager.isLoggedIn()
                && serverConversationId != null && !serverConversationId.trim().isEmpty()) {
            loadHistoryAndSubscribe(serverConversationId);
        }
    }

    private void scheduleReconnect(@NonNull String convId) {
        if (reconnectScheduled || binding == null || !isResumed() || reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            return;
        }
        reconnectScheduled = true;
        long delayMs = Math.min(30000L, 3000L << reconnectAttempts);
        reconnectAttempts++;
        mainHandler.postDelayed(() -> {
            reconnectScheduled = false;
            if (binding != null && isResumed() && tokenManager != null && tokenManager.isLoggedIn()) {
                connectStompRoom(convId);
            }
        }, delayMs);
    }

    private void sendCurrentMessage() {
        if (binding == null) {
            return;
        }
        String text = binding.etChatInput.getText() != null
                ? binding.etChatInput.getText().toString().trim()
                : "";
        if (text.isEmpty()) {
            return;
        }
        if (targetUserId <= 0L) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Không xác định được người nhận");
            return;
        }
        binding.btnSendMessage.setEnabled(false);
        showError(null);

        repository.sendMessage(targetUserId, text).enqueue(new Callback<ApiResponse<ChatDtos.MessageDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<ChatDtos.MessageDto>> call,
                    @NonNull Response<ApiResponse<ChatDtos.MessageDto>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.btnSendMessage.setEnabled(true);
                ApiResponse<ChatDtos.MessageDto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    binding.etChatInput.setText("");
                    ChatDtos.MessageDto sent = body.getData();
                    sent.laTinNhanCuaToi = true;
                    appendIfNotDuplicate(sent);
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể gửi tin nhắn"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<ChatDtos.MessageDto>> call, @NonNull Throwable t) {
                if (binding != null) {
                    binding.btnSendMessage.setEnabled(true);
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });
    }

    private boolean addIfNotDuplicate(@NonNull ChatDtos.MessageDto incoming) {
        if (incoming.id != null) {
            for (ChatDtos.MessageDto existing : messages) {
                if (incoming.id.equals(existing.id)) {
                    return false;
                }
            }
        }
        messages.add(incoming);
        return true;
    }

    private void appendIfNotDuplicate(@NonNull ChatDtos.MessageDto incoming) {
        if (addIfNotDuplicate(incoming)) {
            submitMessages();
        }
    }

    private void submitMessages() {
        if (binding == null) {
            return;
        }
        adapter.submitList(new ArrayList<>(messages), () -> {
            if (binding != null && !messages.isEmpty()) {
                binding.rvChatMessages.scrollToPosition(messages.size() - 1);
            }
        });
        binding.tvChatRoomEmpty.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void markReadQuietly(@NonNull String convId) {
        repository.markConversationRead(convId).enqueue(new Callback<ApiResponse<Integer>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Integer>> call, @NonNull Response<ApiResponse<Integer>> response) {
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Integer>> call, @NonNull Throwable t) {
            }
        });
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.chatRoomErrorBanner.errorBannerContainer,
                    binding.chatRoomErrorBanner.errorBannerText,
                    msg
            );
        }
    }

    private static long parseLongSafe(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mainHandler.removeCallbacksAndMessages(null);
        if (stompClient != null) {
            stompClient.disconnect();
        }
        binding = null;
    }
}
