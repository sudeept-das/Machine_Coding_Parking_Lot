package org.example.enums;

public enum TicketStatus {
    ACTIVE,    // Vehicle is currently parked
    PAID,      // Fee has been paid, vehicle can exit
    CLOSED,    // Vehicle has exited
    LOST       // Ticket was reported lost
}
