package com.example.auctionmanagementsystem.service;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import com.example.auctionmanagementsystem.dao.AuctionDAO;
import com.example.auctionmanagementsystem.dao.BidDAO;
import com.example.auctionmanagementsystem.dao.BidDAO.BidResult;
import com.example.auctionmanagementsystem.exception.AuctionClosedException;
import com.example.auctionmanagementsystem.exception.InvalidBidException;
import com.example.auctionmanagementsystem.exception.SellerBiddingOwnItemException;
import com.example.auctionmanagementsystem.model.Auction;
import com.example.auctionmanagementsystem.model.AuctionStatus;
import com.example.auctionmanagementsystem.model.Bidder;
import com.example.auctionmanagementsystem.model.BidTransaction;
import com.example.auctionmanagementsystem.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Orchestrates the full bid lifecycle by coordinating model validation,
 * persistence, auto-bidding, and anti-sniping.
 *
 * <p>This is the single entry point for placing a bid. Controllers must
 * call {@link #placeBid} instead of accessing {@link } directly.
 *
 * <p>Flow:
 * <ol>
 *   <li>Load {@link Auction} and {@link Bidder} models from the database.
 *   <li>Validate using model methods (status, time, price, balance).
 *   <li>Persist the bid via {@link }.
 *   <li>Trigger {@link AutoBidService} for any registered auto-bids.
 *   <li>Trigger {@link AntiSnipingService} to extend the end time if needed.
 * </ol>
 */
public final class BiddingService {

    private static BiddingService instance;

    private final AutoBidService autoBidService = new AutoBidService();
    private final AntiSnipingService antiSnipingService = new AntiSnipingService();

    private BiddingService() {}

    /** Returns the singleton instance. */
    public static BiddingService getInstance() {
        if (instance == null) {
            instance = new BiddingService();
        }
        return instance;
    }


    public BidResult placeBid(int auctionId, int bidderId, double amount) {
        // 1. Load models from DB
        Auction auction = loadAuctionModel(auctionId);
        if (auction == null) {
            return BidResult.NOT_FOUND;
        }

        Bidder bidder = loadBidderModel(bidderId);
        if (bidder == null) {
            return BidResult.NOT_FOUND;
        }

        // 2. Validate using model logic (throws exceptions on failure)
        try {
            validateBid(auction, bidder, amount);
        } catch (AuctionClosedException e) {
            return BidResult.AUCTION_CLOSED;
        } catch (SellerBiddingOwnItemException e) {
            return BidResult.SELLER_BID;
        } catch (InvalidBidException e) {
            return BidResult.TOO_LOW;
        }

        // Check balance (model-level)
        double myPrevBid = getMyPreviousBid(auctionId, bidderId);
        double extraCost = amount - myPrevBid;
        if (bidder.getBalance() < extraCost) {
            return BidResult.INSUFFICIENT_BALANCE;
        }

        // 3. Persist via BidDAO (handles DB transaction)
        BidResult result = BidDAO.placeBid(auctionId, bidderId, amount);

        if (result == BidResult.SUCCESS) {
            // 4. Update in-memory model for auto-bid processing
            auction.setCurrentPrice(amount);
            auction.setHighestBidder(bidder);
            auction.addBid(new BidTransaction(bidder, amount));

            // 5. Process auto-bids on the updated in-memory model
            autoBidService.processAutoBids(auction);

            // 6. Anti-sniping — extend end time in DB if bid landed near deadline
            antiSnipingService.applyAntiSniping(auction);
            syncEndTimeToDb(auctionId, auction.getEndTime());
        }

        return result;
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    /**
     * Validates the bid against model-level rules.
     * Throws a domain exception if any rule is violated.
     */
    private void validateBid(Auction auction, Bidder bidder, double amount)
            throws AuctionClosedException, SellerBiddingOwnItemException, InvalidBidException {

        // Auction must be RUNNING
        if (!auction.isOpen()) {
            throw new AuctionClosedException();
        }
        if (auction.getStatus() == AuctionStatus.FINISHED
                || auction.getStatus() == AuctionStatus.CANCELED) {
            throw new AuctionClosedException();
        }

        // End time not passed
        if (LocalDateTime.now().isAfter(auction.getEndTime())) {
            throw new AuctionClosedException();
        }

        // Amount must exceed current price
        if (amount <= auction.getCurrentPrice()) {
            throw new InvalidBidException(amount, auction.getCurrentPrice());
        }
    }

    /** Loads a minimal {@link Auction} model from the database. */
    private Auction loadAuctionModel(int auctionId) {
        String sql =
                "SELECT id, current_price, status, end_time, seller_id"
                        + " FROM auctions WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return null;

            Auction auction = new Auction();
            auction.setId(rs.getInt("id"));
            auction.setCurrentPrice(rs.getDouble("current_price"));
            auction.setSellerId(rs.getInt("seller_id"));

            String statusStr = rs.getString("status");
            try {
                auction.setStatus(AuctionStatus.valueOf(statusStr));
            } catch (IllegalArgumentException e) {
                auction.setStatus(AuctionStatus.FINISHED);
            }

            String endTimeStr = rs.getString("end_time");
            if (endTimeStr != null) {
                auction.setEndTime(LocalDateTime.parse(endTimeStr.replace(" ", "T")));
            }
            return auction;

        } catch (SQLException e) {
            System.err.println("[BiddingService.loadAuctionModel] " + e.getMessage());
        }
        return null;
    }

    /** Loads a {@link Bidder} model with current balance from the database. */
    private Bidder loadBidderModel(int bidderId) {
        String sql = "SELECT id, username, email, balance FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bidderId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return null;

            Bidder bidder = new Bidder();
            bidder.setId(rs.getInt("id"));
            bidder.setUsername(rs.getString("username"));
            bidder.setEmail(rs.getString("email"));
            bidder.setBalance(rs.getDouble("balance"));
            return bidder;

        } catch (SQLException e) {
            System.err.println("[BiddingService.loadBidderModel] " + e.getMessage());
        }
        return null;
    }

    /**
     * Returns the bidder's previous highest bid in this auction (0 if none).
     * Used to calculate the incremental cost.
     */
    private double getMyPreviousBid(int auctionId, int bidderId) {
        String sql =
                "SELECT COALESCE(MAX(amount), 0) AS prev"
                        + " FROM bid_transactions WHERE auction_id = ? AND bidder_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, bidderId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getDouble("prev") : 0.0;
        } catch (SQLException e) {
            System.err.println("[BiddingService.getMyPreviousBid] " + e.getMessage());
        }
        return 0.0;
    }

    /**
     * Writes the (possibly extended) end time back to the database after
     * anti-sniping has been applied.
     */
    private void syncEndTimeToDb(int auctionId, LocalDateTime endTime) {
        String sql = "UPDATE auctions SET end_time = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, endTime.toString().replace("T", " "));
            ps.setInt(2, auctionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[BiddingService.syncEndTimeToDb] " + e.getMessage());
        }
    }
}