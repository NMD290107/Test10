package com.example.auctionmanagementsystem.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


public class BidTransaction {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final User user;
    private final double amount;
    private final LocalDateTime time;

    /**
     * Creates a bid transaction timestamped to the current moment.
     *
     * @param user   the user who placed the bid
     * @param amount the bid amount
     */
    public BidTransaction(User user, double amount) {
        this.user = user;
        this.amount = amount;
        this.time = LocalDateTime.now();
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    /** Returns the user who placed this bid. */
    public User getUser() {
        return user;
    }

    /** Returns the bid amount. */
    public double getAmount() {
        return amount;
    }

    /** Returns the timestamp of this bid. */
    public LocalDateTime getTime() {
        return time;
    }

    /** Returns the timestamp formatted as {@code dd/MM/yyyy HH:mm:ss}. */
    public String getFormattedTime() {
        return time.format(FORMATTER);
    }
}
