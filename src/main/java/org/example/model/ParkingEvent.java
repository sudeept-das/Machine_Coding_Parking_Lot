package org.example.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Internal model to track notification delivery status.
 * Not exposed to observers - used only for retry/fallback mechanism.
 */
public class ParkingEvent {

    public enum EventType {
        VEHICLE_PARKED,
        VEHICLE_EXITED,
        PAYMENT_PROCESSED,
        LOT_FULL
    }

    public enum EventStatus {
        PENDING_NOTIFICATION,
        NOTIFIED,
        NOTIFICATION_FAILED,
        DEAD_LETTER
    }

    private final String id;
    private final EventType eventType;
    private final Ticket ticket;
    private final String vehicleType; // For LOT_FULL events
    private final LocalDateTime timestamp;

    private EventStatus status;
    private int retryCount;
    private LocalDateTime lastRetryAt;
    private LocalDateTime nextRetryAt;

    // Constructor for ticket-based events
    public ParkingEvent(EventType eventType, Ticket ticket) {
        this.id = generateId();
        this.eventType = eventType;
        this.ticket = ticket;
        this.vehicleType = null;
        this.timestamp = LocalDateTime.now();
        this.status = EventStatus.PENDING_NOTIFICATION;
        this.retryCount = 0;
    }

    // Constructor for LOT_FULL events
    public ParkingEvent(String vehicleType) {
        this.id = generateId();
        this.eventType = EventType.LOT_FULL;
        this.ticket = null;
        this.vehicleType = vehicleType;
        this.timestamp = LocalDateTime.now();
        this.status = EventStatus.PENDING_NOTIFICATION;
        this.retryCount = 0;
    }

    private String generateId() {
        return "EVT-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000);
    }

    // Getters
    public String getId() { return id; }
    public EventType getEventType() { return eventType; }
    public Ticket getTicket() { return ticket; }
    public String getVehicleType() { return vehicleType; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public EventStatus getStatus() { return status; }
    public int getRetryCount() { return retryCount; }
    public LocalDateTime getLastRetryAt() { return lastRetryAt; }
    public LocalDateTime getNextRetryAt() { return nextRetryAt; }

    // Business Methods
    public void incrementRetryCount() {
        this.retryCount++;
        this.lastRetryAt = LocalDateTime.now();
        // Exponential backoff: 2^retryCount minutes
        this.nextRetryAt = LocalDateTime.now().plusMinutes((long) Math.pow(2, retryCount));
    }

    public boolean shouldRetry(int maxRetries) {
        return retryCount < maxRetries &&
                nextRetryAt != null &&
                LocalDateTime.now().isAfter(nextRetryAt);
    }

    public void markAsNotified() {
        this.status = EventStatus.NOTIFIED;
    }

    public void markAsFailed() {
        this.status = EventStatus.NOTIFICATION_FAILED;
    }

    public void markDeadLetter() {
        this.status = EventStatus.DEAD_LETTER;
    }

    public boolean isNotified() {
        return status == EventStatus.NOTIFIED;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ParkingEvent)) return false;
        ParkingEvent that = (ParkingEvent) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("ParkingEvent{id='%s', type=%s, status=%s, retries=%d}",
                id, eventType, status, retryCount);
    }
}