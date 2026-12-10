package org.engin;

import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.scene.robot.Robot;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class JigglerEngine {
    private static final Logger logger = Logger.getLogger(JigglerEngine.class.getName());
    private static final String STATUS_RUNNING = "Status: Running";
    private static final String STATUS_STOPPED = "Status: Stopped";
    private final Random random = new Random();
    private volatile boolean running = false;
    private final AtomicBoolean stopHandled = new AtomicBoolean(false);
    private volatile Thread worker;

    private int idleTimeMinutes;
    private int moveIntervalSeconds;
    private JigglerMode mode;
    private int durationHours;
    private LocalTime startTime;
    private LocalTime endTime;

    private Consumer<String> statusUpdate;
    private Consumer<String> logUpdate;
    private Runnable onStop;

    private Robot robot;

    public void setConfig(int idleTimeMinutes, int moveIntervalSeconds, JigglerMode mode,
                          int durationHours, LocalTime startTime, LocalTime endTime) {
        this.idleTimeMinutes = idleTimeMinutes;
        this.moveIntervalSeconds = moveIntervalSeconds;
        this.mode = mode;
        this.durationHours = durationHours;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public void setCallbacks(Consumer<String> statusUpdate, Consumer<String> logUpdate, Runnable onStop) {
        this.statusUpdate = statusUpdate;
        this.logUpdate = logUpdate;
        this.onStop = onStop;
    }

    public boolean isRunning() {
        return running;
    }

    public void start() {
        if (running) {
            return;
        }
        stopHandled.set(false);
        running = true;

        log("Mouse Jiggler started.");
        updateStatus(STATUS_RUNNING);

        worker = Thread.ofVirtual().start(this::runLoop);
    }

    public void stop() {
        if (!running || !stopHandled.compareAndSet(false, true)) return;
        running = false;

        Thread t = worker;
        if (t != null && t != Thread.currentThread()) {
            t.interrupt();
        }
        worker = null;

        updateStatus(STATUS_STOPPED);
        log("Mouse Jiggler stopped.");
        if (onStop != null) {
            Platform.runLater(onStop);
        }
    }

    private void runLoop() {
        try {
            long startTimeMillis = System.currentTimeMillis();
            long durationMillis = durationHours * 3600L * 1000L;

            while (running) {
                if (mode == JigglerMode.FOR_DURATION && durationReached(startTimeMillis, durationMillis)) {
                    log("Duration reached.");
                    break;
                }
                if (mode == JigglerMode.BETWEEN_HOURS && !withinScheduledHours()) {
                    waitOutsideScheduledHours();
                    if (!running) {
                        break;
                    }
                    updateStatus(STATUS_RUNNING);
                    continue;
                }
                jiggleOnce();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (running) {
                logger.log(Level.SEVERE, "Jiggler thread interrupted", e);
            }
        } finally {
            stop();
        }
    }

    private boolean durationReached(long startTimeMillis, long durationMillis) {
        return System.currentTimeMillis() - startTimeMillis >= durationMillis;
    }

    private void waitOutsideScheduledHours() throws InterruptedException {
        updateStatus("Status: Waiting");
        log("Outside scheduled hours. Waiting...");
        while (running && !withinScheduledHours()) {
            Thread.sleep(30_000L);
        }
    }

    private void jiggleOnce() throws InterruptedException {
        Point2D currentPos = getMousePosition();
        sleepRandom(moveIntervalSeconds * 1000L);
        Point2D newPos = getMousePosition();

        if (currentPos == null || newPos == null) {
            return;
        }

        if (!currentPos.equals(newPos)) {
            updateStatus("Status: Paused");
            log("Mouse movement detected. Pausing for " + idleTimeMinutes + " minutes...");
            Thread.sleep(idleTimeMinutes * 60L * 1000L);
            updateStatus(STATUS_RUNNING);
            return;
        }

        jiggleFrom(currentPos);
    }

    private void jiggleFrom(Point2D currentPos) {
        // 1-5 px total displacement, random direction
        int dx;
        int dy;
        do {
            dx = random.nextInt(11) - 5;
            dy = random.nextInt(11) - 5;
        } while ((dx == 0 && dy == 0) || dx * dx + dy * dy > 25);

        mouseMove(currentPos.getX() + dx, currentPos.getY() + dy);
        log("Mouse moved at " + LocalTime.now(ZoneId.systemDefault()).withNano(0));
    }

    private boolean withinScheduledHours() {
        LocalTime now = LocalTime.now(ZoneId.systemDefault());
        return !now.isBefore(startTime) && !now.isAfter(endTime);
    }

    private void sleepRandom(long baseMillis) throws InterruptedException {
        long jitter = (long) (baseMillis * 0.2);
        long delay = baseMillis - jitter + (long) (random.nextDouble() * 2 * jitter);
        Thread.sleep(Math.max(0, delay));
    }

    private Robot robot() {
        if (robot == null) {
            robot = new Robot();
        }
        return robot;
    }

    private Point2D getMousePosition() {
        CompletableFuture<Point2D> future = new CompletableFuture<>();
        Platform.runLater(() -> future.complete(robot().getMousePosition()));
        try {
            return future.get(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            logger.log(Level.SEVERE, "Error getting mouse position", e);
            return null;
        } catch (ExecutionException | TimeoutException e) {
            future.cancel(true);
            logger.log(Level.WARNING, "Error getting mouse position", e);
            return null;
        }
    }

    private void mouseMove(double x, double y) {
        Platform.runLater(() -> robot().mouseMove(x, y));
    }

    private void log(String message) {
        if (logUpdate != null) {
            Platform.runLater(() -> logUpdate.accept(message));
        }
    }

    private void updateStatus(String status) {
        if (statusUpdate != null) {
            Platform.runLater(() -> statusUpdate.accept(status));
        }
    }
}
