package com.example.auctionmanagementsystem.dao;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data-access object for auction read/write operations.
 *
 * <p>Bid logic lives in {@link BidDAO}, comments in {@link CommentDAO},
 * and watchlist in {@link WatchlistDAO}.
 */
public final class AuctionDAO {

    private AuctionDAO() {}

    // ---------------------------------------------------------------------------
    // DTOs
    // ---------------------------------------------------------------------------

    /** Lightweight projection used by list and detail views. */
    public static class AuctionItem {
        public int id;
        public String name;
        public String category;
        public String description;
        public String imagePath;
        public double price;
        public int bids;
        public int daysLeft;
        public String sellerName;
        public String startDate;
        public String endDate;
        public String status;
        public int sellerId;
        public Integer highestBidderId;
    }

    /** Projection for the "won auctions" section of the user profile. */
    public static class WonAuction {
        public int id;
        public String name;
        public String category;
        public String imagePath;
        public double finalPrice;
        public String endDate;
        public String sellerName;
    }

    /** Projection for the "sold auctions" section of the seller profile. */
    public static class SoldAuction {
        public int id;
        public String name;
        public String category;
        public String imagePath;
        public double finalPrice;
        public String endDate;
        public String buyerName;
    }

    // ---------------------------------------------------------------------------
    // Queries — running auctions
    // ---------------------------------------------------------------------------

    /** Returns all auctions with status {@code RUNNING}, auto-ending expired ones first. */
    public static List<AuctionItem> getAllRunning() {
        autoEndExpired();
        return byFilter("a.status = 'RUNNING'", null);
    }

    /**
     * Returns running auctions filtered by category.
     *
     * @param category the category name as stored in the {@code items} table
     */
    public static List<AuctionItem> getByCategory(String category) {
        autoEndExpired();
        return byFilter("a.status = 'RUNNING' AND i.category = ?", category);
    }

    /** Returns all auctions created by the given seller (any status). */
    public static List<AuctionItem> getBySeller(int sellerId) {
        return byFilter("a.seller_id = ?", String.valueOf(sellerId));
    }

    /** Returns running auctions in which the given user has placed at least one bid. */
    public static List<AuctionItem> getMyBids(int userId) {
        String sql =
                baseQuery()
                        + " INNER JOIN bid_transactions bt"
                        + "   ON bt.auction_id = a.id AND bt.bidder_id = ?"
                        + " WHERE a.status = 'RUNNING'"
                        + " GROUP BY a.id"
                        + " ORDER BY a.end_time ASC";
        return queryList(sql, String.valueOf(userId));
    }

    /** Returns running auctions that the given user has added to their watchlist. */
    public static List<AuctionItem> getWatchlist(int userId) {
        String sql =
                baseQuery()
                        + " INNER JOIN watchlist w ON w.auction_id = a.id"
                        + " WHERE w.user_id = ? AND a.status = 'RUNNING'"
                        + " ORDER BY a.end_time ASC";
        return queryList(sql, String.valueOf(userId));
    }

    /** Returns running auctions with at least 3 bids, ordered by bid count descending. */
    public static List<AuctionItem> getTrending() {
        String sql =
                baseQuery()
                        + " WHERE a.status = 'RUNNING'"
                        + " HAVING bid_count >= 3"
                        + " ORDER BY bid_count DESC";
        return queryList(sql, null);
    }

    /**
     * Returns a single auction by its primary key.
     *
     * @return the auction, or {@code null} if not found
     */
    public static AuctionItem getById(int auctionId) {
        List<AuctionItem> result = byFilter("a.id = ?", String.valueOf(auctionId));
        return result.isEmpty() ? null : result.get(0);
    }

    // ---------------------------------------------------------------------------
    // Queries — won / notified auctions
    // ---------------------------------------------------------------------------

