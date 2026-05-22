package com.example.auctionmanagementsystem.model;

/**
 * A user who lists items for auction.
 */
public class Seller extends User {

    private String storeName;
    private double rating;

    public Seller() {
        super();
    }

    public Seller(String username, String password, String email, String storeName) {
        super(username, password, email);
        this.storeName = storeName;
        this.rating    = 0.0;
    }

    public Seller(int id, String username, String email) {
        super(id, username, email);
        this.storeName = "";
        this.rating    = 0.0;
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    public String getStoreName()               { return storeName; }
    public void   setStoreName(String name)    { this.storeName = name; }

    public double getRating()                  { return rating; }
    public void   setRating(double rating)     { this.rating = rating; }

    // ---------------------------------------------------------------------------
    // Polymorphism
    // ---------------------------------------------------------------------------

    @Override
    public void printInfo() {
        System.out.printf(
                "[Seller] ID: %d | Username: %s | Store: %s | Rating: %.1f/5.0%n",
                getId(), getUsername(), storeName, rating);
    }
}