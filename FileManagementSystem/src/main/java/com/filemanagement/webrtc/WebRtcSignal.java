package com.filemanagement.webrtc;

/**
 * WebRTC signal message representation on the JavaFX client.
 */
public class WebRtcSignal {

    private String sender;
    private String receiver;
    private String type; // OFFER, ANSWER, CANDIDATE, JOIN, LEAVE, MESSAGE, PEER_LIST
    private String payload;
    private long timestamp;

    public WebRtcSignal() {
        this.timestamp = System.currentTimeMillis();
    }

    public WebRtcSignal(String sender, String receiver, String type, String payload) {
        this.sender = sender;
        this.receiver = receiver;
        this.type = type;
        this.payload = payload;
        this.timestamp = System.currentTimeMillis();
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getReceiver() {
        return receiver;
    }

    public void setReceiver(String receiver) {
        this.receiver = receiver;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
