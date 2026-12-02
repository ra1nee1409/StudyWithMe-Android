package com.studywithme.android.feature.home.ui;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.studywithme.android.R;
import com.studywithme.android.core.ui.NetworkImageLoader;
import com.studywithme.android.databinding.ItemHomeCourseBinding;
import com.studywithme.android.feature.home.data.HomeModels;

import java.util.Objects;

public class FeaturedCourseAdapter
        extends ListAdapter<HomeModels.HomeCourseItem, FeaturedCourseAdapter.ViewHolder> {

    public interface OnCourseClickListener {
        void onCourseClick(@NonNull HomeModels.HomeCourseItem course);
    }

    private static final DiffUtil.ItemCallback<HomeModels.HomeCourseItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<HomeModels.HomeCourseItem>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull HomeModels.HomeCourseItem oldItem,
                        @NonNull HomeModels.HomeCourseItem newItem
                ) {
                    return Objects.equals(oldItem.id, newItem.id) && oldItem.slug.equals(newItem.slug);
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull HomeModels.HomeCourseItem oldItem,
                        @NonNull HomeModels.HomeCourseItem newItem
                ) {
                    return oldItem.title.equals(newItem.title)
                            && oldItem.priceText.equals(newItem.priceText)
                            && oldItem.studentCount == newItem.studentCount
                            && Objects.equals(oldItem.thumbnailUrl, newItem.thumbnailUrl);
                }
            };

    private final OnCourseClickListener listener;

    public FeaturedCourseAdapter(@NonNull OnCourseClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHomeCourseBinding binding = ItemHomeCourseBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemHomeCourseBinding binding;

        ViewHolder(@NonNull ItemHomeCourseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull HomeModels.HomeCourseItem item, @NonNull OnCourseClickListener listener) {
            binding.tvCourseTitle.setText(item.title);
            binding.tvCourseInstructor.setText(item.instructorName);
            binding.tvCoursePrice.setText(item.priceText);
            binding.tvCourseStudents.setText(item.studentCount > 0
                    ? item.studentCount + " học viên"
                    : "Khóa học video");

            if (item.originalPriceText != null && !item.originalPriceText.isEmpty()) {
                binding.tvCourseOriginalPrice.setVisibility(View.VISIBLE);
                binding.tvCourseOriginalPrice.setText(item.originalPriceText);
                binding.tvCourseOriginalPrice.setPaintFlags(
                        binding.tvCourseOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                );
            } else {
                binding.tvCourseOriginalPrice.setVisibility(View.GONE);
            }

            if (item.thumbnailUrl != null && !item.thumbnailUrl.trim().isEmpty()) {
                binding.ivCourseThumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                binding.ivCourseThumb.setPadding(0, 0, 0, 0);
                NetworkImageLoader.load(binding.ivCourseThumb, item.thumbnailUrl, R.drawable.ic_book);
            } else {
                binding.ivCourseThumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
                binding.ivCourseThumb.setImageResource(R.drawable.ic_book);
            }

            binding.getRoot().setOnClickListener(v -> listener.onCourseClick(item));
        }
    }
}
