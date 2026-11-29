package com.studywithme.android.feature.auth.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.ui.UiState;
import com.studywithme.android.feature.auth.data.AuthDtos;
import com.studywithme.android.feature.auth.data.AuthRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthViewModel extends AndroidViewModel {

    private final AuthRepository repository;
    private final MutableLiveData<UiState<AuthDtos.AuthData>> _authState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<UiState<String>> _registerState =
            new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<String> _emailCheckHint = new MutableLiveData<>(null);

    public final LiveData<UiState<AuthDtos.AuthData>> authState = _authState;
    public final LiveData<UiState<String>> registerState = _registerState;
    public final LiveData<String> emailCheckHint = _emailCheckHint;

    public AuthViewModel(@NonNull Application application) {
        super(application);
        this.repository = new AuthRepository(application);
    }

    public void login(@Nullable String email, @Nullable String password) {
        String validationError = AuthDtos.validateLogin(email, password);
        if (validationError != null) {
            _authState.setValue(UiState.error(validationError));
            return;
        }
        _authState.setValue(UiState.loading());
        repository.login(email != null ? email : "", password != null ? password : "")
                .enqueue(new Callback<ApiResponse<AuthDtos.AuthData>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<AuthDtos.AuthData>> call,
                            @NonNull Response<ApiResponse<AuthDtos.AuthData>> response
                    ) {
                        ApiResponse<AuthDtos.AuthData> body = response.body();
                        if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                            AuthDtos.AuthData data = body.getData();
                            repository.saveSession(data);
                            _authState.postValue(UiState.success(data));
                        } else if (body != null && body.getMessage() != null && !body.getMessage().trim().isEmpty()) {
                            _authState.postValue(UiState.error(body.getMessage()));
                        } else {
                            _authState.postValue(UiState.error(
                                    ApiErrorParser.fromResponse(response, "Đăng nhập thất bại")
                            ));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<AuthDtos.AuthData>> call, @NonNull Throwable t) {
                        _authState.postValue(UiState.error(ApiErrorParser.fromThrowable(t)));
                    }
                });
    }

    public void register(
            @Nullable String fullName,
            @Nullable String email,
            @Nullable String phone,
            @Nullable String password,
            @Nullable String confirmPassword
    ) {
        String validationError = AuthDtos.validateRegister(fullName, email, phone, password, confirmPassword);
        if (validationError != null) {
            _registerState.setValue(UiState.error(validationError));
            return;
        }
        _registerState.setValue(UiState.loading());
        repository.register(
                fullName != null ? fullName : "",
                email != null ? email : "",
                password != null ? password : "",
                phone
        ).enqueue(new Callback<ApiResponse<String>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<String>> call,
                    @NonNull Response<ApiResponse<String>> response
            ) {
                ApiResponse<String> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    String msg = (body.getMessage() != null && !body.getMessage().trim().isEmpty())
                            ? body.getMessage()
                            : "Đăng ký tài khoản thành công!";
                    _registerState.postValue(UiState.success(msg));
                } else if (body != null && body.getMessage() != null && !body.getMessage().trim().isEmpty()) {
                    _registerState.postValue(UiState.error(body.getMessage()));
                } else {
                    _registerState.postValue(UiState.error(
                            ApiErrorParser.fromResponse(response, "Đăng ký thất bại")
                    ));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<String>> call, @NonNull Throwable t) {
                _registerState.postValue(UiState.error(ApiErrorParser.fromThrowable(t)));
            }
        });
    }

    public void checkEmailAvailability(@Nullable String email) {
        if (AuthDtos.validateLogin(email, "placeholder") != null || email == null) {
            _emailCheckHint.setValue(null);
            return;
        }
        repository.checkEmail(email).enqueue(new Callback<ApiResponse<AuthDtos.CheckEmailData>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<AuthDtos.CheckEmailData>> call,
                    @NonNull Response<ApiResponse<AuthDtos.CheckEmailData>> response
            ) {
                ApiResponse<AuthDtos.CheckEmailData> body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                    _emailCheckHint.postValue(
                            body.getData().exists ? "Email này đã được đăng ký trước đó" : null
                    );
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<AuthDtos.CheckEmailData>> call, @NonNull Throwable t) {
                // Silent fallback if backend is offline while typing.
            }
        });
    }

    public void resetLoginState() {
        _authState.setValue(UiState.idle());
    }

    public void resetRegisterState() {
        _registerState.setValue(UiState.idle());
        _emailCheckHint.setValue(null);
    }
}
