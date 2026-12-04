package com.studywithme.android.feature.tutor.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.PageResponse;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.tutor.ui.TutorSearchAdapter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TutorRepository {

    public interface TutorsCallback {
        void onTutorsLoaded(@NonNull List<TutorSearchAdapter.TutorCardModel> cards, boolean fromApi);
    }

    private final TutorApi tutorApi;

    public TutorRepository(@NonNull Context context) {
        this.tutorApi = NetworkModule.createService(context, TutorApi.class);
    }

    @NonNull
    public TutorApi getApi() {
        return tutorApi;
    }

    public void loadPublicTutors(@NonNull TutorsCallback callback) {
        // shortcut: cap initial fan-out at 12 tutors until backend list DTO includes minPrice & nextSlot
        tutorApi.getTutors(null, null, 0, 12, "moi-nhat")
                .enqueue(new Callback<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> call,
                            @NonNull Response<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> response
                    ) {
                        ApiResponse<PageResponse<TutorDtos.TutorProfileDto>> body = response.body();
                        if (!response.isSuccessful() || body == null || !body.isSuccess() || body.getData() == null) {
                            callback.onTutorsLoaded(TutorSearchAdapter.sampleTutors(), false);
                            return;
                        }
                        List<TutorDtos.TutorProfileDto> profiles = body.getData().getContent();
                        if (profiles.isEmpty()) {
                            callback.onTutorsLoaded(TutorSearchAdapter.sampleTutors(), false);
                            return;
                        }
                        Map<Long, BigDecimal> lowestFees = new ConcurrentHashMap<>();
                        Map<Long, String> nextSlots = new ConcurrentHashMap<>();
                        callback.onTutorsLoaded(
                                TutorDtos.mapTutorProfilesToCards(profiles, lowestFees, nextSlots),
                                true
                        );
                        enrichTutorFeesAndSlots(profiles, lowestFees, nextSlots, () ->
                                callback.onTutorsLoaded(
                                        TutorDtos.mapTutorProfilesToCards(profiles, lowestFees, nextSlots),
                                        true
                                )
                        );
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> call,
                            @NonNull Throwable t
                    ) {
                        callback.onTutorsLoaded(TutorSearchAdapter.sampleTutors(), false);
                    }
                });
    }

    private void enrichTutorFeesAndSlots(
            @NonNull List<TutorDtos.TutorProfileDto> profiles,
            @NonNull Map<Long, BigDecimal> lowestFees,
            @NonNull Map<Long, String> nextSlots,
            @NonNull Runnable onAllComplete
    ) {
        AtomicInteger remaining = new AtomicInteger(profiles.size() * 2);
        Runnable tick = () -> {
            if (remaining.decrementAndGet() == 0) {
                onAllComplete.run();
            }
        };

        for (TutorDtos.TutorProfileDto profile : profiles) {
            if (profile == null || profile.id == null) {
                tick.run();
                tick.run();
                continue;
            }
            long tutorId = profile.id;
            tutorApi.getTutorClasses(tutorId).enqueue(new Callback<ApiResponse<List<TutorDtos.OnlineClassDto>>>() {
                @Override
                public void onResponse(
                        @NonNull Call<ApiResponse<List<TutorDtos.OnlineClassDto>>> call,
                        @NonNull Response<ApiResponse<List<TutorDtos.OnlineClassDto>>> response
                ) {
                    ApiResponse<List<TutorDtos.OnlineClassDto>> body = response.body();
                    if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                        for (TutorDtos.OnlineClassDto cls : body.getData()) {
                            if (cls != null && cls.hocPhiMoiHocVien != null
                                    && cls.hocPhiMoiHocVien.compareTo(BigDecimal.ZERO) > 0) {
                                updateMinFee(lowestFees, tutorId, cls.hocPhiMoiHocVien);
                            }
                        }
                    }
                    tick.run();
                }

                @Override
                public void onFailure(
                        @NonNull Call<ApiResponse<List<TutorDtos.OnlineClassDto>>> call,
                        @NonNull Throwable t
                ) {
                    tick.run();
                }
            });

            tutorApi.getTutorSchedule(tutorId).enqueue(new Callback<ApiResponse<List<TutorDtos.ScheduleSlotDto>>>() {
                @Override
                public void onResponse(
                        @NonNull Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> call,
                        @NonNull Response<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> response
                ) {
                    ApiResponse<List<TutorDtos.ScheduleSlotDto>> body = response.body();
                    if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                        for (TutorDtos.ScheduleSlotDto slot : body.getData()) {
                            if (slot == null) {
                                continue;
                            }
                            if (!nextSlots.containsKey(tutorId)) {
                                nextSlots.put(tutorId, slot.displayLabel());
                            }
                            if (slot.hocPhiMoiGio != null && slot.hocPhiMoiGio.compareTo(BigDecimal.ZERO) > 0) {
                                updateMinFee(lowestFees, tutorId, slot.hocPhiMoiGio);
                            }
                        }
                    }
                    tick.run();
                }

                @Override
                public void onFailure(
                        @NonNull Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> call,
                        @NonNull Throwable t
                ) {
                    tick.run();
                }
            });
        }
    }

    private static void updateMinFee(
            @NonNull Map<Long, BigDecimal> lowestFees,
            long tutorId,
            @NonNull BigDecimal candidate
    ) {
        lowestFees.merge(tutorId, candidate, (existing, incoming) ->
                incoming.compareTo(existing) < 0 ? incoming : existing
        );
    }

    @NonNull
    public Call<ApiResponse<TutorDtos.TutorProfileDto>> getTutorDetail(long tutorId) {
        return tutorApi.getTutorDetail(tutorId);
    }

    @NonNull
    public Call<ApiResponse<List<TutorDtos.OnlineClassDto>>> getTutorClasses(long tutorId) {
        return tutorApi.getTutorClasses(tutorId);
    }

    @NonNull
    public Call<ApiResponse<List<TutorDtos.TutorCourseDto>>> getTutorCourses(long tutorId) {
        return tutorApi.getTutorCourses(tutorId);
    }

    @NonNull
    public Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> getTutorSchedule(long tutorId) {
        return tutorApi.getTutorSchedule(tutorId);
    }

    @NonNull
    public Call<ApiResponse<TutorDtos.Booking1k1Dto>> createBooking(@NonNull TutorDtos.BookingCreateRequest request) {
        return tutorApi.createBooking(request);
    }

    @NonNull
    public Call<ApiResponse<List<TutorDtos.Booking1k1Dto>>> getMyBookings() {
        return tutorApi.getMyBookings();
    }

    @NonNull
    public Call<ApiResponse<TutorDtos.Booking1k1Dto>> cancelBooking(long bookingId, @Nullable String reason) {
        return tutorApi.cancelBooking(bookingId, reason);
    }

    @NonNull
    public Call<ApiResponse<Map<String, String>>> createBookingPayOs(long bookingId) {
        return tutorApi.createBookingPayOs(bookingId);
    }

    @NonNull
    public Call<ApiResponse<TutorDtos.Booking1k1Dto>> payEscrowInstant(long bookingId) {
        return tutorApi.payEscrowInstant(bookingId);
    }

    @NonNull
    public Call<ApiResponse<TutorDtos.Booking1k1Dto>> reviewBooking(
            long bookingId,
            int stars,
            @NonNull String comment
    ) {
        return tutorApi.reviewBooking(bookingId, new TutorDtos.ReviewBookingRequest(stars, comment));
    }
}
