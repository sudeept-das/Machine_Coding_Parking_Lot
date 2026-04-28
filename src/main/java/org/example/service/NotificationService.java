package org.example.service;

import org.example.model.ParkingEvent;
import org.example.observer.ParkingEventObserver;
import org.example.repository.ParkingEventStore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NotificationService {

    private final List<ParkingEventObserver> observers = new CopyOnWriteArrayList<>();
    private final ExecutorService notificationExecutor = Executors.newFixedThreadPool(10);

    public void registerObserver(ParkingEventObserver observer) {
        observers.add(observer);
        System.out.println("[NOTIFY] Registered observer: " + observer.getClass().getSimpleName());
    }

    public void notify(ParkingEvent event) throws Exception {
        List<Exception> failures = new ArrayList<>();

        for (ParkingEventObserver observer : observers) {
            try {
                switch (event.getEventType()) {
                    case VEHICLE_PARKED:
                        observer.onVehicleParked(event.getTicket());
                        break;
                    case VEHICLE_EXITED:
                        observer.onVehicleExited(event.getTicket());
                        break;
                    case PAYMENT_PROCESSED:
                        observer.onPaymentProcessed(event.getTicket());
                        break;
                    case LOT_FULL:
                        observer.onLotFull(event.getVehicleType());
                        break;
                    default:
                        System.out.println("Unhandled event type: " + event.getEventType());
                }
            } catch (Exception e) {
                System.err.println("Observer " + observer.getClass().getSimpleName() +
                        " failed: " + e.getMessage());
                failures.add(e);
            }
        }

        if (!failures.isEmpty()) {
            throw new Exception("One or more observers failed: " + failures.size());
        }
    }

    /**
     * Persists a {@link ParkingEvent} as {@code PENDING_NOTIFICATION}, then delivers it on a
     * worker thread. On success the event is marked {@code NOTIFIED}; on failure
     * {@code NOTIFICATION_FAILED} with retry scheduling via {@link ParkingEvent#incrementRetryCount()}.
     */
    public void notifyAsync(ParkingEvent event, ParkingEventStore eventStore) {
        eventStore.save(event);
        notificationExecutor.submit(() -> {
            try {
                notify(event);
                event.markAsNotified();
            } catch (Exception e) {
                event.markAsFailed();
                event.incrementRetryCount();
            }
            eventStore.save(event);
        });
    }

    public List<ParkingEventObserver> getObservers() {
        return new ArrayList<>(observers);
    }

    public void shutdown() {
        notificationExecutor.shutdown();
    }
}
