package com.example.auctionmanagementsystem.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages MySQL database connections for the auction system.
 *
 * <p>Uses a per-call connection model. Callers must close connections via
 * try-with-resources to prevent leaks:
 *
 * <pre>{@code
 * try (Connection conn = DatabaseConnection.getConnection()) {
 *   // execute queries
 * }
 * }</pre>
 */
public final class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://127.0.0.1:3306/auction_system"
                    + "?useSSL=false"
                    + "&serverTimezone=Asia/Ho_Chi_Minh"
                    + "&characterEncoding=UTF-8"
                    + "&allowPublicKeyRetrieval=true";

    private static final String USER = "auction_system";
    private static final String PASSWORD = "Huy2605@@";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Cannot load MySQL JDBC Driver", e);
        }
    }

    private DatabaseConnection() {}

    /**
     * Returns a new connection to the database.
     *
     * @return an open {@link Connection}
     * @throws SQLException if the connection cannot be established
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Tests whether a database connection can be established.
     *
     * @return {@code true} if a connection succeeds
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("[DatabaseConnection] Test failed: " + e.getMessage());
            return false;
        }
    }
}