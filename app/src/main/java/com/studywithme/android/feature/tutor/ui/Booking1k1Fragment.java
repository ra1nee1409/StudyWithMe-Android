package com.studywithme.android.feature.tutor.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.PageResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentBooking1k1Binding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.home.data.HomeModels;
import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.data.TutorRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Booking1k1Fragment extends Fragment {

    private FragmentBooking1k1Binding binding;
    private TutorRepository repository;
    private TokenManager tokenManager;

    private long selectedTutorId = 0L;
    private String selectedTutorName = "";
    private long preselectedSlotId = 0L;

    private final List<TutorDtos.TutorProfileDto> loadedTutors = new ArrayList<>();
    private final List<TutorDtos.ScheduleSlotDto> loadedSlots = new ArrayList<>();
    @Nullable
    private TutorDtos.ScheduleSlotDto selectedSlot = null;
    private String selectedStartIso = "";
    private String selectedEndIso = "";
    private BigDecimal selectedFee = new BigDecimal("30000");

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentBooking1k1Binding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new TutorRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());

        Bundle args = getArguments();
        if (args != null) {
            selectedTutorId = args.getLong("tutorId", 0L);
            selectedTutorName = args.getString("tutorName", "");
            preselectedSlotId = args.getLong("slotId", 0L);
        }

        binding.btnSubmitBooking.setOnClickListener(v -> submitBooking());

        if (selectedTutorId > 0L) {
            binding.tvBookingTutorName.setText(
                    !selectedTutorName.isEmpty() ? selectedTutorName : ("Gia sư #" + selectedTutorId)
            );
            loadSlotsForTutor(selectedTutorId);
        } else {
            loadTutorPicker();
        }
    }

    private void loadTutorPicker() {
        binding.progressBookingSlots.setVisibility(View.VISIBLE);
        repository.getApi().getTutors(null, null, 0, 10, "moi-nhat")
                .enqueue(new Callback<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> call,
                            @NonNull Response<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> response
                    ) {
                        if (binding == null) {
                            return;
                        }
                        binding.progressBookingSlots.setVisibility(View.GONE);
                        ApiResponse<PageResponse<TutorDtos.TutorProfileDto>> body = response.body();
                        if (response.isSuccessful() && body != null && body.isSuccess()
                                && body.getData() != null && !body.getData().getContent().isEmpty()) {
                            loadedTutors.clear();
                            loadedTutors.addAll(body.getData().getContent());
                            renderTutorPicker();
                        } else {
                            binding.tvBookingTutorName.setText("Chưa tải được danh sách gia sư");
                            applyFallbackSlot();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> call,
                            @NonNull Throwable t
                    ) {
                        if (binding == null) {
                            return;
                        }
                        binding.progressBookingSlots.setVisibility(View.GONE);
                        binding.tvBookingTutorName.setText("Không thể kết nối máy chủ");
                        applyFallbackSlot();
                    }
                });
    }

    private void renderTutorPicker() {
        binding.rgBookingTutorPicker.removeAllViews();
        binding.rgBookingTutorPicker.setVisibility(View.VISIBLE);
        binding.tvBookingTutorName.setText("Chọn gia sư muốn đặt lịch 1-1:");

        for (int i = 0; i < loadedTutors.size(); i++) {
            TutorDtos.TutorProfileDto tutor = loadedTutors.get(i);
            if (tutor == null || tutor.id == null) {
                continue;
            }
            String name = (tutor.nguoiDung != null && tutor.nguoiDung.hoTen != null)
                    ? tutor.nguoiDung.hoTen
                    : "Gia sư #" + tutor.id;
            RadioButton rb = new RadioButton(requireContext());
            rb.setId(View.generateViewId());
            rb.setText(name + (tutor.tieuDeChuyenMon != null ? " — " + tutor.tieuDeChuyenMon : ""));
            rb.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_surface));
            rb.setTextSize(13f);
            rb.setPadding(8, 10, 8, 10);
            final long tid = tutor.id;
            final String tname = name;
            rb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedTutorId = tid;
                    selectedTutorName = tname;
                    loadSlotsForTutor(tid);
                }
            });
            binding.rgBookingTutorPicker.addView(rb);
            if (i == 0) {
                rb.setChecked(true);
            }
        }
    }

    private void loadSlotsForTutor(long tutorId) {
        if (binding == null) {
            return;
        }
        binding.progressBookingSlots.setVisibility(View.VISIBLE);
        binding.rgBookingSlots.removeAllViews();
        loadedSlots.clear();
        selectedSlot = null;

        repository.getTutorSchedule(tutorId).enqueue(new Callback<ApiResponse<List<TutorDtos.ScheduleSlotDto>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> call,
                    @NonNull Response<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> response
            ) {
                if (binding == null || tutorId != selectedTutorId) {
                    return;
                }
                binding.progressBookingSlots.setVisibility(View.GONE);
                loadedSlots.clear();
                ApiResponse<List<TutorDtos.ScheduleSlotDto>> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()
                        && body.getData() != null && !body.getData().isEmpty()) {
                    loadedSlots.addAll(body.getData());
                    renderScheduleSlots();
                } else {
                    applyFallbackSlot();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<TutorDtos.ScheduleSlotDto>>> call, @NonNull Throwable t) {
                if (binding == null || tutorId != selectedTutorId) {
                    return;
                }
                binding.progressBookingSlots.setVisibility(View.GONE);
                applyFallbackSlot();
            }
        });
    }

    private void renderScheduleSlots() {
        binding.rgBookingSlots.removeAllViews();
        int defaultIndex = 0;
        for (int i = 0; i < loadedSlots.size(); i++) {
            TutorDtos.ScheduleSlotDto slot = loadedSlots.get(i);
            if (slot != null && slot.id != null && slot.id == preselectedSlotId) {
                defaultIndex = i;
                break;
            }
        }

        for (int i = 0; i < loadedSlots.size(); i++) {
            TutorDtos.ScheduleSlotDto slot = loadedSlots.get(i);
            if (slot == null) {
                continue;
            }
            BigDecimal hourlyFee = (slot.hocPhiMoiGio != null && slot.hocPhiMoiGio.compareTo(BigDecimal.ZERO) > 0)
                    ? slot.hocPhiMoiGio
                    : new BigDecimal("30000");
            BigDecimal sessionFee = computeSessionFee(slot, hourlyFee);
            RadioButton rb = new RadioButton(requireContext());
            rb.setId(View.generateViewId());
            rb.setText(slot.displayLabel() + " (" + HomeModels.formatVnd(sessionFee) + ")");
            rb.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_surface));
            rb.setTextSize(13f);
            rb.setPadding(8, 10, 8, 10);
            rb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectScheduleSlot(slot);
                }
            });
            binding.rgBookingSlots.addView(rb);
            if (i == defaultIndex) {
                rb.setChecked(true);
            }
        }
    }

    private void selectScheduleSlot(@NonNull TutorDtos.ScheduleSlotDto slot) {
        selectedSlot = slot;
        String[] range = TutorDtos.computeNextSlotIsoRange(slot, LocalDateTime.now());
        selectedStartIso = range[0];
        selectedEndIso = range[1];
        BigDecimal hourlyFee = (slot.hocPhiMoiGio != null && slot.hocPhiMoiGio.compareTo(BigDecimal.ZERO) > 0)
                ? slot.hocPhiMoiGio
                : new BigDecimal("30000");
        selectedFee = computeSessionFee(slot, hourlyFee);
        updateSummaryUi();
    }

    private BigDecimal computeSessionFee(@NonNull TutorDtos.ScheduleSlotDto slot, @NonNull BigDecimal hourlyFee) {
        try {
            String[] range = TutorDtos.computeNextSlotIsoRange(slot, LocalDateTime.now());
            LocalDateTime start = LocalDateTime.parse(range[0]);
            LocalDateTime end = LocalDateTime.parse(range[1]);
            long minutes = java.time.Duration.between(start, end).toMinutes();
            if (minutes > 0) {
                return hourlyFee.multiply(BigDecimal.valueOf(minutes))
                        .divide(BigDecimal.valueOf(60), 0, java.math.RoundingMode.HALF_UP);
            }
        } catch (Exception ignored) {
            // Fallback về học phí 1 giờ nếu parse ngày giờ thất bại
        }
        return hourlyFee;
    }

    private void applyFallbackSlot() {
        binding.rgBookingSlots.removeAllViews();
        selectedSlot = null;
        LocalDateTime tomorrowEvening = LocalDateTime.now().plusDays(1)
                .withHour(19).withMinute(0).withSecond(0).withNano(0);
        DateTimeFormatter iso = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        selectedStartIso = tomorrowEvening.format(iso);
        selectedEndIso = tomorrowEvening.plusMinutes(90).format(iso);
        selectedFee = new BigDecimal("30000");

        RadioButton rb = new RadioButton(requireContext());
        rb.setId(View.generateViewId());
        rb.setText("Ca đề xuất: " + TutorDtos.formatIsoDateTime(selectedStartIso) + " (90 phút)");
        rb.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_surface));
        rb.setTextSize(13f);
        rb.setChecked(true);
        binding.rgBookingSlots.addView(rb);
        updateSummaryUi();
    }

    private void updateSummaryUi() {
        if (binding == null) {
            return;
        }
        binding.tvBookingFee.setText(HomeModels.formatVnd(selectedFee));
        binding.tvBookingSelectedSummary.setText(
                "Lịch dự kiến: " + TutorDtos.formatIsoDateTime(selectedStartIso)
                        + " → " + TutorDtos.formatIsoDateTime(selectedEndIso)
        );
    }

    private void submitBooking() {
        if (binding == null) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để đặt lịch 1-1");
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_booking_to_login, null);
            return;
        }
        if (selectedTutorId <= 0L) {
            showError("Vui lòng chọn gia sư trước khi đặt lịch.");
            return;
        }
        if (selectedStartIso.isEmpty() || selectedEndIso.isEmpty()) {
            applyFallbackSlot();
        }

        UiComponentHelper.hideKeyboard(binding.etBookingNote);
        showError(null);
        setSubmitting(true);

        String note = binding.etBookingNote.getText() != null
                ? binding.etBookingNote.getText().toString().trim()
                : "";
        TutorDtos.BookingCreateRequest req = new TutorDtos.BookingCreateRequest(
                selectedTutorId,
                null,
                selectedSlot != null ? selectedSlot.id : null,
                selectedStartIso,
                selectedEndIso,
                selectedFee,
                note.isEmpty() ? null : note
        );

        repository.createBooking(req).enqueue(new Callback<ApiResponse<TutorDtos.Booking1k1Dto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call,
                    @NonNull Response<ApiResponse<TutorDtos.Booking1k1Dto>> response
            ) {
                if (binding == null) {
                    return;
                }
                setSubmitting(false);
                ApiResponse<TutorDtos.Booking1k1Dto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    TutorDtos.Booking1k1Dto created = body.getData();
                    UiComponentHelper.showToastMessage(
                            binding.getRoot(),
                            "Đặt lịch thành công (" + (created.maDatLich != null ? created.maDatLich : "#" + created.id) + ")"
                    );
                    Bundle args = new Bundle();
                    if (created.id != null) {
                        args.putLong("bookingId", created.id);
                    }
                    args.putString("bookingCode", created.maDatLich != null ? created.maDatLich : "");
                    args.putString("bookingStatus", created.trangThai != null ? created.trangThai : "");
                    args.putString("itemTitle", "Ca học 1-1 với " + (created.tenGiangVien != null ? created.tenGiangVien : selectedTutorName));
                    args.putString("itemSubtitle", TutorDtos.formatIsoDateTime(created.thoiGianBatDau));
                    args.putString("itemPrice", HomeModels.formatVnd(created.hocPhiCaHoc != null ? created.hocPhiCaHoc : selectedFee));
                    UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_booking_to_checkout, args);
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Không thể tạo yêu cầu đặt lịch"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call, @NonNull Throwable t) {
                if (binding == null) {
                    return;
                }
                setSubmitting(false);
                showError(ApiErrorParser.fromThrowable(t));
            }
        });
    }

    private void setSubmitting(boolean loading) {
        binding.btnSubmitBooking.setEnabled(!loading);
        binding.btnSubmitBooking.setText(loading ? "" : "Gửi yêu cầu đặt lịch 1-1");
        binding.progressSubmitBooking.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.bookingErrorBanner.errorBannerContainer,
                    binding.bookingErrorBanner.errorBannerText,
                    msg
            );
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
