package com.example.auctionmanagementsystem.model;

/** A jewelry item listed for auction (rings, necklaces, bracelets, etc.). */
public class Jewelry extends Item {

    private final String material;
    private final String gemstone;

    public Jewelry(String id, String name, String description,
                   double startingPrice, String material, String gemstone) {
        super(id, name, description, startingPrice);
        this.material = material;
        this.gemstone = gemstone;
    }

    @Override
    public String getCategoryDetails() {
        return String.format("Material: %s | Gemstone: %s", material, gemstone);
    }
}