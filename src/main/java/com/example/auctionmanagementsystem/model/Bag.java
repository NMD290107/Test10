    package com.example.auctionmanagementsystem.model;

    /** A luxury bag listed for auction. */
    public class Bag extends Item {

        private final String brand;
        private final String material;

        public Bag(String id, String name, String description,
                   double startingPrice, String brand, String material) {
            super(id, name, description, startingPrice);
            this.brand    = brand;
            this.material = material;
        }

        @Override
        public String getCategoryDetails() {
            return String.format("Brand: %s | Material: %s", brand, material);
        }
    }