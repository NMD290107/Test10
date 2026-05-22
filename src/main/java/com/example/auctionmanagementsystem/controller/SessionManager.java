package com.example.auctionmanagementsystem.controller;

/**
 * Singleton that holds the currently logged-in user's session data.
 *
 * <p>Call {@link #login} after a successful authentication and {@link #logout}
 * when the user signs out.
 */
public final class SessionManager {

    private static SessionManager instance;

    private int userId;
    private String username;
    private String email;
    private String phone;
    private String firstName;
    private String lastName;
    private String role;

    private SessionManager() {}

    /** Returns the singleton instance. */
    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    // ---------------------------------------------------------------------------
    // Session lifecycle
    // ---------------------------------------------------------------------------

    /**
     * Stores session data after a successful login.
     *
     * @param userId    the authenticated user's database ID
     * @param username  the user's login name
     * @param email     the user's email address
     * @param phone     the user's phone number (may be {@code null})
     * @param firstName the user's first name (may be {@code null})
     * @param lastName  the user's last name (may be {@code null})
     * @param role      one of {@code "BIDDER"}, {@code "SELLER"}, {@code "ADMIN"}
     */
    public void login(
            int userId,
            String username,
            String email,
            String phone,
            String firstName,
            String lastName,
            String role) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.phone = nullToEmpty(phone);
        this.firstName = nullToEmpty(firstName);
        this.lastName = nullToEmpty(lastName);
        this.role = role != null ? role : "BIDDER";
    }

    /** Clears all session data. */
    public void logout() {
        userId = 0;
        username = null;
        email = null;
        phone = null;
        firstName = null;
        lastName = null;
        role = null;
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    /** Returns {@code true} if a user is currently logged in. */
    public boolean isLoggedIn() {
        return username != null;
    }

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return nullToEmpty(phone);
    }

    public String getFirstName() {
        return nullToEmpty(firstName);
    }

    public String getLastName() {
        return nullToEmpty(lastName);
    }

    /** Returns the full name, or an empty string if both parts are absent. */
    public String getFullName() {
        return (getFirstName() + " " + getLastName()).trim();
    }

    public String getRole() {
        return role != null ? role : "BIDDER";
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public boolean isSeller() {
        return "SELLER".equalsIgnoreCase(role);
    }

    public boolean isBidder() {
        return "BIDDER".equalsIgnoreCase(role);
    }

    // ---------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}