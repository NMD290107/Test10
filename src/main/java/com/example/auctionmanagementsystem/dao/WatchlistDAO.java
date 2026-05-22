package com.example.auctionmanagementsystem.dao;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Data-access object for the user watchlist. */
public final class WatchlistDAO {

    private WatchlistDAO() {}

    // ---------------------------------------------------------------------------
    // Queries
    // ---------------------------------------------------------------------------

    /**
     * Returns {@code true} if the auction is in the user's watchlist.
     *
     * @param userId    the user to check
     * @param auctionId the auction to check
     */
    public static boolean isWatched(int userId, int auctionId) {
        String sql = "SELECT 1 FROM watchlist WHERE user_id = ? AND auction_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, auctionId);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            System.err.println("[WatchlistDAO.isWatched] " + e.getMessage());
        }
        return false;
    }

    // ---------------------------------------------------------------------------
    // Mutations
    // ---------------------------------------------------------------------------

    /**
     * Adds or removes an auction from the watchlist depending on its current state.
     *
     * @return {@code true} if the operation succeeded
     */
    public static boolean toggle(int userId, int auctionId) {
        return isWatched(userId, auctionId)
                ? remove(userId, auctionId)
                : add(userId, auctionId);
    }

    /**
     * Adds an auction to the watchlist. Silently succeeds if already present
     * ({@code INSERT IGNORE}).
     *
     * @return {@code true} if a new row was inserted
     */
    public static boolean add(int userId, int auctionId) {
        String sql = "INSERT IGNORE INTO watchlist (user_id, auction_id) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, auctionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[WatchlistDAO.add] " + e.getMessage());
        }
        return false;
    }

    /**
     * Removes an auction from the watchlist.
     *
     * @return {@code true} if a row was deleted
     */
    public static boolean remove(int userId, int auctionId) {
        String sql = "DELETE FROM watchlist WHERE user_id = ? AND auction_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, auctionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[WatchlistDAO.remove] " + e.getMessage());
        }
        return false;
    }
}