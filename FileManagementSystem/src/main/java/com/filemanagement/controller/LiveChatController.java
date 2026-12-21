package com.filemanagement.controller;

import com.filemanagement.App;
import com.filemanagement.model.FileRecord;
import com.filemanagement.model.User;
import com.filemanagement.service.ScreenShareService;
import com.filemanagement.service.SessionManager;
import com.filemanagement.service.VideoRecordingService;
import com.filemanagement.service.WebcamService;
import com.filemanagement.webrtc.WebRtcSignal;
import com.filemanagement.webrtc.WebRtcSignalingService;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Controller for Live WebRTC Communication, Host & Guest video calling,
 * automated video meeting recording, and Screen Sharing.
 */
public class LiveChatController {

    // ---- Peer selection & Status ----
    @FXML private ListView<String> peerListView;
    @FXML private Label chatTargetLabel;
    @FXML private Label statusIndicatorLabel;
    @FXML private Label iceStatusLabel;
    @FXML private Button btnStartCall;

    // ---- Header, Topic, Host/Guest Badges ----
    @FXML private TextField topicInputField;
    @FXML private HBox recordingBadgeBox;
    @FXML private Circle recBlinkDot;
    @FXML private Label recordingTimerLabel;
    @FXML private Button btnStartRecording;
    @FXML private Button btnStopRecording;
    @FXML private Label hostBadgeLabel;
    @FXML private Label guestBadgeLabel;

    // ---- Video Feeds (Host only — guest tiles are dynamic) ----
    @FXML private StackPane hostVideoContainer;
    @FXML private VBox hostPlaceholderBox;
    @FXML private ImageView hostCameraView;
    @FXML private Label hostVideoNameLabel;
    @FXML private Label hostAvatarLabel;
    @FXML private Label hostStreamStatusLabel;
    @FXML private Label hostMicStatusLabel;
    @FXML private Label hostCamStatusLabel;
    @FXML private HBox hostAudioWaveBox;

    // ---- Multi-guest tile panel ----
    @FXML private javafx.scene.layout.FlowPane guestTilesPane;
    @FXML private Label noGuestsLabel;
    @FXML private Label participantCountLabel;

    // ---- Legacy compat labels (hidden in FXML, kept so FXML loader doesn't fail) ----
    @FXML private StackPane guestVideoContainer;
    @FXML private VBox guestPlaceholderBox;
    @FXML private ImageView guestCameraView;
    @FXML private Label guestVideoNameLabel;
    @FXML private Label guestAvatarLabel;
    @FXML private Label guestStreamStatusLabel;
    @FXML private Label guestAudioStatusLabel;
    @FXML private Label guestQualityBadge;
    @FXML private HBox guestAudioWaveBox;

    // ---- Media Controls ----
    @FXML private Button btnToggleMic;
    @FXML private Button btnToggleCam;
    @FXML private Button btnEndCall;

    // ---- Live Chat & Transcript ----
    @FXML private VBox messageContainer;
    @FXML private ScrollPane messageScrollPane;
    @FXML private TextField messageInputField;

    // ---- Screen Share UI (new) ----
    @FXML private Button btnStartScreenShare;
    @FXML private Button btnStopScreenShare;
    @FXML private HBox screenShareBadgeBox;
    @FXML private Circle screenShareDot;
    @FXML private Label screenShareStatusInfo;
    @FXML private Label screenShareHeaderLabel;
    @FXML private Label screenShareFpsLabel;
    @FXML private VBox screenSharePlaceholder;
    @FXML private ImageView screenShareImageView;
    @FXML private StackPane screenViewerContainer;
    @FXML private TabPane mainTabPane;

    // ---- Services ----
    private final WebRtcSignalingService signalingService = WebRtcSignalingService.getInstance();
    private final VideoRecordingService recordingService = VideoRecordingService.getInstance();
    private final ScreenShareService screenShareService = ScreenShareService.getInstance();
    private final WebcamService webcamService = WebcamService.getInstance();

    private java.util.function.Consumer<List<String>> peerListListener;
    private java.util.function.Consumer<WebRtcSignal> signalListener;

    // ---- State ----
    private String currentUser;
    private String selectedTargetUser = null;
    private String currentHost = null;
    private String currentGuest = null;
    private String currentTopic = "Live Collaboration Session";

    private boolean isCallActive = false;
    private boolean micMuted = false;
    private boolean camMuted = false;

    /** Max simultaneous guests in a group call. */
    private static final int MAX_GUESTS = 4;

    /**
     * Live data for one remote guest tile in the group call grid.
     */
    private static class GuestTile {
        final String username;
        final VBox card;
        final ImageView cameraView;
        final VBox placeholderBox;
        final Label nameLabel;
        final Label statusLabel;
        final HBox audioWaveBox;

        GuestTile(String username, VBox card, ImageView cameraView,
                  VBox placeholderBox, Label nameLabel, Label statusLabel, HBox audioWaveBox) {
            this.username    = username;
            this.card        = card;
            this.cameraView  = cameraView;
            this.placeholderBox = placeholderBox;
            this.nameLabel   = nameLabel;
            this.statusLabel = statusLabel;
            this.audioWaveBox = audioWaveBox;
        }
    }

    /** Active call peers mapped by username → tile. Synchronized for safe reads from capture thread. */
    private final Map<String, GuestTile> activePeers = Collections.synchronizedMap(new LinkedHashMap<>());
    /** Tracks senders with an active incoming-offer dialog to prevent duplicate popups. */
    private final Set<String> pendingOffers = ConcurrentHashMap.newKeySet();

