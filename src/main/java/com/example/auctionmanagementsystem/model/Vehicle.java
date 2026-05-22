package com.example.auctionmanagementsystem.model;

/** A vehicle listed for auction. */
public class Vehicle extends Item {

    private final int    year;
    private final double mileage;

    public Vehicle(String id, String name, String description,
                   double startingPrice, int year, double mileage) {
        super(id, name, description, startingPrice);
        this.year    = year;
        this.mileage = mileage;
    }

    @Override
    public String getCategoryDetails() {
        return String.format("Year: %d | Mileage: %.1f km", year, mileage);
    }
}