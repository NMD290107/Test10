package com.example.auctionmanagementsystem.model;

/** A fine art piece listed for auction. */
public class FineArt extends Item {

    private final String artist;
    private final String medium;

    public FineArt(String id, String name, String description,
                   double startingPrice, String artist, String medium) {
        super(id, name, description, startingPrice);
        this.artist = artist;
        this.medium = medium;
    }

    @Override
    public String getCategoryDetails() {
        return String.format("Artist: %s | Medium: %s", artist, medium);
    }
}