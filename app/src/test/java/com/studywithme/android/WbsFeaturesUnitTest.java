package com.studywithme.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.studywithme.android.core.network.StompChatClient;
import com.studywithme.android.feature.chat.data.ChatDtos;
import com.studywithme.android.feature.course.data.CourseDtos;
import com.studywithme.android.feature.payment.data.PaymentDtos;
import com.studywithme.android.feature.profile.data.ProfileDtos;

import org.junit.Test;

import java.math.BigDecimal;

/**
 * Unit tests covering WBS 4–7 parsers, URL/HTML safety guards, STOMP 1.2 frames, and Profile DTOs.
 */
public class WbsFeaturesUnitTest {

    @Test
    public void paymentDtos_extractOrderCodeAndValidateHttpUrl() {
        assertEquals(
                Long.valueOf(1795999123L),
                PaymentDtos.extractOrderCodeFromUrl("http://localhost:8080/payment/payos-callback?status=PAID&orderCode=1795999123")
        );
        assertNull(PaymentDtos.extractOrderCodeFromUrl("http://localhost:8080/checkout?cancel=true"));
        assertNull(PaymentDtos.extractOrderCodeFromUrl("http://localhost:8080/cb?orderCode=not_a_number"));
        assertNull(PaymentDtos.extractOrderCodeFromUrl(null));

        assertTrue(PaymentDtos.isSafeHttpUrl("https://pay.payos.vn/web/abc"));
        assertTrue(PaymentDtos.isSafeHttpUrl("http://10.0.2.2:8080/payment/payos-callback"));
        assertFalse(PaymentDtos.isSafeHttpUrl("javascript:alert(1)"));
        assertFalse(PaymentDtos.isSafeHttpUrl("file:///etc/passwd"));
        assertFalse(PaymentDtos.isSafeHttpUrl(null));
    }

    @Test
    public void courseDtos_durationEffectivePriceAndSafeEmbedHtml() {
        assertEquals("08:05", CourseDtos.formatDuration(485));
        assertEquals("Video", CourseDtos.formatDuration(0));
        assertEquals("Video", CourseDtos.formatDuration(null));

        assertEquals("Chương 1: Hàm số", CourseDtos.formatChapterTitle(0, "Hàm số"));
        assertEquals("Chương 1: Tổng quan", CourseDtos.formatChapterTitle(0, "Chương 1: Tổng quan"));
        assertEquals("Chương 2", CourseDtos.formatChapterTitle(1, "   "));

        CourseDtos.CourseDetailDto detail = new CourseDtos.CourseDetailDto();
        detail.giaGoc = new BigDecimal("1500000");
        assertEquals(new BigDecimal("1500000"), detail.getEffectivePrice());
        detail.giaKhuyenMai = new BigDecimal("899000");
        assertEquals(new BigDecimal("899000"), detail.getEffectivePrice());

        String safeHtml = CourseDtos.buildEmbedHtml("https://www.youtube.com/embed/abc?rel=0&t=1");
        assertTrue(safeHtml.contains("<iframe"));
        assertTrue(safeHtml.contains("&amp;t=1"));

        // Reject non-HTTP schemes and escape quote breakout attempts
        assertEquals("", CourseDtos.buildEmbedHtml("javascript:alert(1)"));
        assertEquals("", CourseDtos.buildEmbedHtml("file:///sdcard/secret"));
        assertEquals("", CourseDtos.buildEmbedHtml(null));
        String escaped = CourseDtos.buildEmbedHtml("https://example.com/v?a='><script>");
        assertFalse(escaped.contains("<script>"));
        assertTrue(escaped.contains("&#39;"));
    }

    @Test
    public void stompFrame_parsesConnectedMessageErrorCrlfAndHeartbeats() {
        StompChatClient.StompFrame connected = StompChatClient.StompFrame.parse("CONNECTED\r\nversion:1.2\r\n\r\n\u0000");
        assertNotNull(connected);
        assertEquals("CONNECTED", connected.command);
        assertEquals("1.2", connected.headers.get("version"));

        StompChatClient.StompFrame msg = StompChatClient.StompFrame.parse(
                "MESSAGE\ndestination:/topic/conversations/abc123\ncontent-type:application/json;charset=UTF-8\nurl:https://a:8080\n\n{\"noiDung\":\"Xin chào\"}\u0000"
        );
        assertNotNull(msg);
        assertEquals("MESSAGE", msg.command);
        assertEquals("/topic/conversations/abc123", msg.headers.get("destination"));
        assertEquals("https://a:8080", msg.headers.get("url"));
        assertEquals("{\"noiDung\":\"Xin chào\"}", msg.body);

        StompChatClient.StompFrame err = StompChatClient.StompFrame.parse("ERROR\nmessage:Unauthorized\n\n\u0000");
        assertNotNull(err);
        assertEquals("ERROR", err.command);
        assertEquals("Unauthorized", err.headers.get("message"));

        assertNull(StompChatClient.StompFrame.parse("\n"));
        assertNull(StompChatClient.StompFrame.parse("\r\n"));
        assertNull(StompChatClient.StompFrame.parse(null));
        assertEquals("10:25", ChatDtos.shortTimestamp("2026-12-02T10:25:30"));
        assertEquals("", ChatDtos.shortTimestamp(null));
    }

