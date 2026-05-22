package com.example.auctionmanagementsystem.model;

/**
 * A user who participates in auctions by placing bids.
 */
public class Bidder extends User {

    private double balance;

    public Bidder() {
        super();
    }

    public Bidder(String username, String password, String email, double initialBalance) {
        super(username, password, email);
        this.balance = initialBalance;
    }

    public Bidder(int id, String username, String email) {
        super(id, username, email);
        this.balance = 0.0;
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    public double getBalance()             { return balance; }
    public void   setBalance(double balance) { this.balance = balance; }

    // ---------------------------------------------------------------------------
    // Domain logic
    // ---------------------------------------------------------------------------

    /**
     * Deducts {@code amount} from the balance if sufficient funds are available.
     *
     * @param amount the amount to deduct (must be positive)
     * @return {@code true} if the deduction succeeded
     */
    public boolean deductBalance(double amount) {
        if (amount > 0 && this.balance >= amount) {
            this.balance -= amount;
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------------------
    // Polymorphism
    // ---------------------------------------------------------------------------

    @Override
    public void printInfo() {
        System.out.printf(
                "[Bidder] ID: %d | Username: %s | Email: %s | Balance: $%.2f%n",
                getId(), getUsername(), getEmail(), balance);
    }
}