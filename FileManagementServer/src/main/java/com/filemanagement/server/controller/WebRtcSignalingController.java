package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.WebRtcSignalDto;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controller handling WebRTC signaling and live peer-to-peer communication.
 * Coordinates SDP Offers, Answers, ICE Candidates, and presence between users.
 */
@RestController
@RequestMapping("/api/webrtc")
public class WebRtcSignalingController {

    private final SimpMessagingTemplate messagingTemplate;
    private final Set<String> onlinePeers = ConcurrentHashMap.newKeySet();

    public WebRtcSignalingController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Returns STUN ICE servers for establishing direct P2P connections across NAT.
     */
    @GetMapping("/ice-servers")
    public ApiResponse getIceServers() {
        List<Map<String, String>> servers = new ArrayList<>();
        servers.add(Map.of("urls", "stun:stun.l.google.com:19302"));
        servers.add(Map.of("urls", "stun:stun1.l.google.com:19302"));
        servers.add(Map.of("urls", "stun:stun2.l.google.com:19302"));
        return ApiResponse.ok("ICE servers retrieved", servers);
    }

    /**
     * Get list of currently online WebRTC peers.
     */
    @GetMapping("/peers")
    public ApiResponse getOnlinePeers() {
        return ApiResponse.ok("Online peers retrieved", Collections.unmodifiableSet(onlinePeers));
    }

    /**
     * WebSocket endpoint for exchanging WebRTC signals (SDP offer/answer, ICE candidates).
     * Clients publish to: /app/webrtc/signal
     */
    @MessageMapping("/webrtc/signal")
    public void handleSignal(@Payload WebRtcSignalDto signal) {
        if (signal == null) return;

        String type = signal.getType();
        String sender = signal.getSender();

        if ("JOIN".equalsIgnoreCase(type) && sender != null) {
            onlinePeers.add(sender);
            broadcastPresence();
            return;
        }

        if ("LEAVE".equalsIgnoreCase(type) && sender != null) {
            onlinePeers.remove(sender);
            broadcastPresence();
            return;
        }

        // Forward targeted signal (OFFER, ANSWER, CANDIDATE, MESSAGE)
        String receiver = signal.getReceiver();
        if (receiver != null && !receiver.isBlank()) {
            messagingTemplate.convertAndSendToUser(receiver, "/queue/webrtc", signal);
            // Also send to topic if user-specific routing fallback is needed
            messagingTemplate.convertAndSend("/topic/webrtc/" + receiver, signal);
        } else {
            // Broadcast signal to everyone
            messagingTemplate.convertAndSend("/topic/webrtc", signal);
        }
    }

    private void broadcastPresence() {
        WebRtcSignalDto presenceMsg = new WebRtcSignalDto("SYSTEM", null, "PEER_LIST", String.join(",", onlinePeers));
        messagingTemplate.convertAndSend("/topic/webrtc", presenceMsg);
    }
}
