package com.example.auctionmanagementsystem.observer;

/**
 * Receives real-time auction event notifications.
 *
 * <p>Message formats:
 * <ul>
 *   <li>{@code NEW_BID|auctionId|newPrice|totalBids}
 *   <li>{@code AUCTION_END|auctionId}
 *   <li>{@code COUNTDOWN|auctionId|secondsLeft}
 * </ul>
 */
public interface Observer {

    /**
     * Called when an auction event occurs.
     *
     * @param message the event message
     */
    void update(String message);
}