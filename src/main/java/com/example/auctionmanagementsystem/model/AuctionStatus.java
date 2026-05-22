package com.example.auctionmanagementsystem.model;

/**
 * Lifecycle states of an auction session.
 *
 * <pre>
 * OPEN → RUNNING → FINISHED → PAID
 *                           ↘ CANCELED
 * </pre>
 */
public enum AuctionStatus {
    /** Created but not yet started. */
    OPEN,
    /** Accepting bids. */
    RUNNING,
    /** Bidding closed; winner determined. */
    FINISHED,
    /** Payment confirmed. */
    PAID,
    /** Auction cancelled before or during bidding. */
    CANCELED
}
