package com.studywithme.android.feature.chat.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.studywithme.android.MainActivity;
import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.StompChatClient;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentConversationListBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.chat.data.ChatDtos;
import com.studywithme.android.feature.chat.data.ChatRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ConversationListFragment extends Fragment {

    private FragmentConversationListBinding binding;
    private ConversationAdapter adapter;
    private ChatRepository chatRepository;
    private TokenManager tokenManager;
    private StompChatClient stompClient;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final com.google.gson.Gson gson = new com.google.gson.Gson();

    private final List<ConversationAdapter.ConversationItem> allConversations =
            ConversationAdapter.sampleConversations();

    private String activeFilter = "Tất cả";
    private String query = "";
    private List<TextView> filterChips;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentConversationListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        chatRepository = new ChatRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());
        stompClient = new StompChatClient(
                NetworkModule.provideOkHttpClient(requireContext()),
                tokenManager
        );

        adapter = new ConversationAdapter(item -> {
            markConversationRead(item);
            applyFilters();
            openChatRoom(item);
        });
        binding.rvConversations.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvConversations.setAdapter(adapter);

        setupInteractions();
        applyFilters();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        if (tokenManager.isLoggedIn()) {
            loadLiveConversations();
            connectConversationStomp();
        } else {
            allConversations.clear();
            allConversations.addAll(ConversationAdapter.sampleConversations());
            applyFilters();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (stompClient != null) {
            stompClient.disconnect();
        }
    }

    private void loadLiveConversations() {
        chatRepository.getConversations().enqueue(new Callback<ApiResponse<List<ChatDtos.ConversationDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<ChatDtos.ConversationDto>>> call,
                    @NonNull Response<ApiResponse<List<ChatDtos.ConversationDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                ApiResponse<List<ChatDtos.ConversationDto>> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    bindConversationDtos(body.getData());
                    binding.tvChatEmpty.setText("Chưa có cuộc trò chuyện nào. Hãy mở hồ sơ gia sư để bắt đầu nhắn tin!");
                } else if (response.code() == 401) {
                    allConversations.clear();
                    binding.tvChatEmpty.setText("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
                } else {
                    allConversations.clear();
                    binding.tvChatEmpty.setText("Dịch vụ nhắn tin realtime đang tạm ngưng (kiểm tra MongoDB).");
                }
                applyFilters();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<ChatDtos.ConversationDto>>> call, @NonNull Throwable t) {
                if (binding == null) {
                    return;
                }
                allConversations.clear();
                binding.tvChatEmpty.setText("Không thể kết nối máy chủ tin nhắn.");
                applyFilters();
            }
        });
    }

    private void bindConversationDtos(@NonNull List<ChatDtos.ConversationDto> dtos) {
        allConversations.clear();
        long seq = 1L;
        for (ChatDtos.ConversationDto dto : dtos) {
            if (dto == null || dto.id == null) {
                continue;
            }
            String name = (dto.tenDoiPhuong != null && !dto.tenDoiPhuong.trim().isEmpty())
                    ? dto.tenDoiPhuong.trim()
                    : "Người dùng StudyWithMe";
            String lastMsg = (dto.tinNhanCuoi != null && !dto.tinNhanCuoi.trim().isEmpty())
                    ? dto.tinNhanCuoi.trim()
                    : "Chưa có tin nhắn";
            long peerId = dto.doiPhuongId != null ? dto.doiPhuongId : 0L;
            allConversations.add(new ConversationAdapter.ConversationItem(
                    seq++,
                    name,
                    "Gia sư",
                    "Gia sư",
                    ChatDtos.shortTimestamp(dto.thoiGianTinNhanCuoi),
                    lastMsg,
                    false,
                    false,
                    Math.max(0, dto.soTinChuaDoc),
                    dto.id,
                    peerId
            ));
        }
    }

    private void connectConversationStomp() {
        String uid = tokenManager.getUserId();
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }
        stompClient.connect(new StompChatClient.Listener() {
            @Override
            public void onConnected() {
                stompClient.subscribe("sub-conv-" + uid, "/topic/users/" + uid + "/conversations");
            }

            @Override
            public void onMessage(@NonNull String destination, @NonNull String body) {
                // Parse trực tiếp mảng CuocTroChuyenDto từ STOMP payload thay vì gọi lại REST
                try {
                    java.lang.reflect.Type listType =
                            new com.google.gson.reflect.TypeToken<List<ChatDtos.ConversationDto>>() {}.getType();
                    List<ChatDtos.ConversationDto> incoming = gson.fromJson(body, listType);
                    if (incoming != null) {
                        mainHandler.post(() -> {
                            if (binding != null && isAdded()) {
                                bindConversationDtos(incoming);
                                applyFilters();
                            }
                        });
                        return;
                    }
                } catch (Exception ignored) {
                }
                mainHandler.post(() -> {
                    if (binding != null && isAdded()) {
                        loadLiveConversations();
                    }
                });
            }

            @Override
            public void onError(@NonNull Throwable throwable) {
                // Silent fallback to REST polling on resume when WebSocket/MongoDB is offline.
            }

            @Override
            public void onDisconnected() {
            }
        });
    }

    private void setupInteractions() {
        binding.etChatSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s != null ? s.toString() : "";
                binding.btnChatClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        binding.etChatSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                UiComponentHelper.hideKeyboard(v);
                return true;
            }
            return false;
        });
        binding.btnChatClearSearch.setOnClickListener(v -> {
            binding.etChatSearch.setText("");
            UiComponentHelper.hideKeyboard(binding.etChatSearch);
        });

        filterChips = Arrays.asList(
                binding.chipChatAll,
                binding.chipChatTutor,
                binding.chipChatSupport,
                binding.chipChatClass
        );
        binding.chipChatAll.setOnClickListener(v -> selectFilter("Tất cả"));
        binding.chipChatTutor.setOnClickListener(v -> selectFilter("Gia sư"));
        binding.chipChatSupport.setOnClickListener(v -> selectFilter("Cố vấn 24/7"));
        binding.chipChatClass.setOnClickListener(v -> selectFilter("Lớp học"));

        binding.btnMarkAllRead.setOnClickListener(v -> {
            for (int i = 0; i < allConversations.size(); i++) {
                ConversationAdapter.ConversationItem item = allConversations.get(i);
                if (item.unreadCount > 0 && item.serverConversationId != null) {
                    chatRepository.markConversationRead(item.serverConversationId).enqueue(new EmptyCallback<>());
                }
                allConversations.set(i, item.withUnreadCount(0));
            }
            applyFilters();
            UiComponentHelper.showToastMessage(binding.getRoot(), "Đã đánh dấu tất cả tin nhắn là đã đọc");
        });

        binding.quickOnline1.setOnClickListener(v -> openConversationAtOrBrowseTutors(0));
        binding.quickOnline2.setOnClickListener(v -> openConversationAtOrBrowseTutors(1));
        binding.quickOnline3.setOnClickListener(v -> openConversationAtOrBrowseTutors(2));
        binding.quickOnline4.setOnClickListener(v -> openConversationAtOrBrowseTutors(3));
        binding.btnAskStudyBot.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectBottomTab(R.id.tutorListFragment);
            }
        });
    }

    private void openConversationAtOrBrowseTutors(int index) {
        if (index >= 0 && index < allConversations.size()) {
            ConversationAdapter.ConversationItem item = allConversations.get(index);
            markConversationRead(item);
            applyFilters();
            openChatRoom(item);
        } else if (getActivity() instanceof MainActivity) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Chọn một gia sư để bắt đầu trò chuyện trực tiếp");
            ((MainActivity) getActivity()).selectBottomTab(R.id.tutorListFragment);
        }
    }

    private void selectFilter(@NonNull String filter) {
        activeFilter = filter;
        renderFilterChips();
        applyFilters();
    }

    private void markConversationRead(@NonNull ConversationAdapter.ConversationItem clicked) {
        if (clicked.serverConversationId != null && clicked.unreadCount > 0) {
            chatRepository.markConversationRead(clicked.serverConversationId).enqueue(new EmptyCallback<>());
        }
        for (int i = 0; i < allConversations.size(); i++) {
            ConversationAdapter.ConversationItem item = allConversations.get(i);
            if (item.id == clicked.id && item.unreadCount > 0) {
                allConversations.set(i, item.withUnreadCount(0));
                break;
            }
        }
    }

    private void renderFilterChips() {
        Context ctx = requireContext();
        int activeBg = ContextCompat.getColor(ctx, R.color.primary);
        int activeFg = ContextCompat.getColor(ctx, R.color.on_primary);
        int idleBg = ContextCompat.getColor(ctx, R.color.surface_container);
        int idleFg = ContextCompat.getColor(ctx, R.color.on_surface_variant);

        String[] keys = {"Tất cả", "Gia sư", "Cố vấn 24/7", "Lớp học"};
        for (int i = 0; i < filterChips.size(); i++) {
            boolean selected = keys[i].equals(activeFilter);
            TextView chip = filterChips.get(i);
            chip.setBackgroundTintList(ColorStateList.valueOf(selected ? activeBg : idleBg));
            chip.setTextColor(selected ? activeFg : idleFg);
        }
    }

    private void applyFilters() {
        int totalUnread = 0;
        for (ConversationAdapter.ConversationItem item : allConversations) {
            totalUnread += item.unreadCount;
        }
        binding.chipChatAll.setText(
                totalUnread > 0 ? String.format(Locale.US, "Tất cả (%d)", totalUnread) : "Tất cả"
        );
        binding.btnMarkAllRead.setVisibility(totalUnread > 0 ? View.VISIBLE : View.GONE);

        String q = query.trim().toLowerCase(Locale.ROOT);
        List<ConversationAdapter.ConversationItem> filtered = new ArrayList<>();
        for (ConversationAdapter.ConversationItem item : allConversations) {
            boolean matchesFilter = "Tất cả".equals(activeFilter) || item.category.equals(activeFilter);
            boolean matchesQuery = q.isEmpty() || item.searchBlob().contains(q);
            if (matchesFilter && matchesQuery) {
                filtered.add(item);
            }
        }
        adapter.submitList(filtered);
        binding.tvChatEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openChatRoom(@NonNull ConversationAdapter.ConversationItem item) {
        if (binding == null) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong("conversationId", item.id);
        if (item.serverConversationId != null) {
            args.putString("serverConversationId", item.serverConversationId);
        }
        if (item.peerUserId > 0L) {
            args.putLong("targetUserId", item.peerUserId);
        }
        args.putString("peerName", item.name);
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_conversations_to_chat_room, args);
    }

    private void openSimpleRoom(long targetUserId, @NonNull String peerName) {
        if (binding == null) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong("targetUserId", targetUserId);
        args.putString("peerName", peerName);
        UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_conversations_to_chat_room, args);
    }

    private static class EmptyCallback<T> implements Callback<T> {
        @Override
        public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
        }

        @Override
        public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
        }
    }

    @Override
    public void onDestroyView() {
        mainHandler.removeCallbacksAndMessages(null);
        if (stompClient != null) {
            stompClient.disconnect();
        }
        filterChips = null;
        binding = null;
        super.onDestroyView();
    }
}
