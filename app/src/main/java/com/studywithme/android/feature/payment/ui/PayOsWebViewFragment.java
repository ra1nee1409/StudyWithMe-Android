package com.studywithme.android.feature.payment.ui;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.studywithme.android.R;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.ui.components.UiComponentHelper;
import com.studywithme.android.databinding.FragmentPayosWebviewBinding;
import com.studywithme.android.feature.payment.data.PaymentDtos;
import com.studywithme.android.feature.payment.data.PaymentRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PayOsWebViewFragment extends Fragment {

    private FragmentPayosWebviewBinding binding;
    private PaymentRepository repository;
    private long orderCode = 0L;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentPayosWebviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new PaymentRepository(requireContext());

        String checkoutUrl = "";
        String itemTitle = "";
        String itemAmount = "";
        String itemType = "";
        Bundle args = getArguments();
        if (args != null) {
            checkoutUrl = args.getString("checkoutUrl", "");
            orderCode = args.getLong("orderCode", 0L);
            itemTitle = args.getString("itemTitle", "");
            itemAmount = args.getString("itemAmount", "");
            itemType = args.getString("itemType", "");
        }
        if (orderCode <= 0L) {
            Long parsed = PaymentDtos.extractOrderCodeFromUrl(checkoutUrl);
            if (parsed != null) {
                orderCode = parsed;
            }
        }
        if (!itemTitle.trim().isEmpty()) {
            binding.tvPayOsOrderTitle.setText(itemTitle.trim());
        }
        StringBuilder meta = new StringBuilder();
        if (!itemType.trim().isEmpty()) {
            meta.append(itemType.trim());
        }
        if (orderCode > 0L) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append("Mã GD #").append(orderCode);
        }
        if (!itemAmount.trim().isEmpty()) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append(itemAmount.trim());
        }
        if (meta.length() > 0) {
            binding.tvPayOsOrderMeta.setText(meta.toString());
        }

        WebSettings settings = binding.webViewPayOs.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        binding.webViewPayOs.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (binding != null) {
                    binding.progressPayOsWeb.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (binding != null) {
                    binding.progressPayOsWeb.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request != null && request.getUrl() != null ? request.getUrl().toString() : "";
                return handleCallbackUrl(url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                if (binding != null && request != null && request.isForMainFrame()) {
                    binding.progressPayOsWeb.setVisibility(View.GONE);
                    showBanner("Không tải được trang thanh toán PayOS. Vui lòng bấm Tải lại hoặc Kiểm tra trạng thái.", true);
                }
            }
        });

        binding.btnCheckPayOsStatus.setOnClickListener(v -> checkPaymentStatus());
        binding.btnReloadPayOsQr.setOnClickListener(v -> binding.webViewPayOs.reload());

        if (!checkoutUrl.isEmpty()) {
            // Map localhost callback links to emulator loopback in debug builds only
            String resolved = com.studywithme.android.BuildConfig.DEBUG
                    ? checkoutUrl
                            .replace("http://localhost:8080", "http://10.0.2.2:8080")
                            .replace("http://127.0.0.1:8080", "http://10.0.2.2:8080")
                    : checkoutUrl;
            if (PaymentDtos.isSafeHttpUrl(resolved)) {
                // Khóa học 0đ / demo trả về thẳng URL callback — kiểm tra chặn trước loadUrl() vì loadUrl không gọi shouldOverrideUrlLoading
                if (!handleCallbackUrl(resolved)) {
                    binding.webViewPayOs.loadUrl(resolved);
                }
            } else {
                showBanner("Đường dẫn thanh toán không hợp lệ.", true);
            }
        } else {
            showBanner("Không có liên kết thanh toán PayOS.", true);
        }
    }

    private boolean handleCallbackUrl(@NonNull String url) {
        if (binding == null) {
            return true;
        }
        if (!PaymentDtos.isSafeHttpUrl(url)) {
            // Hỗ trợ deep-link mở ứng dụng ngân hàng (vietqr://, intent://...) nếu máy đã cài
            if (url.startsWith("intent://") || url.startsWith("vietqr://") || url.contains("://")) {
                try {
                    android.content.Intent intent = url.startsWith("intent://")
                            ? android.content.Intent.parseUri(url, android.content.Intent.URI_INTENT_SCHEME)
                            : new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
                    startActivity(intent);
                } catch (Exception ignored) {
                    showBanner("Không tìm thấy ứng dụng ngân hàng tương ứng. Bạn có thể quét mã QR trực tiếp.", false);
                }
            }
            return true;
        }
        android.net.Uri uri = android.net.Uri.parse(url);
        String path = uri.getPath();
        if (path != null && path.contains("/payment/payos-callback")) {
            Long codeFromUrl = PaymentDtos.extractOrderCodeFromUrl(url);
            if (codeFromUrl != null && codeFromUrl > 0L) {
                orderCode = codeFromUrl;
            }
            if ("true".equalsIgnoreCase(uri.getQueryParameter("cancel"))) {
                binding.tvPayOsStatusChip.setText("Đã hủy");
                showBanner("Bạn đã hủy phiên thanh toán VietQR PayOS.", true);
                return true;
            }
            binding.tvPayOsStatusChip.setText("Đang xác nhận...");
            checkPaymentStatus();
            return true;
        }
        if ("true".equalsIgnoreCase(uri.getQueryParameter("cancel"))) {
            showBanner("Bạn đã hủy phiên thanh toán VietQR PayOS.", true);
            return true;
        }
        return false;
    }

    private void checkPaymentStatus() {
        if (binding == null) {
            return;
        }
        if (orderCode <= 0L) {
            UiComponentHelper.showToastMessage(binding.getRoot(), "Chưa có mã đơn hàng PayOS để kiểm tra");
            return;
        }
        binding.btnCheckPayOsStatus.setEnabled(false);
        binding.progressPayOsWeb.setVisibility(View.VISIBLE);

        repository.checkOrderStatus(orderCode).enqueue(new Callback<ApiResponse<PaymentDtos.PaymentResultDto>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<PaymentDtos.PaymentResultDto>> call,
                    @NonNull Response<ApiResponse<PaymentDtos.PaymentResultDto>> response
            ) {
                if (binding == null) {
                    return;
                }
                binding.btnCheckPayOsStatus.setEnabled(true);
                binding.progressPayOsWeb.setVisibility(View.GONE);
                ApiResponse<PaymentDtos.PaymentResultDto> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null
                        && body.getData().thanhCong) {
                    binding.tvPayOsStatusChip.setText("Đã thanh toán");
                    binding.tvPayOsStatusChip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                            ContextCompat.getColor(requireContext(), R.color.accent_cyan_subtle)
                    ));
                    binding.tvPayOsStatusChip.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                    String msg = body.getData().thongDiep != null
                            ? body.getData().thongDiep
                            : "Thanh toán thành công! Khóa học/ca học đã được kích hoạt.";
                    showBanner(msg, false);
                    UiComponentHelper.showToastMessage(binding.getRoot(), msg);
                } else {
                    binding.tvPayOsStatusChip.setText("Chờ xác nhận");
                    String err;
                    if (body != null && body.getData() != null && body.getData().thongDiep != null
                            && !body.getData().thongDiep.trim().isEmpty()) {
                        err = body.getData().thongDiep;
                    } else if (body != null && body.getMessage() != null && !body.getMessage().trim().isEmpty()) {
                        err = body.getMessage();
                    } else {
                        err = ApiErrorParser.fromResponse(response, "Giao dịch đang chờ xác nhận hoặc chưa hoàn tất.");
                    }
                    showBanner(err, true);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<PaymentDtos.PaymentResultDto>> call, @NonNull Throwable t) {
                if (binding != null) {
                    binding.btnCheckPayOsStatus.setEnabled(true);
                    binding.progressPayOsWeb.setVisibility(View.GONE);
                    showBanner(ApiErrorParser.fromThrowable(t), true);
                }
            }
        });
    }

    private void showBanner(@NonNull String message, boolean isError) {
        if (binding == null) {
            return;
        }
        binding.tvPayOsResultBanner.setVisibility(View.VISIBLE);
        binding.tvPayOsResultBanner.setText(message);
        binding.tvPayOsResultBanner.setBackgroundColor(ContextCompat.getColor(
                requireContext(), isError ? R.color.error_container : R.color.accent_cyan_subtle
        ));
        binding.tvPayOsResultBanner.setTextColor(ContextCompat.getColor(
                requireContext(), isError ? R.color.on_error_container : R.color.primary
        ));
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            WebView wv = binding.webViewPayOs;
            wv.stopLoading();
            wv.setWebViewClient(new WebViewClient());
            android.view.ViewParent parent = wv.getParent();
            if (parent instanceof ViewGroup) {
                ((ViewGroup) parent).removeView(wv);
            }
            wv.destroy();
            binding = null;
        }
        super.onDestroyView();
    }
}
