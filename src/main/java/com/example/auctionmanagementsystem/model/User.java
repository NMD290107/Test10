package com.example.auctionmanagementsystem.model;

/**
 * Abstract base for all user roles (Bidder, Seller, Admin).
 *
 * <p>Subclasses must implement {@link #printInfo()} to provide a
 * role-specific summary (Polymorphism).
 */
public abstract class User extends Entity {

    protected String  username;
    protected String  password;
    protected String  email;
    protected boolean isActive;

    protected User() {
        super();
    }

    /** Creates a user from a sign-up form. */
    public User(String username, String password, String email) {
        super();
        this.username = username;
        this.password = password;
        this.email    = email;
        this.isActive = true;
    }

    /**
     * Creates a user from a database record.
     * Password is intentionally omitted to prevent leaking credentials outside the DAO.
     *
     * @param id       the database primary key
     * @param username the login name
     * @param email    the email address
     */
    public User(int id, String username, String email) {
        super();
        setId(id);
        this.username = username;
        this.email    = email;
        this.isActive = true;
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    public String  getUsername()               { return username; }
    public void    setUsername(String username) { this.username = username; }

    public String  getPassword()               { return password; }
    public void    setPassword(String password) { this.password = password; }

    public String  getEmail()              { return email; }
    public void    setEmail(String email)  { this.email = email; }

    public boolean isActive()                  { return isActive; }
    public void    setActive(boolean active)   { this.isActive = active; }

    // ---------------------------------------------------------------------------
    // Polymorphism
    // ---------------------------------------------------------------------------

    /** Prints a role-specific summary to standard output. */
    public abstract void printInfo();
}