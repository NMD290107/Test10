package com.example.auctionmanagementsystem.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe singleton publisher for the Observer pattern.
 *
 * <p>Broadcasts real-time auction events (new bids, countdowns, endings) to
 * all registered {@link Observer} instances.
 *
 * <p>Usage:
 * <pre>{@code
 * AuctionNotifier.getInstance().registerObserver(this);
 * AuctionNotifier.getInstance().notifyBid(auctionId, newPrice, totalBids);
 * }</pre>
 */
public final class AuctionNotifier {

    private static AuctionNotifier instance;
    private final List<Observer> observers = new CopyOnWriteArrayList<>();

    private AuctionNotifier() {}

    /** Returns the singleton instance. */
    public static synchronized AuctionNotifier getInstance() {
        if (instance == null) {
            instance = new AuctionNotifier();
        }
        return instance;
    }

    /**
     * Registers an observer to receive auction events.
     *
     * @param observer the observer to register; ignored if {@code null} or already registered
     */
    public void registerObserver(Observer observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Unregisters an observer.
     *
     * @param observer the observer to remove
     */
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    /**
     * Broadcasts a new-bid event.
     *
     * @param auctionId the auction that received a bid
     * @param newPrice  the updated current price
     * @param totalBids the updated total bid count
     */
    public void notifyBid(int auctionId, double newPrice, int totalBids) {
        broadcast("NEW_BID|" + auctionId + "|" + newPrice + "|" + totalBids);
    }

    /**
     * Broadcasts an auction-ended event.
     *
     * @param auctionId the auction that ended
     */
    public void notifyEnd(int auctionId) {
        broadcast("AUCTION_END|" + auctionId);
    }

    /**
     * Broadcasts a countdown tick.
     *
     * @param auctionId   the auction being tracked
     * @param secondsLeft seconds remaining until the auction ends
     */
    public void notifyCountdown(int auctionId, long secondsLeft) {
        broadcast("COUNTDOWN|" + auctionId + "|" + secondsLeft);
    }

    /** Removes all registered observers. */
    public void clearAll() {
        observers.clear();
    }

    private void broadcast(String message) {
        for (Observer observer : observers) {
            try {
                observer.update(message);
            } catch (Exception e) {
                System.err.println("[AuctionNotifier] Observer error: " + e.getMessage());
            }
        }
    }
}