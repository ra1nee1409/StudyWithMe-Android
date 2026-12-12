package com.studywithme.android.feature.payment.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentCheckoutBinding;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.payment.data.PaymentRepository;
import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.data.TutorRepository;

import java.util.Collections;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CheckoutFragment extends Fragment {

    private FragmentCheckoutBinding binding;
    private PaymentRepository paymentRepository;
    private TutorRepository tutorRepository;
    private TokenManager tokenManager;

    private long courseId = 0L;
    private long classId = 0L;
    private long bookingId = 0L;
    private String bookingCode = "";
    private String bookingStatus = "";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentCheckoutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        paymentRepository = new PaymentRepository(requireContext());
        tutorRepository = new TutorRepository(requireContext());
        tokenManager = NetworkModule.provideTokenManager(requireContext());

        Bundle args = getArguments();
        String title = "Đơn hàng StudyWithMe";
        String subtitle = "Thanh toán an toàn qua VietQR PayOS";
        String price = "0đ";
        if (args != null) {
            courseId = args.getLong("courseId", 0L);
            classId = args.getLong("classId", 0L);
            bookingId = args.getLong("bookingId", 0L);
            bookingCode = args.getString("bookingCode", "");
            bookingStatus = args.getString("bookingStatus", "");
            title = args.getString("itemTitle", title);
            subtitle = args.getString("itemSubtitle", subtitle);
            price = args.getString("itemPrice", price);
        }

        binding.tvCheckoutTitle.setText(title);
        binding.tvCheckoutSubtitle.setText(
                !bookingCode.isEmpty() ? ("Mã đặt lịch: " + bookingCode + (subtitle.isEmpty() ? "" : " • " + subtitle)) : subtitle
        );
        binding.tvCheckoutAmount.setText(price);

        if (bookingId > 0L) {
            binding.tvCheckoutType.setText("Ký quỹ ca học 1-kèm-1");
            binding.btnPayEscrowInstant.setVisibility(View.VISIBLE);
            if ("CHO_XAC_NHAN".equals(bookingStatus)) {
                binding.tvCheckoutStatus.setText(
                        "Yêu cầu đặt lịch đã gửi tới gia sư (Chờ xác nhận). Sau khi gia sư duyệt sang Chờ thanh toán, bạn có thể thanh toán VietQR PayOS hoặc ký quỹ ngay tại đây."
                );
            }
        } else if (courseId > 0L) {
            binding.tvCheckoutType.setText("Thanh toán khóa học video");
        } else if (classId > 0L) {
            binding.tvCheckoutType.setText("Đăng ký lớp học trực tuyến");
        }

        binding.btnPayWithPayOs.setOnClickListener(v -> startPayOsCheckout());
        binding.btnPayEscrowInstant.setOnClickListener(v -> confirmEscrowInstant());
    }

    private void startPayOsCheckout() {
        if (binding == null) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Vui lòng đăng nhập để thanh toán");
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_checkout_to_login, null);
            return;
        }
        showError(null);
        setLoading(true);

        if (bookingId > 0L) {
            tutorRepository.createBookingPayOs(bookingId).enqueue(new Callback<ApiResponse<Map<String, String>>>() {
                @Override
                public void onResponse(
                        @NonNull Call<ApiResponse<Map<String, String>>> call,
                        @NonNull Response<ApiResponse<Map<String, String>>> response
                ) {
                    handlePaymentLinkResponse(response);
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<Map<String, String>>> call, @NonNull Throwable t) {
                    if (binding != null) {
                        setLoading(false);
                        showError(ApiErrorParser.fromThrowable(t));
                    }
                }
            });
            return;
        }

        if (courseId <= 0L && classId <= 0L) {
            setLoading(false);
            showError("Không có sản phẩm nào để thanh toán.");
            return;
        }

        paymentRepository.createOrder(
                courseId > 0L ? Collections.singletonList(courseId) : Collections.emptyList(),
                classId > 0L ? Collections.singletonList(classId) : Collections.emptyList(),
                "Thanh toán từ StudyWithMe Android"
        ).enqueue(new Callback<ApiResponse<Map<String, String>>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<Map<String, String>>> call,
                    @NonNull Response<ApiResponse<Map<String, String>>> response
            ) {
                handlePaymentLinkResponse(response);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Map<String, String>>> call, @NonNull Throwable t) {
                if (binding != null) {
                    setLoading(false);
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });
    }

    private void handlePaymentLinkResponse(@NonNull Response<ApiResponse<Map<String, String>>> response) {
        if (binding == null) {
            return;
        }
        setLoading(false);
        ApiResponse<Map<String, String>> body = response.body();
        if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
            Map<String, String> data = body.getData();
            String url = data.get("checkoutUrl");
            if (url == null || url.trim().isEmpty()) {
                url = data.get("paymentUrl");
            }
            if (url == null || url.trim().isEmpty()) {
                showError("Máy chủ không trả về đường dẫn thanh toán PayOS.");
                return;
            }
            Bundle args = new Bundle();
            args.putString("checkoutUrl", url.trim());
            args.putString("itemTitle", binding.tvCheckoutTitle.getText() != null ? binding.tvCheckoutTitle.getText().toString() : "");
            args.putString("itemAmount", binding.tvCheckoutAmount.getText() != null ? binding.tvCheckoutAmount.getText().toString() : "");
            args.putString("itemType", binding.tvCheckoutType.getText() != null ? binding.tvCheckoutType.getText().toString() : "");
            String orderCodeStr = data.get("orderCode");
            if (orderCodeStr != null && !orderCodeStr.trim().isEmpty()) {
                try {
                    args.putLong("orderCode", Long.parseLong(orderCodeStr.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_checkout_to_payos, args);
        } else {
            showError(ApiErrorParser.fromResponse(response, "Không thể khởi tạo liên kết thanh toán PayOS"));
        }
    }

    private void confirmEscrowInstant() {
        if (binding == null || bookingId <= 0L) {
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            UiComponentHelper.navigateSafely(binding.getRoot(), R.id.action_checkout_to_login, null);
            return;
        }
        showError(null);
        setLoading(true);
        tutorRepository.payEscrowInstant(bookingId).enqueue(new Callback<ApiResponse<TutorDtos.Booking1k1Dto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call,
                    @NonNull Response<ApiResponse<TutorDtos.Booking1k1Dto>> response
            ) {
                if (binding == null) {
                    return;
                }
                setLoading(false);
                ApiResponse<TutorDtos.Booking1k1Dto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    String msg = body.getMessage() != null ? body.getMessage() : "Ký quỹ ca học thành công!";
                    binding.tvCheckoutStatus.setText(msg);
                    UiComponentHelper.showToastMessage(binding.getRoot(), msg);
                } else {
                    showError(ApiErrorParser.fromResponse(response, "Chưa thể ký quỹ ngay cho ca học này"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<TutorDtos.Booking1k1Dto>> call, @NonNull Throwable t) {
                if (binding != null) {
                    setLoading(false);
                    showError(ApiErrorParser.fromThrowable(t));
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.btnPayWithPayOs.setEnabled(!loading);
        binding.btnPayWithPayOs.setText(loading ? "" : "Thanh toán qua VietQR PayOS");
        binding.btnPayEscrowInstant.setEnabled(!loading);
        binding.progressCheckout.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(@Nullable String msg) {
        if (binding != null) {
            UiComponentHelper.showErrorBanner(
                    binding.checkoutErrorBanner.errorBannerContainer,
                    binding.checkoutErrorBanner.errorBannerText,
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
