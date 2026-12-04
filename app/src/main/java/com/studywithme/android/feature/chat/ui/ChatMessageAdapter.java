package com.studywithme.android.feature.chat.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.studywithme.android.R;
import com.studywithme.android.databinding.ItemChatMessageBinding;
import com.studywithme.android.feature.chat.data.ChatDtos;

import java.util.Objects;

public class ChatMessageAdapter
        extends ListAdapter<ChatDtos.MessageDto, ChatMessageAdapter.ViewHolder> {

    private final long currentUserId;

    private static final DiffUtil.ItemCallback<ChatDtos.MessageDto> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ChatDtos.MessageDto>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull ChatDtos.MessageDto oldItem,
                        @NonNull ChatDtos.MessageDto newItem
                ) {
                    return Objects.equals(oldItem.id, newItem.id)
                            && Objects.equals(oldItem.thoiGianGui, newItem.thoiGianGui);
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull ChatDtos.MessageDto oldItem,
                        @NonNull ChatDtos.MessageDto newItem
                ) {
                    return Objects.equals(oldItem.noiDung, newItem.noiDung)
                            && oldItem.daDoc == newItem.daDoc;
                }
            };

    public ChatMessageAdapter(long currentUserId) {
        super(DIFF_CALLBACK);
        this.currentUserId = currentUserId;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChatMessageBinding binding = ItemChatMessageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), currentUserId);
    }

    public static boolean resolveIsMine(@NonNull ChatDtos.MessageDto item, long currentUserId) {
        if (currentUserId > 0L && item.nguoiGuiId != null) {
            return item.nguoiGuiId == currentUserId;
        }
        return item.laTinNhanCuaToi;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemChatMessageBinding binding;

        ViewHolder(@NonNull ItemChatMessageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull ChatDtos.MessageDto item, long currentUserId) {
            Context ctx = binding.getRoot().getContext();
            boolean isMine = resolveIsMine(item, currentUserId);

            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) binding.messageBubble.getLayoutParams();
            params.gravity = isMine ? Gravity.END : Gravity.START;
            binding.messageBubble.setLayoutParams(params);

            binding.messageBubble.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    ctx, isMine ? R.color.primary : R.color.surface_card
            )));
            binding.tvMessageContent.setTextColor(ContextCompat.getColor(
                    ctx, isMine ? R.color.white : R.color.on_surface
            ));
            binding.tvMessageTime.setTextColor(ContextCompat.getColor(
                    ctx, isMine ? R.color.white_85 : R.color.outline
            ));

            if (!isMine && item.tenNguoiGui != null && !item.tenNguoiGui.trim().isEmpty()) {
                binding.tvMessageSender.setVisibility(View.VISIBLE);
                binding.tvMessageSender.setText(item.tenNguoiGui.trim());
            } else {
                binding.tvMessageSender.setVisibility(View.GONE);
            }

            binding.tvMessageContent.setText(item.noiDung != null ? item.noiDung : "");
            String time = ChatDtos.shortTimestamp(item.thoiGianGui);
            binding.tvMessageTime.setText(isMine && item.daDoc ? time + " • Đã xem" : time);
        }
    }
}
