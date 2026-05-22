package com.example.auctionmanagementsystem.dao;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data-access object for auction comments. */
public final class CommentDAO {

    private CommentDAO() {}

    // ---------------------------------------------------------------------------
    // DTO
    // ---------------------------------------------------------------------------

    /** Projection for a single comment. */
    public static class CommentItem {
        public final int id;
        public final String username;
        public final String content;
        public final String timeAgo;

        public CommentItem(int id, String username, String content, String timeAgo) {
            this.id = id;
            this.username = username;
            this.content = content;
            this.timeAgo = timeAgo;
        }
    }

    // ---------------------------------------------------------------------------
    // Queries
    // ---------------------------------------------------------------------------

    /**
     * Returns the most recent 50 comments for an auction, newest first.
     *
     * @param auctionId the auction to query
     * @return list of comment projections with relative timestamps
     */
    public static List<CommentItem> getComments(int auctionId) {
        String sql =
                """
                SELECT c.id, u.username, c.content,
                       TIMESTAMPDIFF(MINUTE, c.created_at, NOW()) AS mins_ago
                FROM comments c
                JOIN users u ON u.id = c.user_id
                WHERE c.auction_id = ?
                ORDER BY c.created_at DESC
                LIMIT 50
                """;
        List<CommentItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(
                        new CommentItem(
                                rs.getInt("id"),
                                rs.getString("username"),
                                rs.getString("content"),
                                formatTimeAgo(rs.getInt("mins_ago"))));
            }
        } catch (SQLException e) {
            System.err.println("[CommentDAO.getComments] " + e.getMessage());
        }
        return list;
    }

    // ---------------------------------------------------------------------------
    // Mutations
    // ---------------------------------------------------------------------------

    /**
     * Posts a comment on an auction.
     *
     * @param auctionId the auction to comment on
     * @param userId    the commenter's user ID
     * @param content   the comment text (will be trimmed)
     * @return {@code true} if the comment was saved
     */
    public static boolean postComment(int auctionId, int userId, String content) {
        String sql = "INSERT INTO comments (auction_id, user_id, content) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, auctionId);
            ps.setInt(2, userId);
            ps.setString(3, content.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[CommentDAO.postComment] " + e.getMessage());
        }
        return false;
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private static String formatTimeAgo(int minutes) {
        if (minutes < 1)    return "Just now";
        if (minutes < 60)   return minutes + "m ago";
        if (minutes < 1440) return (minutes / 60) + "h ago";
        return (minutes / 1440) + "d ago";
    }
}