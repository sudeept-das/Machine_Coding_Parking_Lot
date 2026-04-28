package org.example.repository;

import org.example.model.Payment;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory store for payment transactions.
 */
public class PaymentRepository {

    private final Map<String, Payment> paymentStore = new ConcurrentHashMap<>();

    /** Secondary index: ticketNumber → list of transaction IDs */
    private final Map<String, List<String>> ticketPaymentIndex = new ConcurrentHashMap<>();

    public void save(Payment payment) {
        paymentStore.put(payment.getTransactionId(), payment);
        ticketPaymentIndex
                .computeIfAbsent(payment.getTicketNumber(),
                        k -> Collections.synchronizedList(new ArrayList<>()))
                .add(payment.getTransactionId());
    }

    public Optional<Payment> findByTransactionId(String txnId) {
        return Optional.ofNullable(paymentStore.get(txnId));
    }

    public List<Payment> findByTicketNumber(String ticketNumber) {
        List<String> txnIds = ticketPaymentIndex.getOrDefault(ticketNumber, Collections.emptyList());
        return txnIds.stream()
                .map(paymentStore::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public double totalRevenue() {
        return paymentStore.values().stream()
                .filter(Payment::isSuccess)
                .mapToDouble(Payment::getAmount)
                .sum();
    }

    public List<Payment> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(paymentStore.values()));
    }
}