package com.filemanagement.service;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.videoinput.videoInput;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Captures live video frames from the PC's physical webcam via Windows DirectShow (JavaCV videoInput),
 * renders smooth local preview frames in JavaFX, and optionally encodes scaled JPEG frames for P2P
 * WebSocket streaming to remote peers.
 */
public class WebcamService {

    private static WebcamService instance;

    private static final int TARGET_WIDTH = 640;
    private static final int TARGET_HEIGHT = 480;
    private static final int STREAM_WIDTH = 320;
    private static final int STREAM_HEIGHT = 240;
    private static final float STREAM_JPEG_QUALITY = 0.50f;
    private static final long CAPTURE_INTERVAL_MS = 66;   // ~15 fps local preview
    private static final long STREAM_INTERVAL_MS = 135;   // ~7.5 fps network stream

    private volatile boolean running = false;
    private volatile boolean streamingToPeers = false;
    private Thread captureThread;
    private int activeDeviceId = -1;
    private String activeDeviceName = "PC Camera";

    private WebcamService() {}

    public static synchronized WebcamService getInstance() {
        if (instance == null) {
            instance = new WebcamService();
        }
        return instance;
    }

    public List<String> getAvailableCameras() {
        List<String> names = new ArrayList<>();
        try {
            videoInput.setVerbose(false);
            videoInput.setComMultiThreaded(true);
            int count = videoInput.listDevices(true);
            for (int i = 0; i < count; i++) {
                BytePointer bp = videoInput.getDeviceName(i);
                names.add(bp != null ? bp.getString() : "Camera #" + i);
            }
        } catch (Throwable t) {
            System.err.println("[Webcam] Error enumerating cameras: " + t.getMessage());
        }
        return names;
    }

