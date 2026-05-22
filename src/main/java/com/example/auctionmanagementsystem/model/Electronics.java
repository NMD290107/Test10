package com.example.auctionmanagementsystem.model;

/** An electronic device listed for auction. */
public class Electronics extends Item {

    private final String brand;
    private final int    warrantyMonths;

    public Electronics(String id, String name, String description,
                       double startingPrice, String brand, int warrantyMonths) {
        super(id, name, description, startingPrice);
        this.brand          = brand;
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getCategoryDetails() {
        return String.format("Brand: %s | Warranty: %d months", brand, warrantyMonths);
    }
}