package com.studywithme.android.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.BuildConfig;
import com.studywithme.android.core.storage.TokenManager;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * STOMP 1.2 over raw WebSocket client for StudyWithMe Spring Boot /ws-chat endpoint.
 * Note: Intentionally omits custom Origin header so OriginHandshakeInterceptor allows native clients.
 */
public class StompChatClient {

    public interface Listener {
        void onConnected();
        void onMessage(@NonNull String destination, @NonNull String body);
        void onError(@NonNull Throwable throwable);
        void onDisconnected();
    }

    public static final class StompFrame {
        @NonNull
        public final String command;
        @NonNull
        public final Map<String, String> headers;
        @NonNull
        public final String body;

        public StompFrame(@NonNull String command, @NonNull Map<String, String> headers, @NonNull String body) {
            this.command = command;
            this.headers = headers;
            this.body = body;
        }

        @Nullable
        public static StompFrame parse(@Nullable String raw) {
            if (raw == null) {
                return null;
            }
            String cleaned = raw.replace("\r\n", "\n");
            int nullIdx = cleaned.indexOf('\u0000');
            if (nullIdx >= 0) {
                cleaned = cleaned.substring(0, nullIdx);
            }
            String trimmedStart = cleaned.replaceFirst("^\\n+", "");
            if (trimmedStart.isEmpty()) {
                return null; // Heartbeat frame
            }
            int bodySplit = trimmedStart.indexOf("\n\n");
            String headerSection = bodySplit >= 0 ? trimmedStart.substring(0, bodySplit) : trimmedStart;
            String body = bodySplit >= 0 ? trimmedStart.substring(bodySplit + 2) : "";

            String[] lines = headerSection.split("\n");
            if (lines.length == 0 || lines[0].trim().isEmpty()) {
                return null;
            }
            String command = lines[0].trim();
            Map<String, String> headers = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                int colon = lines[i].indexOf(':');
                if (colon > 0) {
                    String key = lines[i].substring(0, colon).trim();
                    String val = lines[i].substring(colon + 1).trim();
                    headers.put(key, val);
                }
            }
            return new StompFrame(command, Collections.unmodifiableMap(headers), body);
        }
    }

    private final OkHttpClient okHttpClient;
    private final TokenManager tokenManager;
    @Nullable
    private volatile WebSocket webSocket;

    public StompChatClient(@NonNull OkHttpClient okHttpClient, @NonNull TokenManager tokenManager) {
        this.okHttpClient = okHttpClient;
        this.tokenManager = tokenManager;
    }

    public void connect(@NonNull Listener listener) {
        disconnect();

        Request.Builder requestBuilder = new Request.Builder().url(BuildConfig.WS_CHAT_URL);
        String token = tokenManager.getAccessToken();
        if (token != null && !token.trim().isEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer " + token);
        }

        webSocket = okHttpClient.newWebSocket(requestBuilder.build(), new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
                if (ws != webSocket) {
                    return;
                }
                okhttp3.HttpUrl wsUrl = okhttp3.HttpUrl.parse(
                        BuildConfig.WS_CHAT_URL.replaceFirst("^ws://", "http://").replaceFirst("^wss://", "https://")
                );
                String stompHost = wsUrl != null ? wsUrl.host() : "localhost";
                StringBuilder connectFrame = new StringBuilder("CONNECT\naccept-version:1.2\nhost:")
                        .append(stompHost)
                        .append("\nheart-beat:0,15000\n");
                if (token != null && !token.trim().isEmpty()) {
                    connectFrame.append("Authorization:Bearer ").append(token).append("\n");
                }
                connectFrame.append("\n\u0000");
                ws.send(connectFrame.toString());
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
                if (ws != webSocket) {
                    return;
                }
                String[] rawFrames = text.split("\u0000");
                for (String rawFrame : rawFrames) {
                    StompFrame frame = StompFrame.parse(rawFrame);
                    if (frame == null) {
                        continue;
                    }
                    if ("CONNECTED".equals(frame.command)) {
                        listener.onConnected();
                    } else if ("MESSAGE".equals(frame.command)) {
                        String destination = frame.headers.get("destination");
                        listener.onMessage(destination != null ? destination : "", frame.body);
                    } else if ("ERROR".equals(frame.command)) {
                        String msg = frame.headers.get("message");
                        listener.onError(new IllegalStateException(
                                msg != null && !msg.isEmpty() ? msg : "Lỗi kết nối STOMP"
                        ));
                    }
                }
            }

            @Override
            public void onFailure(@NonNull WebSocket ws, @NonNull Throwable t, @Nullable Response response) {
                if (ws != webSocket) {
                    return;
                }
                if (response != null && response.code() == 401) {
                    listener.onError(new SecurityException("HTTP_401"));
                    return;
                }
                listener.onError(t);
            }

            @Override
            public void onClosed(@NonNull WebSocket ws, int code, @NonNull String reason) {
                if (ws != webSocket) {
                    return;
                }
                listener.onDisconnected();
            }
        });
    }

    public void subscribe(@NonNull String id, @NonNull String destination) {
        WebSocket ws = webSocket;
        if (ws == null) {
            return;
        }
        String frame = "SUBSCRIBE\nid:" + id + "\ndestination:" + destination + "\n\n\u0000";
        ws.send(frame);
    }

    public void unsubscribe(@NonNull String id) {
        WebSocket ws = webSocket;
        if (ws == null) {
            return;
        }
        ws.send("UNSUBSCRIBE\nid:" + id + "\n\n\u0000");
    }

    public void send(@NonNull String destination, @NonNull String jsonPayload) {
        WebSocket ws = webSocket;
        if (ws == null) {
            return;
        }
        String frame = "SEND\ndestination:" + destination
                + "\ncontent-type:application/json\n\n"
                + jsonPayload + "\u0000";
        ws.send(frame);
    }

    public void disconnect() {
        WebSocket ws = webSocket;
        webSocket = null;
        if (ws != null) {
            try {
                ws.send("DISCONNECT\n\n\u0000");
                ws.close(1000, "Client disconnected");
            } catch (Exception ignored) {
            }
        }
    }
}
