package com.localbridge.hl7gen.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Tracks real-time statistics for continuous test mode.
 * Thread-safe for concurrent updates from generation and sending threads.
 */
public class ContinuousTestStats {

    private final LocalDateTime startTime;
    private volatile LocalDateTime endTime;
    private volatile int scenariosGenerated;
    private volatile int messagesScheduled;
    private volatile int messagesSent;
    private volatile int messagesFailed;
    private volatile int messagesQueued;
    private final int targetDurationMinutes;

    public ContinuousTestStats(int targetDurationMinutes) {
        this.startTime = LocalDateTime.now();
        this.targetDurationMinutes = targetDurationMinutes;
        this.scenariosGenerated = 0;
        this.messagesScheduled = 0;
        this.messagesSent = 0;
        this.messagesFailed = 0;
        this.messagesQueued = 0;
    }

    // ── Increment methods (thread-safe via volatile) ─────────────────────────

    public synchronized void incrementScenariosGenerated() {
        scenariosGenerated++;
    }

    public synchronized void incrementMessagesScheduled() {
        messagesScheduled++;
        messagesQueued++;
    }

    public synchronized void incrementMessagesSent() {
        messagesSent++;
        messagesQueued--;
    }

    public synchronized void incrementMessagesFailed() {
        messagesFailed++;
        messagesQueued--;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public int getScenariosGenerated() {
        return scenariosGenerated;
    }

    public int getMessagesScheduled() {
        return messagesScheduled;
    }

    public int getMessagesSent() {
        return messagesSent;
    }

    public int getMessagesFailed() {
        return messagesFailed;
    }

    public int getMessagesQueued() {
        return messagesQueued;
    }

    public int getTargetDurationMinutes() {
        return targetDurationMinutes;
    }

    // ── Calculated properties ─────────────────────────────────────────────────

    public Duration getElapsedTime() {
        LocalDateTime end = (endTime != null) ? endTime : LocalDateTime.now();
        return Duration.between(startTime, end);
    }

    public Duration getRemainingTime() {
        long targetSeconds = targetDurationMinutes * 60L;
        long elapsedSeconds = getElapsedTime().getSeconds();
        long remainingSeconds = Math.max(0, targetSeconds - elapsedSeconds);
        return Duration.ofSeconds(remainingSeconds);
    }

    public double getScenariosPerMinute() {
        long elapsedSeconds = getElapsedTime().getSeconds();
        if (elapsedSeconds == 0) return 0.0;
        return (scenariosGenerated * 60.0) / elapsedSeconds;
    }

    public double getMessagesPerMinute() {
        long elapsedSeconds = getElapsedTime().getSeconds();
        if (elapsedSeconds == 0) return 0.0;
        return (messagesSent * 60.0) / elapsedSeconds;
    }

    public boolean isComplete() {
        return getElapsedTime().toMinutes() >= targetDurationMinutes;
    }

    // ── Display helpers ───────────────────────────────────────────────────────

    public String getElapsedTimeFormatted() {
        Duration elapsed = getElapsedTime();
        long hours = elapsed.toHours();
        long minutes = elapsed.toMinutes() % 60;
        long seconds = elapsed.getSeconds() % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    public String getRemainingTimeFormatted() {
        Duration remaining = getRemainingTime();
        long hours = remaining.toHours();
        long minutes = remaining.toMinutes() % 60;
        long seconds = remaining.getSeconds() % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    public String getSummary() {
        return String.format(
            "Scenarios: %d | Messages: %d sent, %d queued, %d failed | Elapsed: %s | Remaining: %s | Rate: %.1f msg/min",
            scenariosGenerated,
            messagesSent,
            messagesQueued,
            messagesFailed,
            getElapsedTimeFormatted(),
            getRemainingTimeFormatted(),
            getMessagesPerMinute()
        );
    }

    @Override
    public String toString() {
        return getSummary();
    }
}