    @Test
    public void profileDtos_validatorsAndRoleObjectDeserialization() {
        assertNotNull(ProfileDtos.validateUpdateProfile("  ", "0912345678"));
        assertNotNull(ProfileDtos.validateUpdateProfile("Nguyễn An", "abc"));
        assertNull(ProfileDtos.validateUpdateProfile("Nguyễn An", ""));
        assertNull(ProfileDtos.validateUpdateProfile("Nguyễn An", "0912345678"));

        assertNotNull(ProfileDtos.validateChangePassword("", "New@1234", "New@1234"));
        assertNotNull(ProfileDtos.validateChangePassword("Old@1234", "123", "123"));
        assertNotNull(ProfileDtos.validateChangePassword("Old@1234", "Old@1234", "Old@1234"));
        assertNotNull(ProfileDtos.validateChangePassword("Old@1234", "New@1234", "Other123"));
        assertNull(ProfileDtos.validateChangePassword("Old@1234", "New@1234", "New@1234"));

        // Verify /api/profile/me Set<VaiTro> objects deserialize cleanly
        ProfileDtos.ProfileDto parsed = new Gson().fromJson(
                "{\"id\":1,\"email\":\"a@b.vn\",\"hoTen\":\"An\",\"danhSachVaiTro\":[{\"id\":3,\"tenVaiTro\":\"ROLE_HOC_VIEN\"}]}",
                ProfileDtos.ProfileDto.class
        );
        assertEquals("An", parsed.hoTen);
        assertNotNull(parsed.danhSachVaiTro);
        assertEquals(1, parsed.danhSachVaiTro.size());
    }

    @Test
    public void authInterceptorHostCheck_onlyMatchesFirstPartyApiHost() {
        assertTrue(com.studywithme.android.core.network.AuthInterceptor.isSameHost("10.0.2.2", "10.0.2.2"));
        assertTrue(com.studywithme.android.core.network.AuthInterceptor.isSameHost("api.studywithme.vn", "API.STUDYWITHME.VN"));
        assertFalse(com.studywithme.android.core.network.AuthInterceptor.isSameHost("10.0.2.2", "cdn.example.com"));
        assertFalse(com.studywithme.android.core.network.AuthInterceptor.isSameHost("10.0.2.2", null));
    }

    @Test
    public void chatMessageAdapter_resolvesPeerStompMessageAsNotMine() {
        ChatDtos.MessageDto peerMsg = new ChatDtos.MessageDto();
        peerMsg.nguoiGuiId = 99L;
        peerMsg.laTinNhanCuaToi = true; // Backend broadcast may carry sender's flag
        assertFalse(com.studywithme.android.feature.chat.ui.ChatMessageAdapter.resolveIsMine(peerMsg, 10L));

        ChatDtos.MessageDto ownMsg = new ChatDtos.MessageDto();
        ownMsg.nguoiGuiId = 10L;
        ownMsg.laTinNhanCuaToi = false;
        assertTrue(com.studywithme.android.feature.chat.ui.ChatMessageAdapter.resolveIsMine(ownMsg, 10L));
    }

    @Test
    public void courseDtos_normalizeEmbedUrlHandlesCaseAndQueryEdgeCases() {
        assertEquals(
                "https://www.youtube.com/embed/dQw4w9WgXcQ?rel=0&playsinline=1&modestbranding=1",
                CourseDtos.normalizeEmbedUrl("https://WWW.YOUTUBE.COM/watch?nav=12345678901&v=dQw4w9WgXcQ&t=5s")
        );
        assertEquals(
                "https://www.youtube.com/embed/FxWLzL3NdGc?rel=0&playsinline=1&modestbranding=1",
                CourseDtos.normalizeEmbedUrl("https://YOUTU.BE/FxWLzL3NdGc?si=abc")
        );
        assertEquals(
                "https://www.youtube.com/embed/AbCdEf12345?rel=0&playsinline=1&modestbranding=1",
                CourseDtos.normalizeEmbedUrl("https://www.youtube.com/shorts/AbCdEf12345")
        );
    }
}
