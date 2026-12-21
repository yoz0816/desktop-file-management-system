package com.filemanagement.webrtc;

import com.filemanagement.api.ApiClient;
import com.filemanagement.api.JsonUtil;
import com.filemanagement.websocket.WebSocketClient;
import javafx.application.Platform;

import java.net.http.HttpResponse;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Service managing WebRTC signaling and real-time P2P coordination over WebSocket.
 */
public class WebRtcSignalingService {

    private static WebRtcSignalingService instance;

    private final WebSocketClient wsClient = WebSocketClient.getInstance();
    private final ApiClient apiClient = ApiClient.getInstance();

    private final List<Consumer<WebRtcSignal>> signalListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<List<String>>> peerListListeners = new CopyOnWriteArrayList<>();
    private final List<String> currentPeers = new ArrayList<>();

    private String currentUsername;

    private WebRtcSignalingService() {
        // Register raw message listener on WebSocketClient
        wsClient.addMessageListener(this::handleIncomingMessage);
    }

    public static synchronized WebRtcSignalingService getInstance() {
        if (instance == null) {
            instance = new WebRtcSignalingService();
        }
        return instance;
    }

    /**
     * Start WebRTC signaling for the given user.
     */
    public void start(String username) {
        this.currentUsername = username;
        if (!wsClient.isConnected()) {
            wsClient.connect();
        }

        // Subscribe to public webrtc topic and personal queue
        wsClient.subscribe("/topic/webrtc");
        wsClient.subscribe("/topic/webrtc/" + username);
        wsClient.subscribe("/user/queue/webrtc");

        // Send JOIN announcement
        sendSignal(null, "JOIN", "online");
    }

    /**
     * Send WebRTC signal (OFFER, ANSWER, CANDIDATE, MESSAGE).
     */
    public void sendSignal(String receiver, String type, String payload) {
        if (currentUsername == null) return;

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("sender", currentUsername);
        if (receiver != null) map.put("receiver", receiver);
        map.put("type", type);
        map.put("payload", payload != null ? payload : "");
        map.put("timestamp", System.currentTimeMillis());

        String json = JsonUtil.toJson(map);
        wsClient.send("/app/webrtc/signal", json);
    }

    /**
     * Leave WebRTC signaling.
     */
    public void leave() {
        if (currentUsername != null) {
            sendSignal(null, "LEAVE", "offline");
        }
    }

    /**
     * Fetch configured ICE (STUN) servers from Spring Boot backend.
     */
    public List<String> fetchIceServers() {
        List<String> list = new ArrayList<>();
        try {
            HttpResponse<String> resp = apiClient.get("/api/webrtc/ice-servers");
            if (resp.statusCode() == 200) {
                List<Map<String, Object>> servers = JsonUtil.parseList(resp.body());
                for (Map<String, Object> s : servers) {
                    Object url = s.get("urls");
                    if (url != null) list.add(url.toString());
                }
            }
        } catch (Exception e) {
            System.err.println("[WebRTC] Error fetching ICE servers: " + e.getMessage());
        }
        if (list.isEmpty()) {
            list.add("stun:stun.l.google.com:19302");
        }
        return list;
    }

    public void addSignalListener(Consumer<WebRtcSignal> listener) {
        signalListeners.add(listener);
    }

    public void removeSignalListener(Consumer<WebRtcSignal> listener) {
        signalListeners.remove(listener);
    }

    public void addPeerListListener(Consumer<List<String>> listener) {
        peerListListeners.add(listener);
    }

    public void removePeerListListener(Consumer<List<String>> listener) {
        peerListListeners.remove(listener);
    }

    public List<String> getCurrentPeers() {
        return Collections.unmodifiableList(currentPeers);
    }

    private void handleIncomingMessage(String body) {
        if (body == null || !body.contains("\"type\"")) return;

        try {
            Map<String, Object> map = JsonUtil.parseObject(body);
            if (map == null || !map.containsKey("type")) return;

            String type = (String) map.get("type");
            String sender = (String) map.get("sender");
            String receiver = (String) map.get("receiver");
            String payload = (String) map.get("payload");

            if ("PEER_LIST".equalsIgnoreCase(type)) {
                List<String> peers = new ArrayList<>();
                if (payload != null && !payload.isBlank()) {
                    for (String p : payload.split(",")) {
                        String clean = p.trim();
                        if (!clean.isEmpty()) peers.add(clean);
                    }
                }
                currentPeers.clear();
                currentPeers.addAll(peers);
                Platform.runLater(() -> peerListListeners.forEach(l -> l.accept(peers)));
                return;
            }

            WebRtcSignal signal = new WebRtcSignal(sender, receiver, type, payload);
            Platform.runLater(() -> signalListeners.forEach(l -> l.accept(signal)));
        } catch (Exception e) {
            // Ignore non-signal JSON
        }
    }
}
