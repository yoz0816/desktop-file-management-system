package com.filemanagement.service;

import com.filemanagement.webrtc.WebRtcSignalingService;
import javafx.application.Platform;
import javafx.scene.image.Image;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Screen sharing service using java.awt.Robot to capture the desktop screen,
 * compress each frame as JPEG, Base64-encode it, and transmit via the existing
 * WebRTC WebSocket signaling channel (signal type: SCREEN_FRAME).
 *
 * On the receiver side, incoming Base64 JPEG frames are decoded back to
 * javafx.scene.image.Image and displayed live in an ImageView.
 *
 * FPS is intentionally capped at 5 fps (200ms interval) to stay within
 * WebSocket payload limits without requiring a separate media server.
 */
public class ScreenShareService {

    private static ScreenShareService instance;

    // --- Configuration ---
    /** Screen capture frame rate (frames per second). */
    private static final int CAPTURE_FPS = 5;
    private static final long CAPTURE_INTERVAL_MS = 1000L / CAPTURE_FPS;

    /** JPEG quality (0–100). Lower = smaller payload. */
    private static final float JPEG_QUALITY = 0.45f;

    /** Scale down factor to reduce data size (0.5 = 50% of screen size). */
    private static final double SCALE = 0.50;

    // --- State ---
    private volatile boolean sharing = false;
    private String targetPeer = null;   // null = broadcast to all

    private ScheduledExecutorService captureExecutor;
    private ScheduledFuture<?> captureTask;

    // Listeners for the receiver to get decoded JavaFX images
    private Consumer<Image> onFrameReceived;

    private final WebRtcSignalingService signalingService =
            WebRtcSignalingService.getInstance();

    // --- Singleton ---
    private ScreenShareService() {}

    public static synchronized ScreenShareService getInstance() {
        if (instance == null) {
            instance = new ScreenShareService();
        }
        return instance;
    }

    // =========================================================
    //  SENDER SIDE
    // =========================================================

    /**
     * Start broadcasting the screen to the given peer (or broadcast if null).
     */
    public synchronized void startSharing(String targetPeer) {
        if (sharing) return;

        if (!GraphicsEnvironment.isHeadless()
                && Toolkit.getDefaultToolkit().getScreenSize() != null) {
            this.sharing = true;
            this.targetPeer = targetPeer;

            captureExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "screen-share-capture");
                t.setDaemon(true);
                return t;
            });

            captureTask = captureExecutor.scheduleAtFixedRate(
                    this::captureAndSendFrame,
                    0,
                    CAPTURE_INTERVAL_MS,
                    TimeUnit.MILLISECONDS
            );

            System.out.println("[ScreenShare] Started sharing to: "
                    + (targetPeer != null ? targetPeer : "broadcast"));
        } else {
            System.err.println("[ScreenShare] Screen capture not supported.");
        }
    }

    /**
     * Stop broadcasting the screen.
     */
    public synchronized void stopSharing() {
        if (!sharing) return;
        sharing = false;

        if (captureTask != null) captureTask.cancel(false);
        if (captureExecutor != null) captureExecutor.shutdownNow();

        // Notify receiver that sharing stopped
        signalingService.sendSignal(targetPeer, "SCREEN_SHARE_STOP", "STOPPED");
        targetPeer = null;

        System.out.println("[ScreenShare] Stopped sharing.");
    }

    public boolean isSharing() {
        return sharing;
    }

    // =========================================================
    //  RECEIVER SIDE
    // =========================================================

    /**
     * Register a callback to receive decoded JavaFX Image frames.
     * Call this on the receiver (student) side.
     */
    public void setOnFrameReceived(Consumer<Image> callback) {
        this.onFrameReceived = callback;
    }

    /**
     * Decode an incoming Base64 JPEG frame string and push it to the UI callback.
     * Called from LiveChatController when a SCREEN_FRAME signal arrives.
     */
    public void decodeAndDeliverFrame(String base64Frame) {
        if (base64Frame == null || base64Frame.isBlank()) return;
        try {
            byte[] jpegBytes = Base64.getDecoder().decode(base64Frame);
            Image fxImage = new Image(new ByteArrayInputStream(jpegBytes));
            if (onFrameReceived != null) {
                Platform.runLater(() -> onFrameReceived.accept(fxImage));
            }
        } catch (Exception e) {
            System.err.println("[ScreenShare] Frame decode error: " + e.getMessage());
        }
    }

    // =========================================================
    //  INTERNAL CAPTURE
    // =========================================================

    private void captureAndSendFrame() {
        if (!sharing) return;
        try {
            // 1. Capture full screen
            Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
            Rectangle screenRect = new Rectangle(screenSize);
            Robot robot = new Robot();
            BufferedImage rawCapture = robot.createScreenCapture(screenRect);

            // 2. Scale down to reduce payload
            int scaledW = (int) (rawCapture.getWidth() * SCALE);
            int scaledH = (int) (rawCapture.getHeight() * SCALE);
            java.awt.Image scaledAwtImg =
                    rawCapture.getScaledInstance(scaledW, scaledH, java.awt.Image.SCALE_FAST);
            BufferedImage scaledImage = new BufferedImage(scaledW, scaledH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = scaledImage.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            g.drawImage(scaledAwtImg, 0, 0, null);
            g.dispose();

            // 3. Compress as JPEG
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            var jpegWriter = ImageIO.getImageWritersByFormatName("jpeg").next();
            var jpegParams = jpegWriter.getDefaultWriteParam();
            jpegParams.setCompressionMode(
                    javax.imageio.ImageWriteParam.MODE_EXPLICIT);
            jpegParams.setCompressionQuality(JPEG_QUALITY);
            jpegWriter.setOutput(ImageIO.createImageOutputStream(baos));
            jpegWriter.write(null,
                    new javax.imageio.IIOImage(scaledImage, null, null),
                    jpegParams);
            jpegWriter.dispose();

            // 4. Base64-encode
            String base64Frame = Base64.getEncoder().encodeToString(baos.toByteArray());

            // 5. Send via existing WebRTC signaling channel
            signalingService.sendSignal(targetPeer, "SCREEN_FRAME", base64Frame);

        } catch (Exception e) {
            System.err.println("[ScreenShare] Capture error: " + e.getMessage());
        }
    }
}