    // Screen share state
    private volatile boolean isScreenSharing = false;
    private volatile boolean isReceivingScreenShare = false;
    private final AtomicInteger frameCount = new AtomicInteger(0);
    private long screenShareStartMs = 0;

    private Timeline recordingTimerTimeline;
    private Timeline audioWaveTimeline;
    private Timeline screenShareBlinkTimeline;
    private Timeline screenShareFpsTimeline;

    private Runnable onRecordingSavedCallback;

    public void setOnRecordingSavedCallback(Runnable callback) {
        this.onRecordingSavedCallback = callback;
    }

    // =========================================================
    //  INITIALIZE
    // =========================================================

    @FXML
    public void initialize() {
        User user = SessionManager.getInstance().getCurrentUser();
        this.currentUser = (user != null) ? user.getUsername() : "User";
        this.currentHost = currentUser;

        hostBadgeLabel.setText("👑 HOST: " + currentUser);
        hostVideoNameLabel.setText(currentUser + " (You)");

        // Bind host camera ImageView to its container
        if (hostCameraView != null && hostVideoContainer != null) {
            hostCameraView.fitWidthProperty().bind(Bindings.max(120, hostVideoContainer.widthProperty().subtract(12)));
            hostCameraView.fitHeightProperty().bind(Bindings.max(120, hostVideoContainer.heightProperty().subtract(12)));
        }
        // Show empty-state label in guest tiles panel on startup
        updateParticipantCount();

        // Start Signaling Service
        signalingService.start(currentUser);

        // Fetch ICE STUN servers
        new Thread(() -> {
            List<String> iceServers = signalingService.fetchIceServers();
            Platform.runLater(() -> {
                if (iceStatusLabel != null) {
                    iceStatusLabel.setText("STUN: " + (iceServers.isEmpty()
                            ? "None" : iceServers.get(0)));
                }
            });
        }).start();

        // Listen for peer list changes
        peerListListener = this::updatePeerList;
        signalingService.addPeerListListener(peerListListener);

        // Listen for all signals (messages, screen frames, camera frames, calls)
        signalListener = this::handleIncomingSignal;
        signalingService.addSignalListener(signalListener);

        // Register screen share frame receiver
        screenShareService.setOnFrameReceived(this::displayReceivedScreenFrame);

        // Peer selection listener
        peerListView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.equals(currentUser)) {
                if (newVal.startsWith("🌐 Broadcast")) {
                    selectedTargetUser = null;
                    guestBadgeLabel.setText("👤 GUEST: All Users");
                    chatTargetLabel.setText("Chat Room: Broadcast (All Users)");
                } else {
                    selectedTargetUser = newVal.replace("🟢 ", "").trim();
                    currentGuest = selectedTargetUser;
                    guestBadgeLabel.setText("👤 GUEST: " + selectedTargetUser);
                    chatTargetLabel.setText("Direct Peer: " + selectedTargetUser);
                }
            }
        });

        // Auto-scroll chat
        messageContainer.heightProperty().addListener((obs, oldVal, newVal) -> {
            if (messageScrollPane != null) messageScrollPane.setVvalue(1.0);
        });

        // Initial peer list
        peerListView.getItems().add("🌐 Broadcast (All Users)");
        peerListView.getSelectionModel().select(0);

        // Start audio wave animation
        startAudioWaveAnimation();

        // Automatically open PC webcam for local preview (and peer streaming when peers connect)
        startLocalCamera();
        // Initialise participant count badge
        updateParticipantCount();
    }

    // =========================================================
    //  PEER LIST
    // =========================================================

    private void updatePeerList(List<String> peers) {
        String currentSelection = peerListView.getSelectionModel().getSelectedItem();
        peerListView.getItems().clear();
        peerListView.getItems().add("🌐 Broadcast (All Users)");
        int otherPeerCount = 0;
        for (String peer : peers) {
            if (!peer.equalsIgnoreCase(currentUser)) {
                peerListView.getItems().add("🟢 " + peer);
                otherPeerCount++;
            }
        }
        // Remove any active call guests who went offline
        for (String activePeer : getActivePeerTargets()) {
            boolean stillOnline = peers.stream().anyMatch(p -> p.equalsIgnoreCase(activePeer));
            if (!stillOnline) {
                removePeerTile(activePeer);
            }
        }
        webcamService.setStreamingToPeers(isCallActive || otherPeerCount > 0);
        if (currentSelection != null && peerListView.getItems().contains(currentSelection)) {
            peerListView.getSelectionModel().select(currentSelection);
        } else {
            peerListView.getSelectionModel().select(0);
        }
    }

    // =========================================================
    //  INCOMING SIGNAL HANDLER
    // =========================================================

    private void handleIncomingSignal(WebRtcSignal signal) {
        if (signal == null) return;
        String sender = signal.getSender();
        if (currentUser != null && currentUser.equalsIgnoreCase(sender)) return; // own echo

        String type = signal.getType();
        String payload = signal.getPayload();

        switch (type.toUpperCase()) {

            case "MESSAGE":
                addMessageBubble(sender, payload, false);
                if (recordingService.isRecording()) {
                    recordingService.logTranscript(sender, payload);
                }
                break;

            case "OFFER":
                handleIncomingCallOffer(sender, payload);
                break;

            case "ANSWER":
                handleCallAccepted(sender);
                break;

            case "CALL_DECLINED":
                Platform.runLater(() -> {
                    addSystemMessage("❌ " + sender + " declined the call"
                            + (payload != null && !payload.isBlank() ? " (" + payload + ")" : "."));
                    if (!isCallActive) {
                        statusIndicatorLabel.setText("Ready for Live Communication");
                    }
                });
                break;

            case "GROUP_PEERS":
                handleGroupPeersSync(payload);
                break;

            case "CALL_LEAVE":
                Platform.runLater(() -> removePeerTile(sender));
                break;

            case "START_RECORDING":
                Platform.runLater(() -> {
                    addSystemMessage("🔴 Host " + sender + " started recording this session.");
                    showRecordingActiveUI(true);
                });
                break;

            case "STOP_RECORDING":
                Platform.runLater(() -> {
                    addSystemMessage("⏹ Session recording stopped by " + sender + ". Video saved.");
                    showRecordingActiveUI(false);
                });
                break;

            // ---- Screen Share Signals ----
            case "SCREEN_SHARE_START":
                Platform.runLater(() -> {
                    isReceivingScreenShare = true;
                    frameCount.set(0);
                    screenShareStartMs = System.currentTimeMillis();
                    screenShareHeaderLabel.setText(
                            "🖥 Receiving Screen from: " + sender);
                    updateScreenShareReceiverUI(true, sender);
                    addSystemMessage("🖥 " + sender + " started sharing their screen.");
                    // Auto-switch to Screen Share tab
                    if (mainTabPane != null && mainTabPane.getTabs().size() > 1) {
                        mainTabPane.getSelectionModel().select(1);
                    }
                });
                break;

            case "SCREEN_FRAME":
                if (isReceivingScreenShare && payload != null) {
                    frameCount.incrementAndGet();
                    screenShareService.decodeAndDeliverFrame(payload);
                }
                break;

            case "SCREEN_SHARE_STOP":
                Platform.runLater(() -> {
                    isReceivingScreenShare = false;
                    screenShareHeaderLabel.setText("Screen Share — Session Ended");
                    updateScreenShareReceiverUI(false, sender);
                    addSystemMessage("⏹ " + sender + " stopped screen sharing.");
                });
                break;

            // ---- Live PC Camera Video Signals ----
            case "VIDEO_FRAME":
                if (payload != null && !payload.isBlank()) {
                    Image remoteFrame = webcamService.decodeFrame(payload);
                    if (remoteFrame != null) {
                        final String frameSender = sender;
                        Platform.runLater(() -> displayRemoteCameraFrame(frameSender, remoteFrame));
                    }
                }
                break;

            case "VIDEO_CAM_STOP":
                Platform.runLater(() -> resetPeerCameraView(sender, sender + " turned camera off"));
                break;

            case "JOIN":
                addSystemMessage(sender + " joined live communication.");
                break;

            case "LEAVE":
                addSystemMessage(sender + " left live communication.");
                Platform.runLater(() -> removePeerTile(sender));
                break;

            default:
                break;
        }
    }

    // =========================================================
    //  CALL HANDLERS
    // =========================================================

    private void handleIncomingCallOffer(String sender, String payload) {
        if (sender == null || activePeers.containsKey(sender) || !pendingOffers.add(sender)) {
            return;
        }
        String topic = "Collaboration Session";
        if (payload != null && payload.contains("|")) {
            String[] parts = payload.split("\\|");
            if (parts.length > 1) topic = parts[1];
        }
        final String finalTopic = topic;
        this.currentTopic = finalTopic;

        Platform.runLater(() -> {
            try {
                if (activePeers.size() >= MAX_GUESTS) {
                    // Session full — politely decline
                    signalingService.sendSignal(sender, "CALL_DECLINED", "Session full (" + MAX_GUESTS + " guests max)");
                    addSystemMessage("⚠ Call from " + sender + " declined — session is full (" + MAX_GUESTS + " guests).");
                    return;
                }

                if (topicInputField != null && topicInputField.getText().isBlank()) topicInputField.setText(finalTopic);

                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Incoming Live Video Call");
                alert.setHeaderText("📞 Call from: " + sender);
                alert.setContentText("Topic: " + finalTopic
                        + "\n\nAccept this video session? ("
                        + activePeers.size() + "/" + MAX_GUESTS + " guest slots used)");
                alert.showAndWait().ifPresentOrElse(response -> {
                    if (response == ButtonType.OK) {
                        signalingService.sendSignal(sender, "ANSWER", "ACCEPT_CALL");
                        addPeerToCall(sender);
                        addSystemMessage("✅ Accepted call from " + sender + " on '" + finalTopic + "'.");
                    } else {
                        signalingService.sendSignal(sender, "CALL_DECLINED", "Declined by user");
                    }
                }, () -> signalingService.sendSignal(sender, "CALL_DECLINED", "Dismissed"));
            } finally {
                pendingOffers.remove(sender);
            }
        });
    }

    private void handleCallAccepted(String sender) {
        Platform.runLater(() -> {
            addPeerToCall(sender);
            broadcastGroupPeers();
            addSystemMessage("🟢 " + sender + " accepted the video call. Live stream active.");
        });
    }

    /** Returns a thread-safe snapshot of currently active guest usernames. */
    private List<String> getActivePeerTargets() {
        synchronized (activePeers) {
            return new ArrayList<>(activePeers.keySet());
        }
    }

    /**
     * Broadcasts the full list of active call participants so all guests see each other (mesh).
     */
    private void broadcastGroupPeers() {
        List<String> peerTargets = getActivePeerTargets();
        if (peerTargets.size() <= 1) return; // only needed for 3+ total participants
        List<String> members = new ArrayList<>();
        members.add(currentUser);
        members.addAll(peerTargets);
        String memberCsv = String.join(",", members);
        for (String target : peerTargets) {
            signalingService.sendSignal(target, "GROUP_PEERS", memberCsv);
        }
    }

    /**
     * Syncs group call participants received via GROUP_PEERS so guests mesh with all other guests.
     */
    private void handleGroupPeersSync(String payload) {
        if (payload == null || payload.isBlank()) return;
        Platform.runLater(() -> {
            for (String member : payload.split(",")) {
                addPeerToCall(member.trim());
            }
        });
    }

    /**
     * Adds a peer to the active group call and creates their video tile.
     * Must be called on the JavaFX Application Thread.
     */
    private void addPeerToCall(String peerName) {
        if (peerName == null || peerName.isEmpty()
                || peerName.equalsIgnoreCase(currentUser)
                || activePeers.containsKey(peerName)
                || activePeers.size() >= MAX_GUESTS) {
            return;
        }

        // Build guest tile card programmatically
        ImageView camView = new ImageView();
        camView.setPreserveRatio(true);
        camView.setSmooth(true);
        camView.setVisible(false);
        camView.setManaged(false);
        camView.setFitWidth(220);
        camView.setFitHeight(160);

        Label avatarLbl  = new Label("👤");
        avatarLbl.setStyle("-fx-font-size: 36px;");
        Label statusLbl  = new Label("Waiting for camera...");
        statusLbl.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 10px;");
        statusLbl.setWrapText(true);

        HBox waveBox = buildAudioWave("#a855f7");

        VBox placeholder = new VBox(8, avatarLbl, statusLbl, waveBox);
        placeholder.setAlignment(javafx.geometry.Pos.CENTER);

        StackPane videoStack = new StackPane(camView, placeholder);
        videoStack.setStyle("-fx-background-color: #090d16; -fx-background-radius: 8px; -fx-padding: 6px;");
        videoStack.setMinHeight(140);
        VBox.setVgrow(videoStack, Priority.ALWAYS);

        Label nameLbl = new Label(peerName);
        nameLbl.setStyle("-fx-text-fill: #f8fafc; -fx-font-weight: bold; -fx-font-size: 11px;");
        Label guestTag = new Label("👤 GUEST");
        guestTag.setStyle("-fx-background-color: #6366f1; -fx-text-fill: white; "
                + "-fx-font-weight: bold; -fx-font-size: 9px; -fx-padding: 2px 5px; -fx-background-radius: 4px;");
        Label liveDot  = new Label("● Live");
        liveDot.setStyle("-fx-text-fill: #10b981; -fx-font-size: 9px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(4, guestTag, nameLbl, spacer, liveDot);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        // "Remove" button to kick peer from call
        Button btnKick = new Button("✕");
        btnKick.setStyle("-fx-background-color: rgba(239,68,68,0.15); -fx-text-fill: #ef4444; "
                + "-fx-background-radius: 4px; -fx-padding: 2px 6px; -fx-cursor: hand; -fx-font-size: 10px;");
        btnKick.setOnAction(e -> {
            signalingService.sendSignal(peerName, "CALL_LEAVE", "REMOVED");
            removePeerTile(peerName);
        });
        HBox footer = new HBox(btnKick);
        footer.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        VBox card = new VBox(6, header, videoStack, footer);
        card.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        card.setPrefWidth(240);
        card.setMinWidth(200);
        card.setStyle("-fx-background-color: #1e293b; -fx-border-color: #6366f1; "
                + "-fx-border-radius: 10px; -fx-background-radius: 10px; -fx-padding: 10px;");

        GuestTile tile = new GuestTile(peerName, card, camView, placeholder, nameLbl, statusLbl, waveBox);
        activePeers.put(peerName, tile);

        // Hide the "no guests" empty label and add the tile
        if (noGuestsLabel != null) { noGuestsLabel.setVisible(false); noGuestsLabel.setManaged(false); }
        if (guestTilesPane != null) guestTilesPane.getChildren().add(card);

        isCallActive = true;
        webcamService.setStreamingToPeers(true);
        if (!camMuted && !webcamService.isRunning()) startLocalCamera();
        updateParticipantCount();

        // Update header badge
        guestBadgeLabel.setText("👥 GUESTS: " + activePeers.size());
        statusIndicatorLabel.setText("🟢 Live — " + activePeers.size() + " peer(s) connected");
    }

    /**
     * Removes a peer's tile from the group call UI.
     * Must be called on the JavaFX Application Thread.
     */
    private void removePeerTile(String peerName) {
        GuestTile tile = activePeers.remove(peerName);
        if (tile != null && guestTilesPane != null) {
            guestTilesPane.getChildren().remove(tile.card);
        }
        if (activePeers.isEmpty()) {
            if (noGuestsLabel != null) {
                noGuestsLabel.setVisible(true);
                noGuestsLabel.setManaged(true);
                if (guestTilesPane != null && !guestTilesPane.getChildren().contains(noGuestsLabel)) {
                    guestTilesPane.getChildren().add(noGuestsLabel);
                }
            }
            isCallActive = false;
            webcamService.setStreamingToPeers(
                    peerListView != null && peerListView.getItems().size() > 1);
            statusIndicatorLabel.setText("Ready for Live Communication");
            guestBadgeLabel.setText("👤 GUEST: None");
        } else {
            guestBadgeLabel.setText("👥 GUESTS: " + activePeers.size());
            statusIndicatorLabel.setText("🟢 Live — " + activePeers.size() + " peer(s) connected");
        }
        updateParticipantCount();
        addSystemMessage(peerName + " left the call.");
    }

    /** Updates the participant count badge below the video area. */
    private void updateParticipantCount() {
        if (participantCountLabel == null) return;
        int total = 1 + activePeers.size(); // host (you) + guests
        participantCountLabel.setText("👥 " + total + " participant" + (total == 1 ? " (you)" : "s"));
        if (guestQualityBadge != null) {
            if (activePeers.isEmpty()) {
                guestQualityBadge.setText("📶 Ready");
                guestQualityBadge.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 10px; -fx-font-weight: bold;");
            } else {
                guestQualityBadge.setText("📶 HD 720p");
                guestQualityBadge.setStyle("-fx-text-fill: #10b981; -fx-font-size: 10px; -fx-font-weight: bold;");
            }
        }
    }

    /** Builds a small animated audio-wave HBox in the given colour. */
    private HBox buildAudioWave(String colour) {
        HBox box = new HBox(3);
        box.setAlignment(javafx.geometry.Pos.CENTER);
        int[] heights = {10, 18, 24, 15, 8};
        for (int h : heights) {
            Region bar = new Region();
            bar.setPrefWidth(3);
            bar.setPrefHeight(h);
            bar.setStyle("-fx-background-color: " + colour + "; -fx-background-radius: 2px;");
            box.getChildren().add(bar);
        }
        return box;
    }

    private void setCallState(boolean active, String remotePeer) {
        this.isCallActive = active;
        if (active) {
            webcamService.setStreamingToPeers(true);
            if (!camMuted && !webcamService.isRunning()) startLocalCamera();
        } else {
            // End call: clear all peer tiles
            if (guestTilesPane != null) guestTilesPane.getChildren().clear();
            activePeers.clear();
            if (noGuestsLabel != null) { noGuestsLabel.setVisible(true); noGuestsLabel.setManaged(true); }
            if (guestTilesPane != null) guestTilesPane.getChildren().add(noGuestsLabel);
            statusIndicatorLabel.setText("Ready for Live Communication");
            guestBadgeLabel.setText("👤 GUEST: None");
            boolean hasPeers = peerListView != null && peerListView.getItems().size() > 1;
            webcamService.setStreamingToPeers(hasPeers);
            updateParticipantCount();
        }
    }

    @FXML
    private void handleStartCall() {
        if (selectedTargetUser == null) {
            new Alert(Alert.AlertType.INFORMATION,
                    "Please select a specific peer from the online users list.").showAndWait();
            return;
        }
        if (activePeers.containsKey(selectedTargetUser)) {
            new Alert(Alert.AlertType.INFORMATION,
                    selectedTargetUser + " is already in the call.").showAndWait();
            return;
        }
        if (activePeers.size() >= MAX_GUESTS) {
            new Alert(Alert.AlertType.WARNING,
                    "Group call is full (" + MAX_GUESTS + " guests max). "
                            + "End the call with one guest before adding another.").showAndWait();
            return;
        }
        String topic = topicInputField.getText();
        if (topic == null || topic.isBlank()) topic = "Live Discussion";
        this.currentTopic = topic.trim();
        this.currentHost  = currentUser;
        this.currentGuest = selectedTargetUser;

        hostBadgeLabel.setText("👑 HOST: " + currentUser);

        signalingService.sendSignal(selectedTargetUser, "OFFER", "SDP_OFFER|" + currentTopic);
        addSystemMessage("📞 Calling " + selectedTargetUser + " on Topic: '" + currentTopic + "'...");
        statusIndicatorLabel.setText("Calling " + selectedTargetUser + "...");
    }

    // =========================================================
    //  SCREEN SHARE HANDLERS
    // =========================================================

    @FXML
    private void handleStartScreenShare() {
        if (isScreenSharing) return;

        // Notify peer(s) that screen share is starting
        signalingService.sendSignal(selectedTargetUser, "SCREEN_SHARE_START",
                currentUser + " is sharing screen");

        isScreenSharing = true;
        screenShareService.startSharing(selectedTargetUser);

        // Update sender UI
        btnStartScreenShare.setVisible(false);
        btnStartScreenShare.setManaged(false);
        btnStopScreenShare.setVisible(true);
        btnStopScreenShare.setManaged(true);

        if (screenShareBadgeBox != null) {
            screenShareBadgeBox.setVisible(true);
            screenShareBadgeBox.setManaged(true);
        }
        if (screenShareStatusInfo != null) {
            screenShareStatusInfo.setText("Sharing → "
                    + (selectedTargetUser != null ? selectedTargetUser : "All"));
        }
        if (screenShareHeaderLabel != null) {
            screenShareHeaderLabel.setText("🖥 You are sharing your screen"
                    + (selectedTargetUser != null ? " → " + selectedTargetUser : " → All"));
        }

        // Start blink animation
        startScreenShareBlinkAnimation();

        // Start fps counter timeline
        startScreenShareFpsCounter();

        addSystemMessage("🖥 You started sharing your screen"
                + (selectedTargetUser != null ? " → " + selectedTargetUser : "."));

        // Auto-switch to screen share tab so sender can see it's working
        if (mainTabPane != null && mainTabPane.getTabs().size() > 1) {
            mainTabPane.getSelectionModel().select(1);
        }
    }

    @FXML
    private void handleStopScreenShare() {
        if (!isScreenSharing) return;

        screenShareService.stopSharing();
        isScreenSharing = false;

        btnStartScreenShare.setVisible(true);
        btnStartScreenShare.setManaged(true);
        btnStopScreenShare.setVisible(false);
        btnStopScreenShare.setManaged(false);

        if (screenShareBadgeBox != null) {
            screenShareBadgeBox.setVisible(false);
            screenShareBadgeBox.setManaged(false);
        }
        if (screenShareStatusInfo != null) screenShareStatusInfo.setText("Inactive");
        if (screenShareHeaderLabel != null) {
            screenShareHeaderLabel.setText("Screen Share — Stopped");
        }
        if (screenShareFpsLabel != null) screenShareFpsLabel.setText("");

        if (screenShareBlinkTimeline != null) screenShareBlinkTimeline.stop();
        if (screenShareFpsTimeline != null) screenShareFpsTimeline.stop();

        addSystemMessage("⏹ You stopped sharing your screen.");
    }

    /**
     * Displays an incoming screen-share frame (called on JavaFX thread from ScreenShareService).
     */
    private void displayReceivedScreenFrame(Image frame) {
        if (screenShareImageView != null && frame != null) {
            screenShareImageView.setImage(frame);
            screenShareImageView.setVisible(true);
            screenShareImageView.setManaged(true);
            if (screenSharePlaceholder != null) {
                screenSharePlaceholder.setVisible(false);
                screenSharePlaceholder.setManaged(false);
            }
        }
    }

    private void updateScreenShareReceiverUI(boolean active, String sender) {
        if (screenSharePlaceholder != null) {
            screenSharePlaceholder.setVisible(!active);
            screenSharePlaceholder.setManaged(!active);
        }
        if (screenShareImageView != null) {
            if (!active) {
                screenShareImageView.setVisible(false);
                screenShareImageView.setManaged(false);
                screenShareImageView.setImage(null);
            }
        }
        if (screenShareStatusInfo != null) {
            screenShareStatusInfo.setText(active ? "Receiving from " + sender : "Inactive");
        }
        if (screenShareFpsLabel != null && !active) {
            screenShareFpsLabel.setText("");
        }
    }

    private void startScreenShareBlinkAnimation() {
        if (screenShareBlinkTimeline != null) screenShareBlinkTimeline.stop();
        screenShareBlinkTimeline = new Timeline(
                new KeyFrame(Duration.millis(600), e -> {
                    if (screenShareDot != null) {
                        screenShareDot.setVisible(!screenShareDot.isVisible());
                    }
                })
        );
        screenShareBlinkTimeline.setCycleCount(Animation.INDEFINITE);
        screenShareBlinkTimeline.play();
    }

    private void startScreenShareFpsCounter() {
        if (screenShareFpsTimeline != null) screenShareFpsTimeline.stop();
        screenShareFpsTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    int frames = frameCount.getAndSet(0);
                    if (screenShareFpsLabel != null) {
                        long elapsedSec = (System.currentTimeMillis() - screenShareStartMs) / 1000;
                        screenShareFpsLabel.setText(frames + " fps · "
                                + formatDuration(elapsedSec) + " elapsed");
                    }
                })
        );
        screenShareFpsTimeline.setCycleCount(Animation.INDEFINITE);
        screenShareFpsTimeline.play();
    }

    // =========================================================
    //  RECORDING HANDLERS
    // =========================================================

    @FXML
    private void handleStartRecording() {
        String topic = topicInputField.getText();
        if (topic == null || topic.isBlank()) topic = "Discussion Session";
        this.currentTopic = topic.trim();

        String host = (currentHost != null) ? currentHost : currentUser;
        String guest = (currentGuest != null) ? currentGuest
                : (selectedTargetUser != null ? selectedTargetUser : "Participants");

        recordingService.startRecording(host, guest, currentTopic);

        if (selectedTargetUser != null) {
            signalingService.sendSignal(selectedTargetUser, "START_RECORDING", currentTopic);
        }

        showRecordingActiveUI(true);
        addSystemMessage("🔴 Recording Started: '" + currentTopic
                + "' [Host: " + host + ", Guest: " + guest + "].");
    }

    @FXML
    private void handleStopRecording() {
        if (!recordingService.isRecording()) return;

        User user = SessionManager.getInstance().getCurrentUser();
        try {
            FileRecord record = recordingService.stopAndSaveRecording(user);

            if (selectedTargetUser != null) {
                signalingService.sendSignal(selectedTargetUser, "STOP_RECORDING",
                        record.getFilename());
            }

            showRecordingActiveUI(false);
            addSystemMessage("💾 Recording Saved: " + record.getFilename()
                    + " (" + record.getFormattedSize() + ") to Videos.");

            if (onRecordingSavedCallback != null) {
                Platform.runLater(onRecordingSavedCallback);
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Meeting Video Saved");
            alert.setHeaderText("🎬 Video Recording Stored in Repository");
            alert.setContentText(
                    "Filename: " + record.getFilename() + "\n" +
                    "Category: " + record.getFileCategory().getDisplayName() + "\n" +
                    "Size: " + record.getFormattedSize() + "\n" +
                    "Storage Path: " + record.getStoragePath() + "\n\n" +
                    "This video file is now available in Files → Videos."
            );
            ButtonType btnOpenFolder = new ButtonType("Open Folder");
            alert.getButtonTypes().add(btnOpenFolder);
            alert.showAndWait().ifPresent(res -> {
                if (res == btnOpenFolder) {
                    try {
                        File folder = new File(record.getStoragePath()).getParentFile();
                        if (folder != null && folder.exists()) Desktop.getDesktop().open(folder);
                    } catch (Exception ex) {
                        System.err.println("Could not open folder: " + ex.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR,
                    "Failed to save video recording: " + e.getMessage()).showAndWait();
        }
    }

    private void showRecordingActiveUI(boolean recording) {
        recordingBadgeBox.setVisible(recording);
        recordingBadgeBox.setManaged(recording);
        btnStartRecording.setVisible(!recording);
        btnStartRecording.setManaged(!recording);
        btnStopRecording.setVisible(recording);
        btnStopRecording.setManaged(recording);

        if (recording) {
            if (recordingTimerTimeline != null) recordingTimerTimeline.stop();
            recordingTimerTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                recordingTimerLabel.setText("REC " + recordingService.getFormattedElapsed());
                recBlinkDot.setVisible(!recBlinkDot.isVisible());
            }));
            recordingTimerTimeline.setCycleCount(Animation.INDEFINITE);
            recordingTimerTimeline.play();
        } else {
            if (recordingTimerTimeline != null) recordingTimerTimeline.stop();
            recBlinkDot.setVisible(true);
        }
    }

    // =========================================================
    //  MIC / CAM / END CALL
    // =========================================================

    @FXML
    private void handleToggleMic() {
        micMuted = !micMuted;
        if (micMuted) {
            btnToggleMic.setText("🔇 Unmute Mic");
            btnToggleMic.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-background-radius: 6px; -fx-padding: 6px 12px; -fx-font-size: 11px;");
            hostMicStatusLabel.setText("🔇 Mic Muted");
            hostMicStatusLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 10px;");
        } else {
            btnToggleMic.setText("🎤 Mute Mic");
            btnToggleMic.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-background-radius: 6px; -fx-padding: 6px 12px; -fx-font-size: 11px;");
            hostMicStatusLabel.setText("🎤 Mic ON");
            hostMicStatusLabel.setStyle("-fx-text-fill: #10b981; -fx-font-size: 10px;");
        }
    }

    @FXML
    private void handleToggleCam() {
        camMuted = !camMuted;
        if (camMuted) {
            stopLocalCamera();
            sendToActivePeersOrSelected("VIDEO_CAM_STOP", "OFF");
        } else {
            startLocalCamera();
        }
    }

    /** Sends a signal to every active call guest, or to {@code selectedTargetUser} when idle. */
    private void sendToActivePeersOrSelected(String type, String payload) {
        List<String> targets = getActivePeerTargets();
        if (targets.isEmpty()) {
            signalingService.sendSignal(selectedTargetUser, type, payload);
        } else {
            for (String peer : targets) {
                signalingService.sendSignal(peer, type, payload);
            }
        }
    }

    private void startLocalCamera() {
        camMuted = false;
        btnToggleCam.setText("📷 Stop Video");
        btnToggleCam.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-background-radius: 6px; -fx-padding: 6px 12px; -fx-font-size: 11px;");
        hostCamStatusLabel.setText("📷 Starting Camera...");
        hostCamStatusLabel.setStyle("-fx-text-fill: #38bdf8; -fx-font-size: 10px;");
        if (hostStreamStatusLabel != null) {
            hostStreamStatusLabel.setText("Initializing PC Camera...");
        }

        boolean hasPeers = peerListView != null && peerListView.getItems().size() > 1;
        webcamService.setStreamingToPeers(isCallActive || hasPeers);

        webcamService.startCamera(
                this::displayLocalCameraFrame,
                base64Frame -> sendToActivePeersOrSelected("VIDEO_FRAME", base64Frame),
                deviceInfo -> {
                    hostCamStatusLabel.setText("📷 " + deviceInfo);
                    hostCamStatusLabel.setStyle("-fx-text-fill: #10b981; -fx-font-size: 10px;");
                    hostAvatarLabel.setText("👑");
                },
                errorMsg -> {
                    camMuted = true;
                    btnToggleCam.setText("📷 Start Video");
                    btnToggleCam.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-background-radius: 6px; -fx-padding: 6px 12px; -fx-font-size: 11px;");
                    hostCamStatusLabel.setText("📷 Camera Unavailable");
                    hostCamStatusLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 10px;");
                    if (hostCameraView != null) {
                        hostCameraView.setVisible(false);
                        hostCameraView.setManaged(false);
                    }
                    if (hostPlaceholderBox != null) {
                        hostPlaceholderBox.setVisible(true);
                        hostPlaceholderBox.setManaged(true);
                    }
                    if (hostStreamStatusLabel != null) {
                        hostStreamStatusLabel.setText(errorMsg);
                    }
                    addSystemMessage("⚠ " + errorMsg);
                }
        );
    }

    private void stopLocalCamera() {
        webcamService.stopCamera();
        btnToggleCam.setText("📷 Start Video");
        btnToggleCam.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-background-radius: 6px; -fx-padding: 6px 12px; -fx-font-size: 11px;");
        hostCamStatusLabel.setText("📷 Video OFF");
        hostCamStatusLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 10px;");
        hostAvatarLabel.setText("👤");
        if (hostStreamStatusLabel != null) {
            hostStreamStatusLabel.setText("Camera Paused");
        }
        if (hostCameraView != null) {
            hostCameraView.setVisible(false);
            hostCameraView.setManaged(false);
            hostCameraView.setImage(null);
        }
        if (hostPlaceholderBox != null) {
            hostPlaceholderBox.setVisible(true);
            hostPlaceholderBox.setManaged(true);
        }
    }

    private void displayLocalCameraFrame(Image frame) {
        if (hostCameraView != null && frame != null && !camMuted) {
            if (hostCameraView.getImage() != frame) {
                hostCameraView.setImage(frame);
            }
            if (!hostCameraView.isVisible()) {
                hostCameraView.setVisible(true);
                hostCameraView.setManaged(true);
            }
            if (hostPlaceholderBox != null && hostPlaceholderBox.isVisible()) {
                hostPlaceholderBox.setVisible(false);
                hostPlaceholderBox.setManaged(false);
            }
        }
    }

    /**
     * Displays an incoming camera frame into the sender's guest tile.
     * If the sender has no tile yet (e.g. they joined without a formal OFFER/ANSWER),
     * a tile is created automatically.
     */
    private void displayRemoteCameraFrame(String sender, Image frame) {
        GuestTile tile = activePeers.get(sender);
        if (tile == null) {
            // Auto-add tile for peers who send video without a prior call handshake
            addPeerToCall(sender);
            tile = activePeers.get(sender);
        }
        if (tile == null || frame == null) return;

        tile.cameraView.setImage(frame);
        if (!tile.cameraView.isVisible()) {
            tile.cameraView.setVisible(true);
            tile.cameraView.setManaged(true);
        }
        if (tile.placeholderBox.isVisible()) {
            tile.placeholderBox.setVisible(false);
            tile.placeholderBox.setManaged(false);
        }
        tile.statusLabel.setText("● Live Video");
    }

    /** Resets a specific peer's camera view to placeholder (camera off). */
    private void resetPeerCameraView(String sender, String statusMessage) {
        GuestTile tile = activePeers.get(sender);
        if (tile == null) return;
        tile.cameraView.setVisible(false);
        tile.cameraView.setManaged(false);
        tile.cameraView.setImage(null);
        tile.placeholderBox.setVisible(true);
        tile.placeholderBox.setManaged(true);
        if (statusMessage != null) tile.statusLabel.setText(statusMessage);
    }

    @FXML
    private void handleEndCall() {
        if (isScreenSharing) handleStopScreenShare();
        if (recordingService.isRecording()) handleStopRecording();
        camMuted = true;
        stopLocalCamera();
        // Notify all active peers cleanly so remaining participants stay connected
        for (String peer : getActivePeerTargets()) {
            signalingService.sendSignal(peer, "CALL_LEAVE", "ENDED");
        }
        setCallState(false, null);
        addSystemMessage("Video call session ended.");
    }

    /**
     * Releases webcam, screen share, and signaling listeners when closing the Live P2P Studio window.
     */
    public void shutdown() {
        try {
            if (isScreenSharing) screenShareService.stopSharing();
            webcamService.stopCamera();
            // Notify all active call peers
            List<String> targets = getActivePeerTargets();
            for (String peer : targets) {
                signalingService.sendSignal(peer, "CALL_LEAVE", "CLOSED");
            }
            if (targets.isEmpty()) {
                signalingService.sendSignal(selectedTargetUser, "VIDEO_CAM_STOP", "CLOSED");
            }
            signalingService.leave();
            if (peerListListener != null) signalingService.removePeerListListener(peerListListener);
            if (signalListener != null) signalingService.removeSignalListener(signalListener);
            if (recordingTimerTimeline != null) recordingTimerTimeline.stop();
            if (audioWaveTimeline != null) audioWaveTimeline.stop();
            if (screenShareBlinkTimeline != null) screenShareBlinkTimeline.stop();
            if (screenShareFpsTimeline != null) screenShareFpsTimeline.stop();
        } catch (Exception ignored) {}
    }

    // =========================================================
    //  CHAT
    // =========================================================

    @FXML
    private void handleSendMessage() {
        String text = messageInputField.getText();
        if (text == null || text.trim().isEmpty()) return;
        text = text.trim();

        signalingService.sendSignal(selectedTargetUser, "MESSAGE", text);
        addMessageBubble("You", text, true);

        if (recordingService.isRecording()) {
            recordingService.logTranscript(currentUser, text);
        }
        messageInputField.clear();
    }

    private void addMessageBubble(String sender, String text, boolean isSelf) {
        HBox box = new HBox(8);
        box.setAlignment(isSelf ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        VBox bubble = new VBox(2);
        bubble.setMaxWidth(360);
        bubble.setStyle(isSelf
                ? "-fx-background-color: #2563eb; -fx-background-radius: 12px 12px 2px 12px; -fx-padding: 8px 12px;"
                : "-fx-background-color: #1e293b; -fx-border-color: #334155; -fx-border-radius: 12px 12px 12px 2px; -fx-background-radius: 12px 12px 12px 2px; -fx-padding: 8px 12px;");

        Label nameLabel = new Label(sender + " • "
                + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        nameLabel.setStyle(isSelf
                ? "-fx-text-fill: #bfdbfe; -fx-font-size: 10px;"
                : "-fx-text-fill: #94a3b8; -fx-font-size: 10px;");

        Label msgLabel = new Label(text);
        msgLabel.setWrapText(true);
        msgLabel.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 13px;");

        bubble.getChildren().addAll(nameLabel, msgLabel);
        box.getChildren().add(bubble);
        messageContainer.getChildren().add(box);
    }

    private void addSystemMessage(String text) {
        Label label = new Label("• " + text);
        label.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-style: italic;");
        HBox box = new HBox(label);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(2, 0, 2, 0));
        messageContainer.getChildren().add(box);
    }

    // =========================================================
    //  AUDIO WAVE ANIMATION
    // =========================================================

    private void startAudioWaveAnimation() {
        audioWaveTimeline = new Timeline(new KeyFrame(Duration.millis(160), e -> {
            if (hostAudioWaveBox != null && !micMuted) {
                for (var node : hostAudioWaveBox.getChildren()) {
                    if (node instanceof Region reg) {
                        reg.setPrefHeight(6 + (Math.random() * 22));
                    }
                }
            }
            // Animate audio waves for all active guest tiles
            if (isCallActive) {
                for (GuestTile tile : activePeers.values()) {
                    for (var node : tile.audioWaveBox.getChildren()) {
                        if (node instanceof Region reg) {
                            reg.setPrefHeight(6 + (Math.random() * 20));
                        }
                    }
                }
            }
        }));
        audioWaveTimeline.setCycleCount(Animation.INDEFINITE);
        audioWaveTimeline.play();
    }

    // =========================================================
    //  HELPERS
    // =========================================================

    private String formatDuration(long sec) {
        long m = sec / 60;
        long s = sec % 60;
        return String.format("%02d:%02d", m, s);
    }
}
