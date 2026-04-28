package org.example.model;

import org.example.enums.PaymentMethod;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Receipt/record of a completed payment transaction.
 */
public class Payment {

    private final String transactionId;
    private final String ticketNumber;
    private final double amount;
    private final PaymentMethod method;
    private final LocalDateTime paymentTime;
    private final boolean success;
    private final String referenceNumber;

    public Payment(String ticketNumber, double amount, PaymentMethod method, boolean success) {
        this.transactionId   = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.ticketNumber    = ticketNumber;
        this.amount          = amount;
        this.method          = method;
        this.paymentTime     = LocalDateTime.now();
        this.success         = success;
        this.referenceNumber = success ? "REF-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase() : null;
    }

    public String getTransactionId()  { return transactionId; }
    public String getTicketNumber()   { return ticketNumber; }
    public double getAmount()         { return amount; }
    public PaymentMethod getMethod()  { return method; }
    public LocalDateTime getPaymentTime() { return paymentTime; }
    public boolean isSuccess()        { return success; }
    public String getReferenceNumber(){ return referenceNumber; }

    @Override
    public String toString() {
        return String.format("Payment{txn='%s', ticket='%s', amount=%.2f, method=%s, success=%b}",
                transactionId, ticketNumber, amount, method, success);
    }
}
