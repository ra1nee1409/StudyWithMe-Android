package com.studywithme.android.feature.payment.data;

import com.studywithme.android.core.network.ApiResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * Retrofit endpoints matching StudyWithMe Spring Boot PaymentApiController (/api/payment/**).
 */
public interface PaymentApi {

    @POST("api/payment/tao-don-hang")
    Call<ApiResponse<Map<String, String>>> createOrder(@Body PaymentDtos.CheckoutRequest body);

    @GET("api/payment/kiem-tra/{orderCode}")
    Call<ApiResponse<PaymentDtos.PaymentResultDto>> checkOrderStatus(@Path("orderCode") long orderCode);

    @POST("api/payment/demo/kich-hoat/{orderCode}")
    Call<ApiResponse<PaymentDtos.PaymentResultDto>> demoActivateOrder(@Path("orderCode") long orderCode);
}