    /**
     * Returns all finished auctions won by the given user, ordered by end date descending.
     */
    public static List<WonAuction> getWonAuctions(int userId) {
        String sql =
                """
                SELECT a.id, i.name, i.category, i.image_path,
                     a.current_price, a.end_time, u.username AS seller_name
                FROM auctions a
                JOIN items i ON i.id = a.item_id
                JOIN users  u ON u.id = a.seller_id
                WHERE a.status = 'FINISHED'
                  AND a.highest_bidder = ?
                ORDER BY a.end_time DESC
                """;
        List<WonAuction> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                WonAuction w = new WonAuction();
                w.id = rs.getInt("id");
                w.name = rs.getString("name");
                w.category = rs.getString("category");
                w.imagePath = rs.getString("image_path");
                w.finalPrice = rs.getDouble("current_price");
                String endTime = rs.getString("end_time");
                w.endDate = endTime != null ? endTime.substring(0, 10) : "";
                w.sellerName = rs.getString("seller_name");
                list.add(w);
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.getWonAuctions] " + e.getMessage());
        }
        return list;
    }

    /**
     * Returns all finished auctions sold by the given seller, ordered by end date descending.
     */
    public static List<SoldAuction> getSoldAuctions(int sellerId) {
        String sql =
                """
                SELECT a.id, i.name, i.category, i.image_path,
                       a.current_price, a.end_time, u.username AS buyer_name
                FROM auctions a
                JOIN items i ON i.id = a.item_id
                JOIN users  u ON u.id = a.highest_bidder
                WHERE a.status = 'FINISHED'
                  AND a.seller_id = ?
                  AND a.highest_bidder IS NOT NULL
                ORDER BY a.end_time DESC
                """;
        List<SoldAuction> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sellerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                SoldAuction s = new SoldAuction();
                s.id = rs.getInt("id");
                s.name = rs.getString("name");
                s.category = rs.getString("category");
                s.imagePath = rs.getString("image_path");
                s.finalPrice = rs.getDouble("current_price");
                String endTime = rs.getString("end_time");
                s.endDate = endTime != null ? endTime.substring(0, 10) : "";
                s.buyerName = rs.getString("buyer_name");
                list.add(s);
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.getSoldAuctions] " + e.getMessage());
        }
        return list;
    }

    // ---------------------------------------------------------------------------
    // Seller listing management
    // ---------------------------------------------------------------------------

    /**
     * Returns all auctions created by the given seller (any status),
     * ordered by creation date descending.
     */
    public static List<AuctionItem> getMyListings(int sellerId) {
        String sql =
                """
                SELECT a.id, i.name, i.category, i.description, i.image_path,
                       a.current_price, a.status, a.start_time, a.end_time,
                       a.seller_id, u.username AS seller_name,
                       (SELECT COUNT(*) FROM bid_transactions bt WHERE bt.auction_id = a.id) AS bid_count,
                       DATEDIFF(a.end_time, NOW()) AS days_left
                FROM auctions a
                JOIN items i ON i.id = a.item_id
                JOIN users  u ON u.id = a.seller_id
                WHERE a.seller_id = ?
                ORDER BY a.id DESC
                """;
        return queryList(sql, String.valueOf(sellerId));
    }

    /**
     * Updates item name, description and starting price for a RUNNING auction
     * that has no bids yet.
     *
     * @return {@code true} if the row was updated
     */
    public static boolean updateListing(int auctionId, String name,
                                        String description, double price) {
        // Step 1: get item_id and check auction is editable
        String checkSql =
                "SELECT item_id FROM auctions WHERE id = ? AND status = 'RUNNING'";
        // Step 2: update item
        String updateSql =
                "UPDATE items SET name = ?, description = ?, starting_price = ? WHERE id = ?";
        // Step 3: sync current_price if no bids
        String syncSql =
                "UPDATE auctions SET current_price = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int itemId;
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, auctionId);
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    itemId = rs.getInt("item_id");
                }
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, name.trim());
                    ps.setString(2, description.trim());
                    ps.setDouble(3, price);
                    ps.setInt(4, itemId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(syncSql)) {
                    ps.setDouble(1, price);
                    ps.setInt(2, auctionId);
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.updateListing] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.updateListing] " + e.getMessage());
        }
        return false;
    }

    /**
     * Deletes an auction that has no bids yet.
     * Also deletes the associated item row.
     *
     * @return {@code true} if the auction was deleted
     */
    public static boolean deleteAuctionBySeller(int auctionId, int sellerId) {
        String checkSql =
                "SELECT item_id FROM auctions WHERE id = ? AND seller_id = ?"
                        + " AND (SELECT COUNT(*) FROM bid_transactions bt WHERE bt.auction_id = ?) = 0";
        String delAuction = "DELETE FROM auctions WHERE id = ?";
        String delItem    = "DELETE FROM items WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int itemId;
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, auctionId); ps.setInt(2, sellerId); ps.setInt(3, auctionId);
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next()) { conn.rollback(); return false; }
                    itemId = rs.getInt("item_id");
                }
                try (PreparedStatement ps = conn.prepareStatement(delAuction)) {
                    ps.setInt(1, auctionId); ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(delItem)) {
                    ps.setInt(1, itemId); ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.deleteAuctionBySeller] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.deleteAuctionBySeller] " + e.getMessage());
        }
        return false;
    }

    /**
     * Returns names of finished auctions won by the user that have not yet
     * triggered a win notification. Marks each returned auction as notified.
     */
    public static List<String> getRecentlyWonNames(int userId) {
        String selectSql =
                """
                SELECT a.id, i.name
                FROM auctions a
                JOIN items i ON i.id = a.item_id
                WHERE a.status = 'FINISHED'
                  AND a.highest_bidder = ?
                  AND (a.winner_notified IS NULL OR a.winner_notified = FALSE)
                ORDER BY a.end_time DESC
                """;
        String markSql = "UPDATE auctions SET winner_notified = TRUE WHERE id = ?";

        List<String> names = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<Integer> ids = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, userId);
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        ids.add(rs.getInt("id"));
                        names.add(rs.getString("name"));
                    }
                }
                for (int id : ids) {
                    try (PreparedStatement ps = conn.prepareStatement(markSql)) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.getRecentlyWonNames] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.getRecentlyWonNames] " + e.getMessage());
        }
        return names;
    }

    /**
     * Returns names of finished auctions the user bid on but lost, and marks
     * them as notified.
     */
    public static List<String> getRecentlyLostNames(int userId) {
        String selectSql =
                """
                SELECT a.id, i.name
                FROM auctions a
                JOIN items i ON i.id = a.item_id
                JOIN bid_transactions bt ON bt.auction_id = a.id AND bt.bidder_id = ?
                WHERE a.status = 'FINISHED'
                  AND (a.highest_bidder IS NULL OR a.highest_bidder != ?)
                  AND (a.loser_notified IS NULL OR a.loser_notified = FALSE)
                GROUP BY a.id
                ORDER BY a.end_time DESC
                """;
        String markSql = "UPDATE auctions SET loser_notified = TRUE WHERE id = ?";

        List<String> names = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<Integer> ids = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, userId);
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        ids.add(rs.getInt("id"));
                        names.add(rs.getString("name"));
                    }
                }
                for (int id : ids) {
                    try (PreparedStatement ps = conn.prepareStatement(markSql)) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.getRecentlyLostNames] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.getRecentlyLostNames] " + e.getMessage());
        }
        return names;
    }

    // ---------------------------------------------------------------------------
    // Mutations
    // ---------------------------------------------------------------------------

    /**
     * Creates a new auction. Duration is specified in minutes for fine-grained
     * control (minimum 10 minutes).
     *
     * @param name            item name
     * @param description     item description
     * @param category        item category
     * @param startingPrice   opening price
     * @param sellerId        the seller's user ID
     * @param durationMinutes how long the auction runs (≥ 10)
     * @param imagePath       absolute path or relative resource path for the item image
     * @return the new auction's ID, or {@code -1} on failure
     */
    public static int createAuction(
            String name,
            String description,
            String category,
            double startingPrice,
            int sellerId,
            long durationMinutes,
            String imagePath) {

        String insertItem =
                "INSERT INTO items (name, description, category, starting_price, seller_id, image_path)"
                        + " VALUES (?, ?, ?, ?, ?, ?)";
        String insertAuction =
                "INSERT INTO auctions"
                        + " (item_id, seller_id, current_price, status, start_time, end_time)"
                        + " VALUES (?, ?, ?, 'RUNNING', NOW(), DATE_ADD(NOW(), INTERVAL ? MINUTE))";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int itemId;
                try (PreparedStatement ps =
                             conn.prepareStatement(insertItem, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, name);
                    ps.setString(2, description);
                    ps.setString(3, category);
                    ps.setDouble(4, startingPrice);
                    ps.setInt(5, sellerId);
                    ps.setString(6, imagePath);
                    ps.executeUpdate();
                    ResultSet rs = ps.getGeneratedKeys();
                    if (!rs.next()) { conn.rollback(); return -1; }
                    itemId = rs.getInt(1);
                }

                int auctionId;
                try (PreparedStatement ps =
                             conn.prepareStatement(insertAuction, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, itemId);
                    ps.setInt(2, sellerId);
                    ps.setDouble(3, startingPrice);
                    ps.setLong(4, durationMinutes);
                    ps.executeUpdate();
                    ResultSet rs = ps.getGeneratedKeys();
                    if (!rs.next()) { conn.rollback(); return -1; }
                    auctionId = rs.getInt(1);
                }

                conn.commit();
                return auctionId;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.createAuction] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.createAuction] " + e.getMessage());
        }
        return -1;
    }

    /**
     * Ends an auction immediately, paying the seller if there is a winner.
     *
     * @return {@code true} if the auction was successfully ended
     */
    public static boolean endAuction(int auctionId) {
        String getSql =
                "SELECT current_price, highest_bidder, seller_id"
                        + " FROM auctions WHERE id = ? AND status = 'RUNNING'";
        String endSql =
                "UPDATE auctions SET status = 'FINISHED', end_time = NOW() WHERE id = ?";
        String paySeller = "UPDATE users SET balance = balance + ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                double price;
                Integer winner;
                int sellerId;

                try (PreparedStatement ps = conn.prepareStatement(getSql)) {
                    ps.setInt(1, auctionId);
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next()) { conn.rollback(); return false; }
                    price = rs.getDouble("current_price");
                    winner = (Integer) rs.getObject("highest_bidder");
                    sellerId = rs.getInt("seller_id");
                }

                try (PreparedStatement ps = conn.prepareStatement(endSql)) {
                    ps.setInt(1, auctionId);
                    ps.executeUpdate();
                }

                if (winner != null) {
                    try (PreparedStatement ps = conn.prepareStatement(paySeller)) {
                        ps.setDouble(1, price);
                        ps.setInt(2, sellerId);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.endAuction] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.endAuction] " + e.getMessage());
        }
        return false;
    }

    /**
     * Sets expired {@code RUNNING} auctions to {@code FINISHED} and pays their
     * sellers. Called automatically before every list query.
     *
     * @return the number of auctions that were ended
     */
    public static int autoEndExpired() {
        String selectSql =
                "SELECT id, current_price, highest_bidder, seller_id"
                        + " FROM auctions WHERE status = 'RUNNING' AND end_time <= NOW()";
        String endSql = "UPDATE auctions SET status = 'FINISHED' WHERE id = ?";
        String paySeller = "UPDATE users SET balance = balance + ? WHERE id = ?";

        int count = 0;
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<int[]> toEnd = new ArrayList<>();          // [id]
                List<double[]> toPaySeller = new ArrayList<>(); // [price, sellerId]

                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        toEnd.add(new int[]{rs.getInt("id")});
                        Integer winner = (Integer) rs.getObject("highest_bidder");
                        if (winner != null) {
                            toPaySeller.add(
                                    new double[]{rs.getDouble("current_price"), rs.getInt("seller_id")});
                        }
                    }
                }

                for (int[] row : toEnd) {
                    try (PreparedStatement ps = conn.prepareStatement(endSql)) {
                        ps.setInt(1, row[0]);
                        ps.executeUpdate();
                        count++;
                    }
                }

                for (double[] row : toPaySeller) {
                    try (PreparedStatement ps = conn.prepareStatement(paySeller)) {
                        ps.setDouble(1, row[0]);
                        ps.setInt(2, (int) row[1]);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                if (count > 0) {
                    System.out.printf("[AuctionDAO] Auto-ended %d auction(s).%n", count);
                }

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[AuctionDAO.autoEndExpired] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.autoEndExpired] " + e.getMessage());
        }
        return count;
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private static String baseQuery() {
        return """
    SELECT a.id, a.current_price, a.status, a.seller_id,
         a.highest_bidder, a.start_time, a.end_time,
         i.name, i.category, i.description, i.image_path,
         u.username AS seller_name,
         (SELECT COUNT(*) FROM bid_transactions bt WHERE bt.auction_id = a.id)
         AS bid_count,
         DATEDIFF(a.end_time, NOW()) AS days_left
    FROM auctions a
    JOIN items i ON i.id = a.item_id
    JOIN users  u ON u.id = a.seller_id
    """;
    }

    private static List<AuctionItem> byFilter(String where, String param) {
        return queryList(baseQuery() + " WHERE " + where + " ORDER BY a.end_time ASC", param);
    }

    private static List<AuctionItem> queryList(String sql, String param) {
        List<AuctionItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                try {
                    ps.setInt(1, Integer.parseInt(param));
                } catch (NumberFormatException e) {
                    ps.setString(1, param);
                }
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                AuctionItem a = new AuctionItem();
                a.id = rs.getInt("id");
                a.price = rs.getDouble("current_price");
                a.status = rs.getString("status");
                a.sellerId = rs.getInt("seller_id");
                a.highestBidderId = (Integer) rs.getObject("highest_bidder");
                String start = rs.getString("start_time");
                String end = rs.getString("end_time");
                a.startDate = start != null ? start.substring(0, 10) : "";
                a.endDate = end != null ? end.substring(0, 10) : "";
                a.name = rs.getString("name");
                a.category = rs.getString("category");
                a.description = rs.getString("description");
                a.imagePath = rs.getString("image_path");
                a.sellerName = rs.getString("seller_name");
                a.bids = rs.getInt("bid_count");
                a.daysLeft = Math.max(0, rs.getInt("days_left"));
                list.add(a);
            }
        } catch (SQLException e) {
            System.err.println("[AuctionDAO.queryList] " + e.getMessage());
        }
        return list;
    }
}