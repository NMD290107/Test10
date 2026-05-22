package com.example.auctionmanagementsystem.dao;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data-access object for admin dashboard operations.
 *
 * <p>Covers platform statistics, auction management, and user management.
 * All methods are static; no instance is required.
 */
public final class AdminDAO {

    private AdminDAO() {}

    // ---------------------------------------------------------------------------
    // DTOs
    // ---------------------------------------------------------------------------

    /** Projection for a single row in the admin auction table. */
    public static class AuctionRow {
        public int id;
        public String name;
        public String category;
        public String sellerName;
        public double currentPrice;
        public int bids;
        public String status;
        public String endDate;
    }

    /** Projection for a single row in the admin user table. */
    public static class UserRow {
        public int id;
        public String username;
        public String email;
        public String role;
        public boolean isActive;
        public String joinDate;
    }

    // ---------------------------------------------------------------------------
    // Platform statistics
    // ---------------------------------------------------------------------------

    /** Returns the total number of auctions across all statuses. */
    public static int getTotalListings() {
        return countQuery("SELECT COUNT(*) FROM auctions");
    }

    /** Returns the number of auctions currently in {@code RUNNING} status. */
    public static int getActiveAuctions() {
        return countQuery("SELECT COUNT(*) FROM auctions WHERE status = 'RUNNING'");
    }

    /** Returns the number of active (non-banned) user accounts. */
    public static int getTotalUsers() {
        return countQuery("SELECT COUNT(*) FROM users WHERE is_active = TRUE");
    }

    /** Returns the total number of bid transactions placed on the platform. */
    public static int getTotalBids() {
        return countQuery("SELECT COUNT(*) FROM bid_transactions");
    }

    /**
     * Returns the total platform revenue — the sum of final prices for all
     * finished auctions that had at least one bidder.
     */
    public static double getTotalRevenue() {
        String sql =
                """
                SELECT COALESCE(SUM(current_price), 0)
                FROM auctions
                WHERE status IN ('FINISHED', 'PAID')
                  AND highest_bidder IS NOT NULL
                """;
        return queryDouble(sql);
    }

    /**
     * Returns the revenue earned in the current calendar month.
     */
    public static double getMonthRevenue() {
        String sql =
                """
                SELECT COALESCE(SUM(current_price), 0)
                FROM auctions
                WHERE status IN ('FINISHED', 'PAID')
                  AND highest_bidder IS NOT NULL
                  AND MONTH(updated_at) = MONTH(NOW())
                  AND YEAR(updated_at)  = YEAR(NOW())
                """;
        return queryDouble(sql);
    }

