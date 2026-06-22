package com.localbridge.hl7gen.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * A single event in a patient workflow scenario.
 * Carries message type, event code, timestamp, and contextual metadata.
 */
public class TimelineEvent {
    private static final DateTimeFormatter HL7_FMT =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DISPLAY_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String        eventName;
    private final String        messageType;
    private final String        eventCode;
    private final LocalDateTime timestamp;
    private final Map<String, Object> metadata;

    public TimelineEvent(String eventName, String messageType, String eventCode,
                         LocalDateTime timestamp) {
        this.eventName   = eventName;
        this.messageType = messageType;
        this.eventCode   = eventCode;
        this.timestamp   = timestamp;
        this.metadata    = new HashMap<>();
    }

    public TimelineEvent withMeta(String key, Object value) {
        metadata.put(key, value);
        return this;
    }

    public String hl7Timestamp() {
        return timestamp.format(HL7_FMT);
    }

    public String displayTimestamp() {
        return timestamp.format(DISPLAY_FMT);
    }

    public String label() {
        return messageType + "^" + eventCode + " — " + eventName;
    }

    @SuppressWarnings("unchecked")
    public <T> T getMeta(String key, T defaultValue) {
        Object v = metadata.get(key);
        return v != null ? (T) v : defaultValue;
    }

    // Getters
    public String        getEventName()   { return eventName; }
    public String        getMessageType() { return messageType; }
    public String        getEventCode()   { return eventCode; }
    public LocalDateTime getTimestamp()   { return timestamp; }
    public Map<String, Object> getMetadata() { return metadata; }
}
