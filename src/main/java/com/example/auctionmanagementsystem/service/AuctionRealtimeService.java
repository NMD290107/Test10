package com.example.auctionmanagementsystem.service;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import com.example.auctionmanagementsystem.observer.AuctionNotifier;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Background service that drives real-time auction updates.
 *
 * <p>Responsibilities:
 * <ol>
 *   <li>Broadcasts a countdown tick every second for each running auction.
 *   <li>Polls the database every 3 seconds to detect new bids and propagate
 *       them to all registered {@link com.example.auctionmanagementsystem.observer.Observer}s.
 *   <li>Notifies observers when an auction's end time has passed.
 *   <li>Polls for new comments every 5 seconds while a detail view is open.
 * </ol>
 *
 * <p>Call {@link #start()} after login and {@link #stop()} on logout.
 */
public final class AuctionRealtimeService {

    private static final int COUNTDOWN_INTERVAL_SECONDS = 1;
    private static final int BID_POLL_INTERVAL_SECONDS = 3;
    private static final int COMMENT_POLL_INTERVAL_SECONDS = 5;

    private static AuctionRealtimeService instance;

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(2);

    // Caches used to detect changes between polls
    private final Map<Integer, Double> priceCache = new HashMap<>();
    private final Map<Integer, Integer> bidCache = new HashMap<>();
    private final Map<Integer, Long> endTimeCache = new HashMap<>();
    private final Map<Integer, Integer> commentCache = new HashMap<>();

    private ScheduledFuture<?> countdownFuture;
    private ScheduledFuture<?> bidPollingFuture;
    private ScheduledFuture<?> commentFuture;

    private volatile boolean running = false;

    private AuctionRealtimeService() {}

    /** Returns the singleton instance. */
    public static synchronized AuctionRealtimeService getInstance() {
        if (instance == null) {
            instance = new AuctionRealtimeService();
        }
        return instance;
    }

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    /** Starts all polling tasks. Idempotent — safe to call multiple times. */
    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        countdownFuture =
                scheduler.scheduleAtFixedRate(
                        this::tickCountdown, 0, COUNTDOWN_INTERVAL_SECONDS, TimeUnit.SECONDS);
        bidPollingFuture =
                scheduler.scheduleAtFixedRate(
                        this::pollBids, 0, BID_POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);
        System.out.println("[RealtimeService] Started.");
    }

    /** Stops all polling tasks and clears caches. Idempotent. */
    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        cancelFuture(countdownFuture);
        cancelFuture(bidPollingFuture);
        cancelFuture(commentFuture);
        priceCache.clear();
        bidCache.clear();
        endTimeCache.clear();
        commentCache.clear();
        AuctionNotifier.getInstance().clearAll();
        System.out.println("[RealtimeService] Stopped.");
    }

    // ---------------------------------------------------------------------------
    // Auction tracking
    // ---------------------------------------------------------------------------

    /**
     * Seeds the caches for a specific auction so that changes are detected
     * correctly from the moment the detail view opens.
     *
     * @param auctionId    the auction to watch
     * @param currentPrice the current price at the time of opening
     * @param bids         the current bid count at the time of opening
     * @param endEpochSec  the auction's end time as a Unix epoch (seconds)
     */
    public void watchAuction(int auctionId, double currentPrice, int bids, long endEpochSec) {
        priceCache.put(auctionId, currentPrice);
        bidCache.put(auctionId, bids);
        endTimeCache.put(auctionId, endEpochSec);
    }

    // ---------------------------------------------------------------------------
    // Comment polling
    // ---------------------------------------------------------------------------

    /**
     * Starts polling for new comments on the given auction every
     * {@value #COMMENT_POLL_INTERVAL_SECONDS} seconds.
     *
     * <p>Any previously running comment poll is cancelled before starting a new one.
     *
     * @param auctionId     the auction whose comments to watch
     * @param onNewComment  callback invoked with a {@code NEW_COMMENT|id|count} message
     */
    public void startCommentPolling(int auctionId, Consumer<String> onNewComment) {
        stopCommentPolling();
        commentFuture =
                scheduler.scheduleAtFixedRate(
                        () -> pollComments(auctionId, onNewComment),
                        0,
                        COMMENT_POLL_INTERVAL_SECONDS,
                        TimeUnit.SECONDS);
    }

    /** Stops the comment polling task, if running. */
    public void stopCommentPolling() {
        cancelFuture(commentFuture);
        commentFuture = null;
    }

    // ---------------------------------------------------------------------------
    // Private polling logic
    // ---------------------------------------------------------------------------

    private void tickCountdown() {
        long now = System.currentTimeMillis() / 1000;
        new HashMap<>(endTimeCache).forEach((auctionId, endEpoch) -> {
            long secondsLeft = endEpoch - now;
            if (secondsLeft <= 0) {
                AuctionNotifier.getInstance().notifyEnd(auctionId);
                endTimeCache.remove(auctionId);
            } else {
                AuctionNotifier.getInstance().notifyCountdown(auctionId, secondsLeft);
            }
        });
    }

    private void pollBids() {
        String sql =
                """
                SELECT a.id,
                       a.current_price,
                       a.end_time,
                       (SELECT COUNT(*) FROM bid_transactions bt WHERE bt.auction_id = a.id)
                         AS bid_count
                FROM auctions a
                WHERE a.status = 'RUNNING'
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int auctionId = rs.getInt("id");
                double price = rs.getDouble("current_price");
                int bids = rs.getInt("bid_count");
                String endTime = rs.getString("end_time");

                if (endTime != null) {
                    long epochSec = java.sql.Timestamp.valueOf(endTime).getTime() / 1000;
                    endTimeCache.put(auctionId, epochSec);
                }

                Double cachedPrice = priceCache.get(auctionId);
                Integer cachedBids = bidCache.get(auctionId);

                if (cachedPrice == null || cachedPrice != price || !Integer.valueOf(bids).equals(cachedBids)) {
                    priceCache.put(auctionId, price);
                    bidCache.put(auctionId, bids);
                    // Skip notification on first load to avoid spurious events
                    if (cachedPrice != null) {
                        AuctionNotifier.getInstance().notifyBid(auctionId, price, bids);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[RealtimeService] Poll error: " + e.getMessage());
        }
    }

    private void pollComments(int auctionId, Consumer<String> onNewComment) {
        String sql = "SELECT COUNT(*) AS cnt FROM comments WHERE auction_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int newCount = rs.getInt("cnt");
                Integer cached = commentCache.get(auctionId);
                if (cached != null && newCount > cached) {
                    onNewComment.accept("NEW_COMMENT|" + auctionId + "|" + newCount);
                }
                commentCache.put(auctionId, newCount);
            }
        } catch (Exception e) {
            System.err.println("[RealtimeService] Comment poll error: " + e.getMessage());
        }
    }

    private static void cancelFuture(ScheduledFuture<?> future) {
        if (future != null && !future.isCancelled()) {
            future.cancel(false);
        }
    }
}