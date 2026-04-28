package org.example.scheduler;

import org.example.model.ParkingEvent;
import org.example.model.ParkingEvent.EventStatus;
import org.example.repository.ParkingEventStore;
import org.example.service.NotificationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class ParkingEventFallbackScheduler {

    private static final int MAX_RETRIES = 5;

    private final ParkingEventStore eventStore;
    private final NotificationService notificationService;
    private final ScheduledExecutorService scheduler;

    public ParkingEventFallbackScheduler(
            ParkingEventStore eventStore,
            NotificationService notificationService) {
        this.eventStore = eventStore;
        this.notificationService = notificationService;
        this.scheduler = Executors.newScheduledThreadPool(3);
    }

    public void start() {
        // Retry failed notifications every 5 minutes
        scheduler.scheduleAtFixedRate(
                this::retryFailedNotifications,
                0,
                5,
                TimeUnit.MINUTES
        );

        // Reconciliation job every hour - check for stuck pending events
        scheduler.scheduleAtFixedRate(
                this::reconcilePendingNotifications,
                0,
                1,
                TimeUnit.HOURS
        );

        // Dead letter queue processing - runs daily
        scheduler.scheduleAtFixedRate(
                this::moveToDeadLetterQueue,
                0,
                24,
                TimeUnit.HOURS
        );

        // Cleanup old events - runs daily
        scheduler.scheduleAtFixedRate(
                this::cleanupOldEvents,
                1,
                24,
                TimeUnit.HOURS
        );
    }

    private void retryFailedNotifications() {
        System.out.println("[SCHEDULER] Starting retry of failed notifications...");

        List<ParkingEvent> failedEvents = eventStore
                .findByStatusAndRetryable(EventStatus.NOTIFICATION_FAILED, MAX_RETRIES)
                .stream()
                .filter(event -> event.shouldRetry(MAX_RETRIES))
                .collect(Collectors.toList());

        System.out.println("[SCHEDULER] Found " + failedEvents.size() + " events to retry");

        for (ParkingEvent event : failedEvents) {
            try {
                notificationService.notify(event);
                event.markAsNotified();
                System.out.println("[SCHEDULER] Successfully retried: " + event.getId());
            } catch (Exception e) {
                event.incrementRetryCount();
                System.err.println("[SCHEDULER] Retry failed for: " + event.getId());
            }
            eventStore.save(event);
        }
    }

    private void reconcilePendingNotifications() {
        System.out.println("[SCHEDULER] Starting reconciliation of pending notifications...");

        // Find events stuck in PENDING state for more than 30 minutes
        LocalDateTime staleThreshold = LocalDateTime.now().minusMinutes(30);
        List<ParkingEvent> staleEvents = eventStore
                .findByStatusAndTimestampBefore(EventStatus.PENDING_NOTIFICATION, staleThreshold);

        System.out.println("[SCHEDULER] Found " + staleEvents.size() + " stale pending events");

        for (ParkingEvent event : staleEvents) {
            try {
                notificationService.notify(event);
                event.markAsNotified();
                System.out.println("[SCHEDULER] Reconciled pending event: " + event.getId());
            } catch (Exception e) {
                event.markAsFailed();
                event.incrementRetryCount();
                System.err.println("[SCHEDULER] Reconciliation failed for: " + event.getId());
            }
            eventStore.save(event);
        }
    }

    private void moveToDeadLetterQueue() {
        System.out.println("[SCHEDULER] Starting dead letter queue processing...");

        List<ParkingEvent> deadLetterEvents = eventStore
                .findByRetryCountGreaterThan(MAX_RETRIES);

        System.out.println("[SCHEDULER] Found " + deadLetterEvents.size() +
                " events exceeding max retries");

        for (ParkingEvent event : deadLetterEvents) {
            event.markDeadLetter();
            eventStore.save(event);
            System.err.println("[SCHEDULER] Event " + event.getId() +
                    " moved to dead letter queue after " + event.getRetryCount() + " retries");
            System.err.println("[SCHEDULER] Event details: " + event);
        }
    }

    private void cleanupOldEvents() {
        System.out.println("[SCHEDULER] Starting cleanup of old events...");

        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(30);
        List<ParkingEvent> oldEvents = eventStore
                .findByStatusAndTimestampBefore(EventStatus.NOTIFIED, cutoffDate);

        System.out.println("[SCHEDULER] Deleting " + oldEvents.size() +
                " old events before " + cutoffDate);
        eventStore.deleteAll(oldEvents);
    }

    public void shutdown() {
        System.out.println("[SCHEDULER] Shutting down...");
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(60, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
