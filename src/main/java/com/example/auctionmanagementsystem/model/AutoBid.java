package com.example.auctionmanagementsystem.model;

import java.time.LocalDateTime;

/**
 * Registers a user's intent to bid automatically up to a maximum price.
 *
 * <p>When a competing bid arrives, {@code AutoBidService} increments the
 * user's bid by {@link #increment} until {@link #maxBid} is reached or the
 * user is already the highest bidder.
 *
 * <p>The {@link #createdAt} timestamp is used to resolve tie-breaks: earlier
 * registrations are processed first.
 */
public class AutoBid {

    private final User          user;
    private final double        maxBid;
    private final double        increment;
    private final LocalDateTime createdAt;

    /**
     * Creates an auto-bid configuration.
     *
     * @param user      the bidder who set up this auto-bid
     * @param maxBid    the ceiling price the bidder is willing to pay
     * @param increment the step by which to raise the bid each round
     */
    public AutoBid(User user, double maxBid, double increment) {
        this.user      = user;
        this.maxBid    = maxBid;
        this.increment = increment;
        this.createdAt = LocalDateTime.now();
    }

    public User          getUser()      { return user; }
    public double        getMaxBid()    { return maxBid; }
    public double        getIncrement() { return increment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}