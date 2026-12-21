package com.filemanagement.websocket;

import com.filemanagement.api.ApiClient;
import com.filemanagement.api.JsonUtil;
import javafx.application.Platform;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * WebSocket client for receiving real-time notifications and file change events
 * from the Spring Boot server.
 * 
 * Uses STOMP-like protocol over raw WebSocket for simplicity.
 * Supports automatic reconnection and message routing.
 */
public class WebSocketClient {

    private static WebSocketClient instance;

    private WebSocket webSocket;
    private final HttpClient httpClient;
    private final ScheduledExecutorService reconnectExecutor;
    private volatile boolean connected = false;
    private volatile boolean shouldReconnect = true;
    private int reconnectAttempts = 0;
    private static final int MAX_RECONNECT_ATTEMPTS = 10;
    private static final int RECONNECT_DELAY_MS = 5000;

    // Event listeners
    private final List<Consumer<String>> notificationListeners = new ArrayList<>();
    private final List<Consumer<String>> fileChangeListeners = new ArrayList<>();
    private final List<Consumer<Boolean>> connectionStatusListeners = new ArrayList<>();
    private final List<Consumer<String>> messageListeners = new ArrayList<>();

    private WebSocketClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(10))
                .build();
        this.reconnectExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ws-reconnect");
            t.setDaemon(true);
            return t;
        });
    }

    public static synchronized WebSocketClient getInstance() {
        if (instance == null) {
            instance = new WebSocketClient();
        }
        return instance;
    }

    /**
     * Connect to the WebSocket server.
     */
    public void connect() {
        if (connected) return;

        String baseUrl = ApiClient.getInstance().getBaseUrl();
        String token = ApiClient.getInstance().getJwtToken();
        String wsUrl = baseUrl.replace("https://", "wss://")
                              .replace("http://", "ws://") + "/ws";

        try {
            var builder = httpClient.newWebSocketBuilder();
            try {
                if (token != null && !token.isBlank()) {
                    builder.header("Authorization", "Bearer " + token);
                }
            } catch (IllegalArgumentException ignored) {
                // Some JDK HTTP clients restrict the Authorization header on WebSocket handshake
            }

            webSocket = builder.buildAsync(URI.create(wsUrl), new WebSocketListener())
                    .get(8, TimeUnit.SECONDS);

            connected = true;
            reconnectAttempts = 0;
            notifyConnectionStatus(true);

            // Send STOMP CONNECT frame with authorization token
            StringBuilder connectFrame = new StringBuilder("CONNECT\naccept-version:1.2\nheart-beat:10000,10000\n");
            if (token != null && !token.isBlank()) {
                connectFrame.append("Authorization:Bearer ").append(token).append("\n");
                connectFrame.append("passcode:").append(token).append("\n");
            }
            connectFrame.append("\n\0");
            webSocket.sendText(connectFrame.toString(), true);

            System.out.println("[WebSocket] Connected to " + wsUrl);
        } catch (Exception e) {
            System.err.println("[WebSocket] Connection failed: " + e.getMessage());
            connected = false;
            notifyConnectionStatus(false);
            scheduleReconnect();
        }
    }

    /**
     * Subscribe to a STOMP destination.
     */
    public void subscribe(String destination) {
        if (!connected || webSocket == null) return;

        String subFrame = "SUBSCRIBE\nid:sub-" + destination.hashCode() +
                "\ndestination:" + destination + "\n\n\0";
        webSocket.sendText(subFrame, true);
        System.out.println("[WebSocket] Subscribed to " + destination);
    }

    /**
     * Subscribe to user-specific notifications.
     */
    public void subscribeToNotifications() {
        subscribe("/user/queue/notifications");
        subscribe("/topic/file-changes");
    }

    /**
     * Send a STOMP message to a destination.
     */
    public void send(String destination, String body) {
        if (!connected || webSocket == null) return;

        String sendFrame = "SEND\ndestination:" + destination +
                "\ncontent-type:application/json\n\n" + body + "\0";
        webSocket.sendText(sendFrame, true);
    }

    /**
     * Disconnect from the WebSocket server.
     */
    public void disconnect() {
        shouldReconnect = false;
        connected = false;
        if (webSocket != null) {
            try {
                String disconnectFrame = "DISCONNECT\n\n\0";
                webSocket.sendText(disconnectFrame, true);
                webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Client disconnect")
                        .get(5, TimeUnit.SECONDS);
            } catch (Exception e) {
                System.err.println("[WebSocket] Error during disconnect: " + e.getMessage());
            }
            webSocket = null;
        }
        notifyConnectionStatus(false);
        reconnectExecutor.shutdownNow();
    }

    // ---- Event listener registration ----

    public void addNotificationListener(Consumer<String> listener) {
        notificationListeners.add(listener);
    }

    public void addFileChangeListener(Consumer<String> listener) {
        fileChangeListeners.add(listener);
    }

    public void addConnectionStatusListener(Consumer<Boolean> listener) {
        connectionStatusListeners.add(listener);
    }

    public void addMessageListener(Consumer<String> listener) {
        messageListeners.add(listener);
    }

    public boolean isConnected() {
        return connected;
    }

    // ---- Internal ----

    private void scheduleReconnect() {
        if (!shouldReconnect || reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            System.err.println("[WebSocket] Max reconnect attempts reached");
            return;
        }

        reconnectAttempts++;
        int delay = RECONNECT_DELAY_MS * reconnectAttempts;
        System.out.println("[WebSocket] Reconnecting in " + delay + "ms (attempt " +
                reconnectAttempts + "/" + MAX_RECONNECT_ATTEMPTS + ")");

        reconnectExecutor.schedule(this::connect, delay, TimeUnit.MILLISECONDS);
    }

    private void handleMessage(String message) {
        // Parse STOMP frame
        if (message.startsWith("MESSAGE")) {
            String destination = extractHeader(message, "destination");
            String body = extractBody(message);

            if (destination != null && body != null) {
                if (destination.contains("notifications")) {
                    Platform.runLater(() ->
                            notificationListeners.forEach(l -> l.accept(body)));
                } else if (destination.contains("file-changes")) {
                    Platform.runLater(() ->
                            fileChangeListeners.forEach(l -> l.accept(body)));
                }

                Platform.runLater(() ->
                        messageListeners.forEach(l -> l.accept(body)));
            }
        } else if (message.startsWith("CONNECTED")) {
            System.out.println("[WebSocket] STOMP session established");
            subscribeToNotifications();
        } else if (message.startsWith("ERROR")) {
            String errorMsg = extractBody(message);
            System.err.println("[WebSocket] STOMP error: " + errorMsg);
        }
    }

    private String extractHeader(String frame, String headerName) {
        for (String line : frame.split("\n")) {
            if (line.startsWith(headerName + ":")) {
                return line.substring(headerName.length() + 1).trim();
            }
        }
        return null;
    }

    private String extractBody(String frame) {
        int bodyStart = frame.indexOf("\n\n");
        if (bodyStart == -1) return null;
        String body = frame.substring(bodyStart + 2);
        // Remove null terminator
        if (body.endsWith("\0")) {
            body = body.substring(0, body.length() - 1);
        }
        return body.trim();
    }

    private void notifyConnectionStatus(boolean status) {
        Platform.runLater(() ->
                connectionStatusListeners.forEach(l -> l.accept(status)));
    }

    // ---- WebSocket Listener ----

    private class WebSocketListener implements WebSocket.Listener {
        private final StringBuilder messageBuffer = new StringBuilder();

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            messageBuffer.append(data);
            if (last) {
                String message = messageBuffer.toString();
                messageBuffer.setLength(0);
                handleMessage(message);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            System.out.println("[WebSocket] Closed: " + statusCode + " - " + reason);
            connected = false;
            notifyConnectionStatus(false);
            if (shouldReconnect) {
                scheduleReconnect();
            }
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            System.err.println("[WebSocket] Error: " + error.getMessage());
            connected = false;
            notifyConnectionStatus(false);
            if (shouldReconnect) {
                scheduleReconnect();
            }
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            System.out.println("[WebSocket] Connection opened");
            webSocket.request(1);
        }
    }
}
