package com.studywithme.android.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.studywithme.android.core.network.ApiErrorParser;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.AuthInterceptor;
import com.studywithme.android.core.network.PageResponse;
import com.studywithme.android.feature.auth.data.AuthDtos;

import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

public class AuthLogicTest {

    private final Gson gson = new Gson();

    @Test
    public void loginAndRegisterRequests_serializeToWebContractFields() {
        JsonObject loginJson = gson.toJsonTree(
                new AuthDtos.LoginRequest("  Student@Example.COM ", "secret123")
        ).getAsJsonObject();
        assertEquals("student@example.com", loginJson.get("email").getAsString());
        assertEquals("secret123", loginJson.get("matKhau").getAsString());
        assertFalse(loginJson.has("password"));

        JsonObject regJson = gson.toJsonTree(
                new AuthDtos.RegisterRequest(" Nguyễn Văn A ", "A@Test.com", "pass123", "0987654321")
        ).getAsJsonObject();
        assertEquals("Nguyễn Văn A", regJson.get("hoTen").getAsString());
        assertEquals("a@test.com", regJson.get("email").getAsString());
        assertEquals("pass123", regJson.get("matKhau").getAsString());
        assertEquals("0987654321", regJson.get("soDienThoai").getAsString());
        assertFalse(regJson.get("dangKyLamGiangVien").getAsBoolean());

        // Blank optional phone must serialize as null/absent rather than empty string
        AuthDtos.RegisterRequest noPhoneReq = new AuthDtos.RegisterRequest("An", "a@b.vn", "123456", "   ");
        assertNull(noPhoneReq.soDienThoai);
    }

    @Test
    public void authData_deserializesSpringBootJwtAuthResponseAndRoleFallback() {
        String payload = "{"
                + "\"thanhCong\":true,"
                + "\"thongBao\":\"Đăng nhập thành công\","
                + "\"duLieu\":{"
                + "  \"tokenType\":\"Bearer\","
                + "  \"accessToken\":\"eyJhbGciOiJIUzI1NiJ9.test\","
                + "  \"id\":42,"
                + "  \"email\":\"hocvien@studywithme.vn\","
                + "  \"hoTen\":\"Nguyễn Minh Anh\","
                + "  \"danhSachVaiTro\":[\"ROLE_HOC_VIEN\"]"
                + "}}";
        Type type = new TypeToken<ApiResponse<AuthDtos.AuthData>>() {}.getType();
        ApiResponse<AuthDtos.AuthData> res = gson.fromJson(payload, type);

        assertTrue(res.isSuccess());
        assertNotNull(res.getData());
        assertEquals("eyJhbGciOiJIUzI1NiJ9.test", res.getData().accessToken);
        assertEquals("42", res.getData().getUserIdAsString());
        assertEquals("Nguyễn Minh Anh", res.getData().hoTen);
        assertEquals("ROLE_HOC_VIEN", res.getData().getPrimaryRole());

        AuthDtos.AuthData emptyRoles = new AuthDtos.AuthData();
        assertEquals("ROLE_HOC_VIEN", emptyRoles.getPrimaryRole());
        assertNull(emptyRoles.getUserIdAsString());
    }

    @Test
    public void authInterceptor_distinguishesPublicAuthPathsFromProtectedEndpoints() {
        assertTrue(AuthInterceptor.isPublicAuthPath("/api/auth/dang-nhap"));
        assertTrue(AuthInterceptor.isPublicAuthPath("/api/auth/dang-ky"));
        assertTrue(AuthInterceptor.isPublicAuthPath("/api/auth/check-email"));
        assertFalse(AuthInterceptor.isPublicAuthPath("/api/auth/me"));
        assertFalse(AuthInterceptor.isPublicAuthPath("/api/hoc-vien/dat-lich-1k1"));
        assertFalse(AuthInterceptor.isPublicAuthPath(null));
    }

    @Test
    public void pageResponse_deserializesSpringDataPageAndNullSafeContent() {
        String json = "{\"content\":[\"a\",\"b\"],\"totalElements\":12,\"totalPages\":2,\"number\":0,\"size\":10,\"first\":true,\"last\":false}";
        Type type = new TypeToken<PageResponse<String>>() {}.getType();
        PageResponse<String> page = gson.fromJson(json, type);

        assertEquals(2, page.getContent().size());
        assertEquals(12, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertTrue(page.isFirst());
        assertFalse(page.isLast());

        PageResponse<String> emptyPage = gson.fromJson("{}", type);
        assertNotNull(emptyPage.getContent());
        assertTrue(emptyPage.getContent().isEmpty());
    }

    @Test
    public void apiErrorParser_extractsVietnameseErrorsAndNetworkMessages() {
        assertEquals(
                "Email hoặc mật khẩu không chính xác",
                ApiErrorParser.parseErrorJson("{\"thanhCong\":false,\"thongBao\":\"Email hoặc mật khẩu không chính xác\"}")
        );
        assertEquals(
                "Bad request",
                ApiErrorParser.parseErrorJson("{\"success\":false,\"message\":\"Bad request\"}")
        );
        assertEquals(
                "Forbidden",
                ApiErrorParser.parseErrorJson("{\"error\":\"Forbidden\"}")
        );
        assertNull(ApiErrorParser.parseErrorJson("not-json"));
        assertNull(ApiErrorParser.parseErrorJson("  "));
        assertTrue(ApiErrorParser.fromThrowable(new ConnectException("refused")).contains("Không thể kết nối"));
        assertTrue(ApiErrorParser.fromThrowable(new UnknownHostException("host")).contains("Không thể kết nối"));
        assertTrue(ApiErrorParser.fromThrowable(new SocketTimeoutException("timeout")).contains("quá thời gian"));
        assertTrue(ApiErrorParser.fromThrowable(new IOException("broken")).contains("mạng"));
    }

    @Test
    public void validateLoginAndRegister_enforceAllBoundaryConstraints() {
        assertNotNull(AuthDtos.validateLogin("", "123456"));
        assertNotNull(AuthDtos.validateLogin("invalid-email", "123456"));
        assertNotNull(AuthDtos.validateLogin("a_very_long_email_address_exceeding_fifty_chars@example.com", "123456"));
        assertNotNull(AuthDtos.validateLogin("user@test.com", ""));
        assertNotNull(AuthDtos.validateLogin("user@test.com", "123456789012345678901234567890123")); // 33 chars
        assertNull(AuthDtos.validateLogin("user@test.com", "123456"));

        assertNotNull(AuthDtos.validateRegister("   ", "user@test.com", "", "123456", "123456"));
        assertNotNull(AuthDtos.validateRegister("A", "user@test.com", "", "123456", "123456"));
        assertNotNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "12345", "123456", "123456"));
        assertNotNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "098765432109", "123456", "123456")); // 12 digits
        assertNotNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "", "12345", "12345"));
        assertNotNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "", "123456", "654321"));
        assertNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "", "123456", "123456"));
        assertNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "0987654321", "123456", "123456"));
        assertNull(AuthDtos.validateRegister("Minh Anh", "user@test.com", "01234567890", "123456", "123456")); // 11 digits
    }
}
