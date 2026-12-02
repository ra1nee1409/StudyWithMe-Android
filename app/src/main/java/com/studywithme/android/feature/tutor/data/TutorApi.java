package com.studywithme.android.feature.tutor.data;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.PageResponse;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit endpoints for /api/public/giang-vien, /api/public/gia-su/{id}/lich-day,
 * and /api/hoc-vien/dat-lich-1k1.
 */
public interface TutorApi {

    @GET("api/public/giang-vien")
    Call<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> getTutors(
            @Query("keyword") String keyword,
            @Query("loaiChungChi") String loaiChungChi,
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort
    );

    @GET("api/public/giang-vien/{id}")
    Call<ApiResponse<TutorDtos.TutorProfileDto>> getTutorDetail(@Path("id") long tutorId);

    @GET("api/public/giang-vien/{id}/lop-hoc")
    Call<ApiResponse<List<TutorDtos.OnlineClassDto>>> getTutorClasses(@Path("id") long tutorId);

    @GET("api/public/giang-vien/{id}/khoa-hoc")
    Call<ApiResponse<List<TutorDtos.TutorCourseDto>>> getTutorCourses(@Path("id") long tutorId);

    @GET("api/public/gia-su/{id}/lich-day")
    Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> getTutorSchedule(@Path("id") long tutorId);

    @POST("api/hoc-vien/dat-lich-1k1")
    Call<ApiResponse<TutorDtos.Booking1k1Dto>> createBooking(@Body TutorDtos.BookingCreateRequest request);

    @GET("api/hoc-vien/dat-lich-1k1")
    Call<ApiResponse<List<TutorDtos.Booking1k1Dto>>> getMyBookings();

    @PUT("api/hoc-vien/dat-lich-1k1/{id}/huy")
    Call<ApiResponse<TutorDtos.Booking1k1Dto>> cancelBooking(
            @Path("id") long bookingId,
            @Query("lyDoHuy") String reason
    );

    @POST("api/hoc-vien/dat-lich-1k1/{id}/thanh-toan-payos")
    Call<ApiResponse<Map<String, String>>> createBookingPayOs(@Path("id") long bookingId);

    @POST("api/hoc-vien/dat-lich-1k1/{id}/thanh-toan-ky-quy-ngay")
    Call<ApiResponse<TutorDtos.Booking1k1Dto>> payEscrowInstant(@Path("id") long bookingId);

    @POST("api/hoc-vien/dat-lich-1k1/{id}/danh-gia")
    Call<ApiResponse<TutorDtos.Booking1k1Dto>> reviewBooking(
            @Path("id") long bookingId,
            @Body TutorDtos.ReviewBookingRequest body
    );
}