    public synchronized void startCamera(Consumer<Image> onLocalFrame,
                                         Consumer<String> onBase64Frame,
                                         Consumer<String> onDeviceReady,
                                         Consumer<String> onError) {
        if (running) {
            return;
        }
        running = true;

        captureThread = new Thread(() -> runCaptureLoop(onLocalFrame, onBase64Frame, onDeviceReady, onError),
                "pc-webcam-capture");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    public synchronized void stopCamera() {
        running = false;
        if (captureThread != null && captureThread != Thread.currentThread()) {
            try {
                captureThread.join(1200);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            captureThread = null;
        }
    }

    public boolean isRunning() {
        return running;
    }

    public void setStreamingToPeers(boolean enabled) {
        this.streamingToPeers = enabled;
    }

    public String getActiveDeviceName() {
        return activeDeviceName;
    }

    /**
     * Decode an incoming Base64 JPEG frame from a remote peer into a JavaFX Image.
     */
    public Image decodeFrame(String base64Frame) {
        if (base64Frame == null || base64Frame.isBlank()) return null;
        try {
            byte[] jpegBytes = Base64.getDecoder().decode(base64Frame);
            return new Image(new ByteArrayInputStream(jpegBytes));
        } catch (Exception e) {
            return null;
        }
    }

    private void runCaptureLoop(Consumer<Image> onLocalFrame,
                                Consumer<String> onBase64Frame,
                                Consumer<String> onDeviceReady,
                                Consumer<String> onError) {
        videoInput vi = null;
        int deviceId = -1;
        try {
            videoInput.setVerbose(false);
            videoInput.setComMultiThreaded(true);

            int count = videoInput.listDevices(true);
            if (count <= 0) {
                running = false;
                if (onError != null) {
                    Platform.runLater(() -> onError.accept("No PC camera found. Connect a webcam and try again."));
                }
                return;
            }

            vi = new videoInput();
            boolean setupOk = false;
            for (int i = 0; i < count; i++) {
                vi.setIdealFramerate(i, 20);
                if (vi.setupDevice(i, TARGET_WIDTH, TARGET_HEIGHT) || vi.setupDevice(i)) {
                    deviceId = i;
                    setupOk = true;
                    break;
                }
            }

            if (!setupOk || deviceId < 0) {
                running = false;
                if (onError != null) {
                    Platform.runLater(() -> onError.accept("Could not open PC camera (it may be in use by another app)."));
                }
                return;
            }

            activeDeviceId = deviceId;
            BytePointer bp = videoInput.getDeviceName(deviceId);
            String devName = (bp != null && !bp.getString().isBlank()) ? bp.getString() : "PC Camera";
            int width = vi.getWidth(deviceId);
            int height = vi.getHeight(deviceId);
            if (width <= 0 || height <= 0) {
                running = false;
                if (onError != null) {
                    Platform.runLater(() -> onError.accept("Camera returned invalid video dimensions."));
                }
                return;
            }
            activeDeviceName = devName + " (" + width + "x" + height + ")";

            if (onDeviceReady != null) {
                final String info = activeDeviceName;
                Platform.runLater(() -> onDeviceReady.accept(info));
            }

            byte[] captureRgb = new byte[width * height * 3];
            byte[] uiRgbCopy = new byte[width * height * 3];
            WritableImage fxImage = new WritableImage(width, height);
            PixelWriter pixelWriter = fxImage.getPixelWriter();
            AtomicBoolean uiPending = new AtomicBoolean(false);
            boolean firstFrameDelivered = false;

            BufferedImage fullRgbImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            int[] intPixels = new int[width * height];
            long lastStreamMs = 0;

            while (running) {
                long loopStart = System.currentTimeMillis();

                boolean gotFrame = false;
                if (vi.isFrameNew(deviceId) || !firstFrameDelivered) {
                    // flipRedAndBlue=true (BGR -> RGB), flipImage=true (flip bottom-up DirectShow frame upright)
                    gotFrame = vi.getPixels(deviceId, captureRgb, true, true);
                }

                if (gotFrame) {
                    firstFrameDelivered = true;

                    if (onLocalFrame != null && uiPending.compareAndSet(false, true)) {
                        System.arraycopy(captureRgb, 0, uiRgbCopy, 0, captureRgb.length);
                        Platform.runLater(() -> {
                            try {
                                pixelWriter.setPixels(0, 0, width, height,
                                        PixelFormat.getByteRgbInstance(), uiRgbCopy, 0, width * 3);
                                onLocalFrame.accept(fxImage);
                            } finally {
                                uiPending.set(false);
                            }
                        });
                    }

                    long now = System.currentTimeMillis();
                    if (streamingToPeers && onBase64Frame != null && (now - lastStreamMs >= STREAM_INTERVAL_MS)) {
                        lastStreamMs = now;
                        String encoded = encodeFrameAsJpegBase64(captureRgb, width, height, fullRgbImage, intPixels);
                        if (encoded != null) {
                            onBase64Frame.accept(encoded);
                        }
                    }
                }

                long elapsed = System.currentTimeMillis() - loopStart;
                long sleepMs = Math.max(5, CAPTURE_INTERVAL_MS - elapsed);
                Thread.sleep(sleepMs);
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            System.err.println("[Webcam] Capture error: " + t.getMessage());
            t.printStackTrace();
            if (onError != null) {
                String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                Platform.runLater(() -> onError.accept("Camera error: " + msg));
            }
        } finally {
            running = false;
            if (vi != null && deviceId >= 0) {
                try {
                    vi.stopDevice(deviceId);
                } catch (Throwable ignored) {}
            }
            activeDeviceId = -1;
        }
    }

    private String encodeFrameAsJpegBase64(byte[] rgbBytes, int width, int height,
                                           BufferedImage fullImg, int[] intPixels) {
        try {
            for (int i = 0, p = 0; i < intPixels.length; i++, p += 3) {
                int r = rgbBytes[p] & 0xFF;
                int g = rgbBytes[p + 1] & 0xFF;
                int b = rgbBytes[p + 2] & 0xFF;
                intPixels[i] = (r << 16) | (g << 8) | b;
            }
            fullImg.setRGB(0, 0, width, height, intPixels, 0, width);

            BufferedImage scaled = new BufferedImage(STREAM_WIDTH, STREAM_HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = scaled.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.drawImage(fullImg, 0, 0, STREAM_WIDTH, STREAM_HEIGHT, null);
            g2d.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(STREAM_JPEG_QUALITY);
            try (var ios = ImageIO.createImageOutputStream(baos)) {
                writer.setOutput(ios);
                writer.write(null, new IIOImage(scaled, null, null), param);
            } finally {
                writer.dispose();
            }
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }
}
