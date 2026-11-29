package com.studywithme.android.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Generic wrapper matching Spring Data JPA Page<T> JSON payload.
 */
public class PageResponse<T> {

    @SerializedName("content")
    @Nullable
    private List<T> content;

    @SerializedName("totalElements")
    private long totalElements;

    @SerializedName("totalPages")
    private int totalPages;

    @SerializedName("number")
    private int pageNumber;

    @SerializedName("size")
    private int pageSize;

    @SerializedName("first")
    private boolean first;

    @SerializedName("last")
    private boolean last;

    @NonNull
    public List<T> getContent() {
        return content != null ? content : Collections.emptyList();
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public int getPageSize() {
        return pageSize;
    }

    public boolean isFirst() {
        return first;
    }

    public boolean isLast() {
        return last;
    }
}
