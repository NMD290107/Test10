package com.example.auctionmanagementsystem.dao;

import com.example.auctionmanagementsystem.config.DatabaseConnection;
import com.example.auctionmanagementsystem.model.Admin;
import com.example.auctionmanagementsystem.model.Bidder;
import com.example.auctionmanagementsystem.model.Seller;
import com.example.auctionmanagementsystem.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Data-access object for the {@code users} and related tables.
 *
 * <p>All methods are static; no instance is required.
 */
public final class UserDAO {

    private UserDAO() {}

    // ---------------------------------------------------------------------------
    // Authentication
    // ---------------------------------------------------------------------------

    /**
     * Attempts to authenticate a user.
     *
     * @param username the login name
     * @param password the plain-text password
     * @return the matching {@link User}, or {@code null} if credentials are wrong
     *     or the account is inactive
     */
    public static User login(String username, String password) {
        String sql =
                "SELECT * FROM users WHERE username = ? AND password = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowToUser(rs);
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.login] " + e.getMessage());
        }
        return null;
    }

    /**
     * Registers a new bidder account.
     *
     * @return {@code true} if the account was created successfully
     */
    public static boolean register(
            String firstName,
            String lastName,
            String username,
            String email,
            String phone,
            String password,
            String address) {
        return insertUser(firstName, lastName, username, email, phone, password, address, "BIDDER");
    }

    /**
     * Registers a new seller account.
     *
     * @return {@code true} if the account was created successfully
     */
    public static boolean registerSeller(
            String firstName,
            String lastName,
            String username,
            String email,
            String phone,
            String password,
            String address) {
        return insertUser(firstName, lastName, username, email, phone, password, address, "SELLER");
    }

    // ---------------------------------------------------------------------------
    // Password reset
    // ---------------------------------------------------------------------------

    /**
     * Returns {@code true} if an active account exists for the given email.
     * Used to validate the forgot-password flow before sending an OTP.
     */
    public static boolean emailExistsForReset(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            return ps.executeQuery().next();
        } catch (SQLException e) {
            System.err.println("[UserDAO.emailExistsForReset] " + e.getMessage());
        }
        return false;
    }

    /**
     * Stores a password-reset OTP, replacing any existing record for the email.
     *
     * @param email     the account email
     * @param code      the six-digit OTP
     * @param expiresAt expiry timestamp in milliseconds since epoch
     * @return {@code true} if the record was saved
     */
    public static boolean saveResetCode(String email, String code, long expiresAt) {
        String deleteSql = "DELETE FROM password_resets WHERE email = ?";
        String insertSql = "INSERT INTO password_resets (email, code, expires_at) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                ps.setString(1, email.trim());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, email.trim());
                ps.setString(2, code);
                ps.setLong(3, expiresAt);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.saveResetCode] " + e.getMessage());
        }
        return false;
    }

    /**
     * Returns {@code true} if the OTP is correct and has not expired.
     *
     * @param email the account email
     * @param code  the OTP submitted by the user
     */
    public static boolean verifyResetCode(String email, String code) {
        String sql =
                "SELECT 1 FROM password_resets WHERE email = ? AND code = ? AND expires_at > ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setString(2, code.trim());
            ps.setLong(3, System.currentTimeMillis());
            return ps.executeQuery().next();
        } catch (SQLException e) {
            System.err.println("[UserDAO.verifyResetCode] " + e.getMessage());
        }
        return false;
    }

    /**
     * Updates the password for the account identified by {@code email}, then
     * deletes the OTP record. Both operations are wrapped in a transaction.
     *
     * @param email       the account email
     * @param code        the OTP to verify before resetting
     * @param newPassword the new plain-text password
     * @return {@code true} if the password was updated
     */
    public static boolean resetPassword(String email, String code, String newPassword) {
        if (!verifyResetCode(email, code)) {
            return false;
        }
        String updateSql = "UPDATE users SET password = ? WHERE email = ?";
        String deleteSql = "DELETE FROM password_resets WHERE email = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, newPassword);
                    ps.setString(2, email.trim());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                    ps.setString(1, email.trim());
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[UserDAO.resetPassword] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.resetPassword] " + e.getMessage());
        }
        return false;
    }

    // ---------------------------------------------------------------------------
    // Profile
    // ---------------------------------------------------------------------------

    /**
     * Updates the user's personal information. The username cannot be changed.
     *
     * @return {@code true} if at least one row was updated
     */
    public static boolean updateProfile(
            int userId, String firstName, String lastName, String email, String phone) {
        String sql =
                "UPDATE users SET first_name = ?, last_name = ?, email = ?, phone = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, firstName.trim());
            ps.setString(2, lastName.trim());
            ps.setString(3, email.trim());
            ps.setString(4, phone.trim());
            ps.setInt(5, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO.updateProfile] " + e.getMessage());
        }
        return false;
    }

    // ---------------------------------------------------------------------------
    // Wallet / deposit
    // ---------------------------------------------------------------------------

    /**
     * Adds {@code amount} to the user's balance and records the transaction.
     *
     * @return the new balance, or {@code -1} on failure
     */
    public static double deposit(int userId, double amount) {
        String updateSql = "UPDATE users SET balance = balance + ? WHERE id = ?";
        String insertSql = "INSERT INTO deposit_transactions (user_id, amount) VALUES (?, ?)";
        String selectSql = "SELECT balance FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setDouble(1, amount);
                    ps.setInt(2, userId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, userId);
                    ps.setDouble(2, amount);
                    ps.executeUpdate();
                }
                double newBalance;
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, userId);
                    ResultSet rs = ps.executeQuery();
                    newBalance = rs.next() ? rs.getDouble("balance") : -1;
                }
                conn.commit();
                return newBalance;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[UserDAO.deposit] Rollback: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.deposit] " + e.getMessage());
        }
        return -1;
    }

    /**
     * Returns the current wallet balance for the given user.
     *
     * @return the balance, or {@code 0.0} if not found
     */
    public static double getBalance(int userId) {
        String sql = "SELECT balance FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getDouble("balance");
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.getBalance] " + e.getMessage());
        }
        return 0.0;
    }

    // ---------------------------------------------------------------------------
    // Activity stats
    // ---------------------------------------------------------------------------

    /**
     * Returns the number of running auctions where this user holds the highest bid.
     */
    public static int getActiveBidsCount(int userId) {
        return countQuery(
                "SELECT COUNT(*) FROM auctions WHERE highest_bidder = ? AND status = 'RUNNING'",
                userId);
    }

    /** Returns the number of auctions created by this user. */
    public static int getListingsCount(int userId) {
        return countQuery("SELECT COUNT(*) FROM auctions WHERE seller_id = ?", userId);
    }

    /** Returns the number of items in this user's watchlist. */
    public static int getWatchlistCount(int userId) {
        return countQuery("SELECT COUNT(*) FROM watchlist WHERE user_id = ?", userId);
    }

    // ---------------------------------------------------------------------------
    // Existence checks
    // ---------------------------------------------------------------------------

    /** Returns {@code true} if the username is already taken. */
    public static boolean usernameExists(String username) {
        return fieldExists("username", username);
    }

    /** Returns {@code true} if the email address is already registered. */
    public static boolean emailExists(String email) {
        return fieldExists("email", email);
    }

    // ---------------------------------------------------------------------------
    // Generic field getter
    // ---------------------------------------------------------------------------

    /**
     * Fetches a single {@code VARCHAR} column value for a user.
     *
     * @param userId the user's database ID
     * @param column the column name (not sanitised — use only with hard-coded values)
     * @return the column value, or an empty string if not found
     */
    public static String getStringField(int userId, String column) {
        String sql = "SELECT " + column + " FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String value = rs.getString(1);
                return value != null ? value : "";
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.getStringField] " + e.getMessage());
        }
        return "";
    }

    // ---------------------------------------------------------------------------
    // CRUD
    // ---------------------------------------------------------------------------

    /**
     * Fetches a user by primary key.
     *
     * @return the {@link User}, or {@code null} if not found
     */
    public static User selectById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowToUser(rs);
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.selectById] " + e.getMessage());
        }
        return null;
    }

    /**
     * Soft-deletes a user by setting {@code is_active = FALSE}.
     *
     * @return {@code true} if a row was updated
     */
    public static boolean delete(int id) {
        String sql = "UPDATE users SET is_active = FALSE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO.delete] " + e.getMessage());
        }
        return false;
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    /**
     * Inserts a new user row with the given role.
     * Returns {@code false} without touching the DB if the username or email
     * already exists.
     */
    private static boolean insertUser(
            String firstName,
            String lastName,
            String username,
            String email,
            String phone,
            String password,
            String address,
            String role) {
        if (usernameExists(username) || emailExists(email)) {
            return false;
        }
        String sql =
                "INSERT INTO users"
                        + " (first_name, last_name, username, email, phone, password, address,"
                        + "  role, balance, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0.0, TRUE)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, firstName.trim());
            ps.setString(2, lastName.trim());
            ps.setString(3, username.trim());
            ps.setString(4, email.trim());
            ps.setString(5, phone.trim());
            ps.setString(6, password);
            ps.setString(7, address != null ? address.trim() : "");
            ps.setString(8, role);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO.insertUser] " + e.getMessage());
        }
        return false;
    }

    private static int countQuery(String sql, int userId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO.countQuery] " + e.getMessage());
        }
        return 0;
    }

    private static boolean fieldExists(String column, String value) {
        String sql = "SELECT 1 FROM users WHERE " + column + " = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value.trim());
            return ps.executeQuery().next();
        } catch (SQLException e) {
            System.err.println("[UserDAO.fieldExists] " + e.getMessage());
        }
        return false;
    }

    private static User mapRowToUser(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        User user =
                switch (role) {
                    case "SELLER" -> {
                        Seller s = new Seller();
                        s.setStoreName(rs.getString("store_name"));
                        s.setRating(rs.getDouble("rating"));
                        yield s;
                    }
                    case "ADMIN" -> {
                        Admin a = new Admin();
                        a.setAccessLevel(rs.getString("access_level"));
                        yield a;
                    }
                    default -> {
                        Bidder b = new Bidder();
                        b.setBalance(rs.getDouble("balance"));
                        yield b;
                    }
                };
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setEmail(rs.getString("email"));
        user.setActive(rs.getBoolean("is_active"));
        return user;
    }
}