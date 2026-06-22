package com.localbridge.hl7gen.engine;

import com.localbridge.hl7gen.sender.MLLPSender;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Schedules HL7 messages for transmission at specific times based on their timestamps.
 * Handles real-time message spacing by calculating delays from current time.
 */
public class MessageScheduler {

    private final ScheduledExecutorService scheduler;
    private final MLLPSender mllpSender;
    private final Consumer<String> successCallback;
    private final Consumer<Exception> errorCallback;

    public MessageScheduler(ScheduledExecutorService scheduler,
                           MLLPSender mllpSender,
                           Consumer<String> successCallback,
                           Consumer<Exception> errorCallback) {
        this.scheduler = scheduler;
        this.mllpSender = mllpSender;
        this.successCallback = successCallback;
        this.errorCallback = errorCallback;
    }

    /**
     * Schedule a single message for transmission.
     * Calculates delay from now to target timestamp and schedules accordingly.
     *
     * @param message HL7 message content
     * @param targetTimestamp When the message should be sent
     * @param timeOffset Offset to apply to target timestamp (to shift historical times to present)
     */
    public void scheduleMessage(String message, LocalDateTime targetTimestamp, Duration timeOffset) {
        // Apply time offset to shift timestamp to present/future
        LocalDateTime adjustedTimestamp = targetTimestamp.plus(timeOffset);

        // Calculate delay from now
        Duration delay = Duration.between(LocalDateTime.now(), adjustedTimestamp);

        // If timestamp is in the past, send immediately
        if (delay.isNegative() || delay.isZero()) {
            delay = Duration.ofMillis(10); // Small delay to avoid overwhelming scheduler
        }

        // Schedule the message send
        scheduler.schedule(
            () -> sendMessage(message),
            delay.toMillis(),
            TimeUnit.MILLISECONDS
        );
    }

    /**
     * Execute the actual message transmission.
     * Called by scheduler at the appropriate time.
     */
    private void sendMessage(String message) {
        try {
            String ack = mllpSender.sendMessage(message);
            if (successCallback != null) {
                successCallback.accept(ack);
            }
        } catch (IOException e) {
            if (errorCallback != null) {
                errorCallback.accept(e);
            }
        }
    }

    /**
     * Calculate the time offset needed to shift scenario timestamps to present.
     * This allows historical date ranges to be played back in real-time.
     *
     * @param scenarioStartTime The first event timestamp in the scenario
     * @return Duration offset to add to all timestamps
     */
    public static Duration calculateTimeOffset(LocalDateTime scenarioStartTime) {
        LocalDateTime now = LocalDateTime.now();
        return Duration.between(scenarioStartTime, now);
    }
}
