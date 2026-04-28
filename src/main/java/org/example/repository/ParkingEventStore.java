package org.example.repository;

import org.example.model.ParkingEvent;
import org.example.model.ParkingEvent.EventStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class ParkingEventStore {

    private final Map<String, ParkingEvent> events = new ConcurrentHashMap<>();

    public void save(ParkingEvent event) {
        events.put(event.getId(), event);
    }

    public Optional<ParkingEvent> findById(String id) {
        return Optional.ofNullable(events.get(id));
    }

    public List<ParkingEvent> findByStatus(EventStatus status) {
        return events.values().stream()
                .filter(e -> e.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<ParkingEvent> findByStatusAndRetryable(EventStatus status, int maxRetries) {
        return events.values().stream()
                .filter(e -> e.getStatus() == status)
                .filter(e -> e.getRetryCount() < maxRetries)
                .collect(Collectors.toList());
    }

    public List<ParkingEvent> findByStatusAndTimestampBefore(EventStatus status, LocalDateTime timestamp) {
        return events.values().stream()
                .filter(e -> e.getStatus() == status)
                .filter(e -> e.getTimestamp().isBefore(timestamp))
                .collect(Collectors.toList());
    }

    public List<ParkingEvent> findByRetryCountGreaterThan(int retryCount) {
        return events.values().stream()
                .filter(e -> e.getRetryCount() > retryCount)
                .collect(Collectors.toList());
    }

    public void delete(ParkingEvent event) {
        events.remove(event.getId());
    }

    public void deleteAll(List<ParkingEvent> eventsToDelete) {
        eventsToDelete.forEach(e -> events.remove(e.getId()));
    }

    public List<ParkingEvent> findAll() {
        return new ArrayList<>(events.values());
    }
}