package com.localbridge.hl7gen.engine;

import com.localbridge.hl7gen.model.*;
import com.localbridge.hl7gen.sender.MLLPSender;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Random;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Orchestrates continuous test mode: generates scenarios continuously and sends
 * messages in real-time based on their timestamps.
 */
public class ContinuousTestRunner {

    private final TestRunConfig config;
    private final MLLPSender mllpSender;
    private final ContinuousTestStats stats;
    private final TestRun testRun;
    private final Random rng;

    private ScheduledExecutorService scheduler;
    private ExecutorService generationExecutor;
    private volatile boolean running;
    private volatile boolean paused;

    private Consumer<ScenarioResult> scenarioCallback;
    private Consumer<ContinuousTestStats> statsCallback;
    private Consumer<String> statusCallback;

    public ContinuousTestRunner(TestRunConfig config, MLLPSender mllpSender) {
        this.config = config;
        this.mllpSender = mllpSender;
        this.stats = new ContinuousTestStats(config.getContinuousTargetDurationMinutes());
        this.testRun = new TestRun(config);
        this.rng = config.getSeed() != null ? new Random(config.getSeed()) : new Random();
        this.running = false;
        this.paused = false;
    }

    /**
     * Set callbacks for real-time updates
     */
    public void setCallbacks(Consumer<ScenarioResult> scenarioCallback,
                            Consumer<ContinuousTestStats> statsCallback,
                            Consumer<String> statusCallback) {
        this.scenarioCallback = scenarioCallback;
        this.statsCallback = statsCallback;
        this.statusCallback = statusCallback;
    }

    /**
     * Start continuous test mode
     */
    public void start() {
        if (running) {
            throw new IllegalStateException("Continuous test mode is already running");
        }

        running = true;
        paused = false;

        // Create thread pools
        scheduler = Executors.newScheduledThreadPool(4);
        generationExecutor = Executors.newSingleThreadExecutor();

        // Start generation loop in background
        generationExecutor.submit(this::generationLoop);

        // Start stats update timer
        scheduler.scheduleAtFixedRate(
            this::updateStats,
            0,
            1,
            TimeUnit.SECONDS
        );

        updateStatus("Continuous test mode started");
    }

    /**
     * Stop continuous test mode gracefully
     */
    public void stop() {
        if (!running) {
            return;
        }

        running = false;
        updateStatus("Stopping continuous test mode...");

        // Shutdown generation executor immediately
        if (generationExecutor != null) {
            generationExecutor.shutdown();
            try {
                generationExecutor.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                generationExecutor.shutdownNow();
            }
        }

        // Allow scheduled messages to complete (with timeout)
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(30, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
        }

        stats.setEndTime(LocalDateTime.now());
        updateStats();
        updateStatus("Continuous test mode stopped - " + stats.getSummary());
    }

    /**
     * Pause generation (messages already scheduled will still be sent)
     */
    public void pause() {
        paused = true;
        updateStatus("Continuous test mode paused");
    }

    /**
     * Resume generation
     */
    public void resume() {
        paused = false;
        updateStatus("Continuous test mode resumed");
    }

    /**
     * Main generation loop - runs continuously until stopped or duration reached
     */
    private void generationLoop() {
        int scenarioIndex = 0;

        while (running && !stats.isComplete()) {
            // Pause support
            while (paused && running) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    return;
                }
            }

            if (!running) break;

            try {
                // Generate next scenario
                LocalDateTime baseTime = calculateNextBaseTime(scenarioIndex);
                ScenarioResult scenario = testRun.generateSingleScenario(scenarioIndex, baseTime);

                // Schedule all messages in this scenario
                scheduleScenarioMessages(scenario);

                // Update stats
                stats.incrementScenariosGenerated();

                // Notify UI
                if (scenarioCallback != null) {
                    scenarioCallback.accept(scenario);
                }

                scenarioIndex++;

                // Small delay between scenario generations to avoid overwhelming the system
                Thread.sleep(100);

            } catch (Exception e) {
                updateStatus("Error generating scenario: " + e.getMessage());
                e.printStackTrace();
            }
        }

        // Generation complete
        if (stats.isComplete()) {
            updateStatus("Target duration reached - generation complete");
        }
    }

    /**
     * Calculate base time for next scenario using configured date range
     */
    private LocalDateTime calculateNextBaseTime(int scenarioIndex) {
        LocalDateTime start = config.getStartDate();
        LocalDateTime end = config.getEndDate();
        long totalSeconds = ChronoUnit.SECONDS.between(start, end);

        // Estimate total scenarios we'll generate (rough approximation)
        int estimatedTotal = config.getContinuousTargetDurationMinutes() * 10; // Assume ~10 scenarios/minute

        // Distribute evenly across range with randomization
        long offset = (totalSeconds * scenarioIndex / estimatedTotal);
        offset += (long)(rng.nextGaussian() * 1800); // ±30 min variation
        offset = Math.max(0, Math.min(totalSeconds, offset));

        return start.plusSeconds(offset);
    }

    /**
     * Schedule all messages in a scenario for real-time transmission
     */
    private void scheduleScenarioMessages(ScenarioResult scenario) {
        if (scenario.getMessages().isEmpty() || scenario.getTimeline().isEmpty()) {
            return;
        }

        // Calculate time offset to shift scenario to present
        LocalDateTime scenarioStart = scenario.getTimeline().get(0).getTimestamp();
        Duration timeOffset = MessageScheduler.calculateTimeOffset(scenarioStart);

        // Create message scheduler
        MessageScheduler messageScheduler = new MessageScheduler(
            scheduler,
            mllpSender,
            ack -> stats.incrementMessagesSent(), // Success callback
            error -> stats.incrementMessagesFailed() // Error callback
        );

        // Schedule each message
        for (int i = 0; i < scenario.getMessages().size(); i++) {
            String message = scenario.getMessages().get(i);
            LocalDateTime timestamp = scenario.getTimeline().get(i).getTimestamp();

            messageScheduler.scheduleMessage(message, timestamp, timeOffset);
            stats.incrementMessagesScheduled();
        }
    }

    /**
     * Update statistics (called periodically by scheduler)
     */
    private void updateStats() {
        if (statsCallback != null) {
            statsCallback.accept(stats);
        }
    }

    /**
     * Update status message
     */
    private void updateStatus(String message) {
        if (statusCallback != null) {
            statusCallback.accept(message);
        }
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public ContinuousTestStats getStats() {
        return stats;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return paused;
    }

    public ProviderPool getProviderPool() {
        return testRun.providerPool;
    }
}
