package com.studywithme.android.feature.notification.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.studywithme.android.MainActivity;
import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.StompChatClient;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentNotificationBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.notification.data.NotificationDtos;
import com.studywithme.android.feature.notification.data.NotificationRepository;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationFragment extends Fragment {

    private FragmentNotificationBinding binding;
    private NotificationRepository repository;
    private TokenManager tokenManager;
    private StompChatClient stompClient;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final com.google.gson.Gson gson = new com.google.gson.Gson();
    private final List<NotificationDtos.NotificationDto> notifications = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentNotificationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new NotificationRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());
        stompClient = new StompChatClient(
                NetworkModule.provideOkHttpClient(requireContext()),
                tokenManager
        );

        binding.btnNotifLogin.setOnClickListener(v ->
                UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_notification_to_login, null)
        );
        binding.btnNotifMarkAllRead.setOnClickListener(v -> markAllRead());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            binding.layoutNotifGuest.setVisibility(View.VISIBLE);
            binding.tvNotifEmpty.setVisibility(View.GONE);
            binding.btnNotifMarkAllRead.setVisibility(View.GONE);
            binding.layoutNotificationsList.removeAllViews();
            return;
        }
        binding.layoutNotifGuest.setVisibility(View.GONE);
        loadNotifications();
        subscribeRealtimeNotifications();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (stompClient != null) {
            stompClient.disconnect();
        }
    }

    private void loadNotifications() {
        binding.progressNotifications.setVisibility(View.VISIBLE);
        showError(null);
        repository.getNotifications(30).enqueue(new Callback<ApiResponse<List<NotificationDtos.NotificationDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<NotificationDtos.NotificationDto>>> call,
                    @NonNull Response<ApiResponse<List<NotificationDtos.NotificationDto>>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.progressNotifications.setVisibility(View.GONE);
                ApiResponse<List<NotificationDtos.NotificationDto>> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    notifications.clear();
                    notifications.addAll(body.getData());
                    renderNotifications();
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể tải danh sách thông báo"));
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<ApiResponse<List<NotificationDtos.NotificationDto>>> call,
                    @NonNull Throwable t
            ) {
                if (binding != null) {
                    binding.progressNotifications.setVisibility(View.GONE);
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });
    }

    private void renderNotifications() {
        if (binding == null) {
            return;
        }
        binding.layoutNotificationsList.removeAllViews();
        int unread = 0;
        for (NotificationDtos.NotificationDto item : notifications) {
            if (item == null) {
                continue;
            }
            boolean isRead = Boolean.TRUE.equals(item.daDoc);
            if (!isRead) {
                unread++;
            }
            binding.layoutNotificationsList.addView(buildNotificationCard(item, isRead));
        }

        binding.tvNotifEmpty.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
        binding.btnNotifMarkAllRead.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
        binding.tvNotificationSummary.setText(
                unread > 0 ? ("Thông báo (" + unread + " chưa đọc)") : "Thông báo của bạn"
        );
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setUnreadNotificationIndicator(unread > 0);
        }
    }

    @NonNull
    private View buildNotificationCard(@NonNull NotificationDtos.NotificationDto item, boolean isRead) {
        Context ctx = requireContext();
        float dp = ctx.getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (10 * dp);
        card.setLayoutParams(lp);
        card.setCardBackgroundColor(ContextCompat.getColor(
                ctx, isRead ? R.color.surface_card : R.color.accent_cyan_subtle
        ));
        card.setRadius(14 * dp);
        card.setCardElevation(1 * dp);
        card.setStrokeColor(ContextCompat.getColor(ctx, R.color.divider_subtle));
        card.setStrokeWidth((int) dp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(item.tieuDe != null ? item.tieuDe : "Thông báo StudyWithMe");
        tvTitle.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface));
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(null, isRead ? Typeface.NORMAL : Typeface.BOLD);
        box.addView(tvTitle);

        if (item.noiDung != null && !item.noiDung.trim().isEmpty()) {
            TextView tvBody = new TextView(ctx);
            tvBody.setText(item.noiDung.trim());
            tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.on_surface_variant));
            tvBody.setTextSize(13f);
            tvBody.setPadding(0, (int) (4 * dp), 0, 0);
            box.addView(tvBody);
        }

        String time = (item.thoiGianTaoFormatted != null && !item.thoiGianTaoFormatted.trim().isEmpty())
                ? item.thoiGianTaoFormatted.trim()
                : (item.thoiGianTao != null ? item.thoiGianTao : "");
        if (!time.isEmpty()) {
            TextView tvTime = new TextView(ctx);
            tvTime.setText(time);
            tvTime.setTextColor(ContextCompat.getColor(ctx, R.color.outline));
            tvTime.setTextSize(11f);
            tvTime.setPadding(0, (int) (6 * dp), 0, 0);
            box.addView(tvTime);
        }

        card.addView(box);
        if (!isRead && item.id != null) {
            final long nid = item.id;
            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(v -> markOneRead(nid, item));
        }
        return card;
    }

    private void markOneRead(long notificationId, @NonNull NotificationDtos.NotificationDto item) {
        repository.markAsRead(notificationId).enqueue(new Callback<ApiResponse<Boolean>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Boolean>> call, @NonNull Response<ApiResponse<Boolean>> response) {
                if (binding == null) {
                    return;
                }
                if (response.isSuccessful()) {
                    item.daDoc = true;
                    renderNotifications();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Boolean>> call, @NonNull Throwable t) {
            }
        });
    }

    private void markAllRead() {
        repository.markAllAsRead().enqueue(new Callback<ApiResponse<Integer>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Integer>> call, @NonNull Response<ApiResponse<Integer>> response) {
                if (binding == null) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    for (NotificationDtos.NotificationDto item : notifications) {
                        if (item != null) {
                            item.daDoc = true;
                        }
                    }
                    renderNotifications();
                    UiComponentHelper.showToastMessage(binding.getRoot(), "Đã đánh dấu tất cả thông báo là đã đọc");
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Integer>> call, @NonNull Throwable t) {
                if (binding != null) {
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });
    }

    private void subscribeRealtimeNotifications() {
        String uid = tokenManager.getUserId();
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }
        stompClient.connect(new StompChatClient.Listener() {
            @Override
            public void onConnected() {
                stompClient.subscribe("sub-notif-" + uid, "/topic/users/" + uid + "/notifications");
            }

            @Override
            public void onMessage(@NonNull String destination, @NonNull String body) {
                // Parse trực tiếp ThongBaoDto từ STOMP payload thay vì tải lại cả danh sách REST
                try {
                    NotificationDtos.NotificationDto incoming = gson.fromJson(body, NotificationDtos.NotificationDto.class);
                    if (incoming != null && (incoming.id != null || incoming.tieuDe != null)) {
                        mainHandler.post(() -> {
                            if (binding == null || !isAdded()) {
                                return;
                            }
                            if (incoming.id != null) {
                                notifications.removeIf(n -> n != null && incoming.id.equals(n.id));
                            }
                            notifications.add(0, incoming);
                            renderNotifications();
                        });
                        return;
                    }
                } catch (Exception ignored) {
                }
                mainHandler.post(() -> {
                    if (binding != null && isAdded()) {
                        loadNotifications();
                    }
                });
            }

            @Override
            public void onError(@NonNull Throwable throwable) {
            }

            @Override
            public void onDisconnected() {
            }
        });
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.notifErrorBanner.errorBannerContainer,
                    binding.notifErrorBanner.errorBannerText,
                    msg
            );
        }
    }

    @Override
    public void onDestroyView() {
        mainHandler.removeCallbacksAndMessages(null);
        if (stompClient != null) {
            stompClient.disconnect();
        }
        binding = null;
        super.onDestroyView();
    }
}
