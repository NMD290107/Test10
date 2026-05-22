package com.example.auctionmanagementsystem.model;

/** A miscellaneous item that does not fit other categories. */
public class OtherItem extends Item {

    private final String details;

    public OtherItem(String id, String name, String description,
                     double startingPrice, String details) {
        super(id, name, description, startingPrice);
        this.details = details;
    }

    @Override
    public String getCategoryDetails() {
        return details != null && !details.isEmpty() ? details : "Other";
    }
}