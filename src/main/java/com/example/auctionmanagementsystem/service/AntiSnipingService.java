package com.example.auctionmanagementsystem.service;

import com.example.auctionmanagementsystem.model.Auction;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Implements the anti-sniping algorithm.
 *
 * <p>If a bid arrives within the last {@value #THRESHOLD_SECONDS} seconds,
 * the auction end time is extended by {@value #EXTENSION_SECONDS} seconds.
 */
public final class AntiSnipingService {

    /** Seconds remaining at which an extension is triggered. */
    public static final long THRESHOLD_SECONDS = 10;

    /** Seconds added to the end time when the threshold is crossed. */
    public static final long EXTENSION_SECONDS = 60;

    /**
     * Extends the auction's end time if a bid arrives near the deadline.
     * Used when working with in-memory {@link Auction} objects.
     *
     * @param auction the auction to evaluate; {@code endTime} may be mutated
     */
    public void applyAntiSniping(Auction auction) {
        long secondsLeft =
                Duration.between(LocalDateTime.now(), auction.getEndTime()).getSeconds();
        if (secondsLeft <= THRESHOLD_SECONDS) {
            auction.setEndTime(auction.getEndTime().plusSeconds(EXTENSION_SECONDS));
            System.out.printf(
                    "[AntiSniping] Auction %s extended by %ds%n",
                    auction.getIdAuction(), EXTENSION_SECONDS);
        }
    }
}