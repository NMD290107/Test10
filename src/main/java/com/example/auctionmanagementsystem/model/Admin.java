package com.example.auctionmanagementsystem.model;

/**
 * Represents an administrator account.
 *
 * <p>Admins have full access to the platform management features including
 * ending auctions, banning users, and viewing analytics.
 */
public class Admin extends User {

    private String accessLevel;

    /** No-arg constructor required by JDBC mapping in {@code UserDAO}. */
    public Admin() {
        super();
    }

    /**
     * Creates an admin with full credentials (used during registration).
     *
     * @param username    the login name
     * @param password    the plain-text password
     * @param email       the email address
     * @param accessLevel the access level (e.g. {@code "FULL"})
     */
    public Admin(String username, String password, String email, String accessLevel) {
        super(username, password, email);
        this.accessLevel = accessLevel;
    }

    /**
     * Creates an admin from a database record (used by {@code UserDAO.login()}).
     * Access level defaults to {@code "FULL"} and can be updated after construction.
     *
     * @param id       the database primary key
     * @param username the login name
     * @param email    the email address
     */
    public Admin(int id, String username, String email) {
        super(id, username, email);
        this.accessLevel = "FULL";
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    public String getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(String accessLevel) {
        this.accessLevel = accessLevel;
    }

    // ---------------------------------------------------------------------------
    // Polymorphism
    // ---------------------------------------------------------------------------

    @Override
    public void printInfo() {
        System.out.printf(
                "[Admin] ID: %d | Username: %s | Access Level: %s%n",
                getId(), getUsername(), accessLevel);
    }
}