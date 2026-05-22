package com.example.auctionmanagementsystem.dao;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import com.example.auctionmanagementsystem.service.AntiSnipingService;
import com.example.auctionmanagementsystem.service.AutoBidService;
import com.example.auctionmanagementsystem.model.Auction;
import com.example.auctionmanagementsystem.model.AuctionStatus;
import com.example.auctionmanagementsystem.model.Bidder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data-access object for bid operations.
 *
 * <p>Handles the full bid lifecycle:
 * <ol>
 *   <li>Validates the bid against DB state (status, price, balance).
 *   <li>Persists the bid transaction.
 *   <li>Updates auction price and highest bidder.
 *   <li>Deducts only the <em>incremental</em> cost from the bidder's balance
 *       (difference between new amount and their previous highest bid).
 *   <li>Refunds the previous highest bidder.
 *   <li>Delegates to {@link AutoBidService} for auto-bid processing.
 *   <li>Delegates to {@link AntiSnipingService} for end-time extension.
 * </ol>
 */
public final class BidDAO {

    /** Outcome of a {@link #placeBid} call. */
    public enum BidResult {
        SUCCESS,
        TOO_LOW,
        AUCTION_CLOSED,
        SELLER_BID,
        NOT_FOUND,
        INSUFFICIENT_BALANCE,
        DB_ERROR
    }

    private BidDAO() {}

    // ---------------------------------------------------------------------------
    // Place bid
    // ---------------------------------------------------------------------------

    /**
     * Places a bid on behalf of the given user.
     *
     * <p>Only the incremental cost (new amount minus the bidder's previous highest
     * bid in this auction) is deducted from the balance.
     *
     * @param auctionId the target auction
     * @param bidderId  the bidding user's ID
     * @param amount    the bid amount (must exceed the current price)
     * @return a {@link BidResult} describing the outcome
     */
    public static BidResult placeBid(int auctionId, int bidderId, double amount) {
        String checkSql =
                """
                SELECT a.current_price, a.status, a.seller_id, a.highest_bidder,
                       a.end_time,
                       u.balance AS bidder_balance,
                       (SELECT COALESCE(MAX(bt2.amount), 0)
                        FROM bid_transactions bt2
                        WHERE bt2.auction_id = a.id AND bt2.bidder_id = ?) AS my_prev_bid
                FROM auctions a
                JOIN users u ON u.id = ?
                WHERE a.id = ?
                """;
        String insertBid =
                "INSERT INTO bid_transactions (auction_id, bidder_id, amount) VALUES (?, ?, ?)";
        String updateAuction =
                "UPDATE auctions SET current_price = ?, highest_bidder = ? WHERE id = ?";
        String deductBidder =
                "UPDATE users SET balance = balance - ? WHERE id = ?";
        String refundPrevious =
                "UPDATE users SET balance = balance + ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                double currentPrice;
                String status;
                int sellerId;
                Integer previousHighest;
                double bidderBalance;
                double myPrevBid;
                String endTimeStr;

                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, bidderId);
                    ps.setInt(2, bidderId);
                    ps.setInt(3, auctionId);
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next()) return BidResult.NOT_FOUND;
                    currentPrice = rs.getDouble("current_price");
                    status = rs.getString("status");
                    sellerId = rs.getInt("seller_id");
                    previousHighest = (Integer) rs.getObject("highest_bidder");
                    bidderBalance = rs.getDouble("bidder_balance");
                    myPrevBid = rs.getDouble("my_prev_bid");
                    endTimeStr = rs.getString("end_time");
                }

                // Validate
                if (!"RUNNING".equals(status)) { conn.rollback(); return BidResult.AUCTION_CLOSED; }
                if (bidderId == sellerId)       { conn.rollback(); return BidResult.SELLER_BID; }
                if (amount <= currentPrice)     { conn.rollback(); return BidResult.TOO_LOW; }

                double extraCost = amount - myPrevBid;
                if (bidderBalance < extraCost)  { conn.rollback(); return BidResult.INSUFFICIENT_BALANCE; }

                // Persist bid
                try (PreparedStatement ps = conn.prepareStatement(insertBid)) {
                    ps.setInt(1, auctionId);
                    ps.setInt(2, bidderId);
                    ps.setDouble(3, amount);
                    ps.executeUpdate();
                }

                // Update auction
                try (PreparedStatement ps = conn.prepareStatement(updateAuction)) {
                    ps.setDouble(1, amount);
                    ps.setInt(2, bidderId);
                    ps.setInt(3, auctionId);
                    ps.executeUpdate();
                }

                // Deduct incremental cost
                try (PreparedStatement ps = conn.prepareStatement(deductBidder)) {
                    ps.setDouble(1, extraCost);
                    ps.setInt(2, bidderId);
                    ps.executeUpdate();
                }

                // Refund previous highest bidder
                if (previousHighest != null && previousHighest != bidderId) {
                    try (PreparedStatement ps = conn.prepareStatement(refundPrevious)) {
                        ps.setDouble(1, currentPrice);
                        ps.setInt(2, previousHighest);
                        ps.executeUpdate();
                    }
                }

                conn.commit();

                // Apply anti-sniping (extend end time if bid lands in final seconds)
                if (endTimeStr != null) {
                    applyAntiSniping(auctionId, endTimeStr);
                }

                return BidResult.SUCCESS;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[BidDAO.placeBid] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[BidDAO.placeBid] " + e.getMessage());
        }
        return BidResult.DB_ERROR;
    }

    // ---------------------------------------------------------------------------
    // Bid history
    // ---------------------------------------------------------------------------

    /**
     * Returns the most recent 20 bids for an auction, newest first.
     *
     * @return a list of {@code [username, formattedAmount, bidTime]} arrays
     */
    public static List<String[]> getBidHistory(int auctionId) {
        String sql =
                """
                SELECT u.username, bt.amount, bt.bid_time
                FROM bid_transactions bt
                JOIN users u ON u.id = bt.bidder_id
                WHERE bt.auction_id = ?
                ORDER BY bt.bid_time DESC
                LIMIT 20
                """;
        List<String[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(
                        new String[]{
                                rs.getString("username"),
                                String.format("%,.2f USD", rs.getDouble("amount")),
                                rs.getString("bid_time")
                        });
            }
        } catch (SQLException e) {
            System.err.println("[BidDAO.getBidHistory] " + e.getMessage());
        }
        return list;
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    /**
     * Extends the auction's end time if the bid landed within the anti-sniping
     * threshold. Updates the DB if an extension is applied.
     */
    private static void applyAntiSniping(int auctionId, String endTimeStr) {
        try {
            java.time.LocalDateTime endTime =
                    java.time.LocalDateTime.parse(endTimeStr.replace(" ", "T"));
            long secondsLeft =
                    java.time.Duration.between(java.time.LocalDateTime.now(), endTime).getSeconds();

            if (secondsLeft <= AntiSnipingService.THRESHOLD_SECONDS) {
                java.time.LocalDateTime newEnd =
                        endTime.plusSeconds(AntiSnipingService.EXTENSION_SECONDS);
                String updateSql =
                        "UPDATE auctions SET end_time = ? WHERE id = ?";
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, newEnd.toString().replace("T", " "));
                    ps.setInt(2, auctionId);
                    ps.executeUpdate();
                    System.out.printf(
                            "[BidDAO] Anti-sniping: auction %d extended by %ds%n",
                            auctionId, AntiSnipingService.EXTENSION_SECONDS);
                }
            }
        } catch (Exception e) {
            System.err.println("[BidDAO.applyAntiSniping] " + e.getMessage());
        }
    }
}