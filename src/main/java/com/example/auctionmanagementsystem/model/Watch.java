package com.example.auctionmanagementsystem.model;

/** A watch listed for auction. */
public class Watch extends Item {

    private final String brand;
    private final String movement;

    public Watch(String id, String name, String description,
                 double startingPrice, String brand, String movement) {
        super(id, name, description, startingPrice);
        this.brand    = brand;
        this.movement = movement;
    }

    @Override
    public String getCategoryDetails() {
        return String.format("Brand: %s | Movement: %s", brand, movement);
    }
}