    /**
     * Returns monthly revenue totals for the given year, one entry per month.
     *
     * @param year the four-digit calendar year
     * @return list of {@code [month (1–12), revenue]} pairs
     */
    public static List<double[]> getMonthlyRevenue(int year) {
        String sql =
                """
                SELECT MONTH(updated_at)            AS month,
                       COALESCE(SUM(current_price), 0) AS revenue
                FROM auctions
                WHERE status IN ('FINISHED', 'PAID')
                  AND highest_bidder IS NOT NULL
                  AND YEAR(updated_at) = ?
                GROUP BY MONTH(updated_at)
                ORDER BY MONTH(updated_at)
                """;
        List<double[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, year);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new double[]{rs.getDouble("month"), rs.getDouble("revenue")});
            }
        } catch (SQLException e) {
            System.err.println("[AdminDAO.getMonthlyRevenue] " + e.getMessage());
        }
        return list;
    }

    // ---------------------------------------------------------------------------
    // Auction management
    // ---------------------------------------------------------------------------

    /**
     * Returns all auctions, optionally filtered by category.
     *
     * @param category the category to filter by, or {@code "ALL"} for no filter
     */
    public static List<AuctionRow> getAuctions(String category) {
        boolean filterCat = !"ALL".equals(category);
        String sql =
                """
                SELECT a.id, i.name, i.category, u.username AS seller,
                       a.current_price, a.status, a.end_time,
                       (SELECT COUNT(*) FROM bid_transactions bt
                        WHERE bt.auction_id = a.id) AS bid_count
                FROM auctions a
                JOIN items i ON i.id = a.item_id
                JOIN users  u ON u.id = a.seller_id
                WHERE 1=1
                """
                        + (filterCat ? " AND i.category = ?" : "")
                        + " ORDER BY a.id DESC";

        List<AuctionRow> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filterCat) ps.setString(1, category);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                AuctionRow row = new AuctionRow();
                row.id = rs.getInt("id");
                row.name = rs.getString("name");
                row.category = rs.getString("category");
                row.sellerName = rs.getString("seller");
                row.currentPrice = rs.getDouble("current_price");
                row.bids = rs.getInt("bid_count");
                row.status = rs.getString("status");
                String endTime = rs.getString("end_time");
                row.endDate = endTime != null ? endTime.substring(0, 10) : "";
                list.add(row);
            }
        } catch (SQLException e) {
            System.err.println("[AdminDAO.getAuctions] " + e.getMessage());
        }
        return list;
    }

    /**
     * Immediately ends a running auction (sets status to {@code FINISHED}).
     *
     * @return {@code true} if a row was updated
     */
    public static boolean endAuction(int auctionId) {
        String sql = "UPDATE auctions SET status = 'FINISHED', end_time = NOW() WHERE id = ?";
        return executeUpdate(sql, auctionId);
    }

    /**
     * Permanently deletes an auction record.
     *
     * @return {@code true} if a row was deleted
     */
    public static boolean deleteAuction(int auctionId) {
        return executeUpdate("DELETE FROM auctions WHERE id = ?", auctionId);
    }

    // ---------------------------------------------------------------------------
    // User management
    // ---------------------------------------------------------------------------

    /**
     * Returns users filtered by the given criterion.
     *
     * @param filter one of {@code "ALL"}, {@code "Active"}, {@code "Banned"},
     *               {@code "Admin"}, {@code "Seller"}, {@code "Bidder"}
     */
    public static List<UserRow> getUsers(String filter) {
        String where = switch (filter) {
            case "Active" -> " AND is_active = TRUE";
            case "Banned" -> " AND is_active = FALSE";
            case "Admin"  -> " AND role = 'ADMIN'";
            case "Seller" -> " AND role = 'SELLER'";
            case "Bidder" -> " AND role = 'BIDDER'";
            default       -> "";
        };
        String sql =
                "SELECT id, username, email, role, is_active, created_at"
                        + " FROM users WHERE 1=1" + where + " ORDER BY id DESC";

        List<UserRow> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                UserRow row = new UserRow();
                row.id = rs.getInt("id");
                row.username = rs.getString("username");
                row.email = rs.getString("email");
                row.role = rs.getString("role");
                row.isActive = rs.getBoolean("is_active");
                String created = rs.getString("created_at");
                row.joinDate = created != null ? created.substring(0, 10) : "";
                list.add(row);
            }
        } catch (SQLException e) {
            System.err.println("[AdminDAO.getUsers] " + e.getMessage());
        }
        return list;
    }

    /**
     * Bans or unbans a user.
     *
     * @param userId the target user's ID
     * @param ban    {@code true} to ban (set inactive), {@code false} to unban
     * @return {@code true} if a row was updated
     */
    public static boolean toggleUserStatus(int userId, boolean ban) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, !ban);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[AdminDAO.toggleUserStatus] " + e.getMessage());
        }
        return false;
    }

    /**
     * Soft-deletes a user by setting {@code is_active = FALSE}.
     *
     * @return {@code true} if a row was updated
     */
    public static boolean deleteUser(int userId) {
        return executeUpdate("UPDATE users SET is_active = FALSE WHERE id = ?", userId);
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private static int countQuery(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("[AdminDAO.countQuery] " + e.getMessage());
        }
        return 0;
    }

    private static double queryDouble(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("[AdminDAO.queryDouble] " + e.getMessage());
        }
        return 0.0;
    }

    private static boolean executeUpdate(String sql, int id) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[AdminDAO.executeUpdate] " + e.getMessage());
        }
        return false;
    }
}