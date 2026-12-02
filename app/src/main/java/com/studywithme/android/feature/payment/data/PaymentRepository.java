package com.studywithme.android.feature.payment.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.di.NetworkModule;

import java.util.List;
import java.util.Map;

import retrofit2.Call;

public class PaymentRepository {

    private final PaymentApi paymentApi;

    public PaymentRepository(@NonNull Context context) {
        this.paymentApi = NetworkModule.createService(context, PaymentApi.class);
    }

    @NonNull
    public PaymentApi getApi() {
        return paymentApi;
    }

    @NonNull
    public Call<ApiResponse<Map<String, String>>> createOrder(
            @Nullable List<Long> courseIds,
            @Nullable List<Long> classIds,
            @Nullable String note
    ) {
        return paymentApi.createOrder(new PaymentDtos.CheckoutRequest(courseIds, classIds, note));
    }

    @NonNull
    public Call<ApiResponse<PaymentDtos.PaymentResultDto>> checkOrderStatus(long orderCode) {
        return paymentApi.checkOrderStatus(orderCode);
    }
}
