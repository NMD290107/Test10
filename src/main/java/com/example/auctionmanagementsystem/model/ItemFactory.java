package com.example.auctionmanagementsystem.model;

import java.util.Map;

/**
 * Factory that creates concrete {@link Item} instances based on UI category strings.
 *
 * <p>Supported categories (matching the auction-list filter bar):
 * <ul>
 *   <li>{@code "Jewelry"}
 *   <li>{@code "Watches"}
 *   <li>{@code "Bags"}
 *   <li>{@code "Fine Art"}
 *   <li>{@code "Cars"}
 *   <li>{@code "Electronics"}
 *   <li>{@code "Others"}
 * </ul>
 *
 * <p>Implements the <strong>Factory Method</strong> design pattern.
 */
public final class ItemFactory {

    /** All supported category strings — must match UI combo box values. */
    public static final String[] CATEGORIES = {
            "Jewelry", "Watches", "Bags", "Fine Art", "Cars", "Electronics", "Others"
    };

    private ItemFactory() {}

    /**
     * Creates an {@link Item} of the appropriate subtype.
     *
     * @param category   the UI category string (case-insensitive)
     * @param id         the item identifier
     * @param name       the display name
     * @param description a short description
     * @param startingPrice the opening bid price
     * @param attributes category-specific attributes (must not be {@code null})
     * @return a fully initialised {@link Item} subclass instance
     */
    public static Item createItem(
            String category,
            String id,
            String name,
            String description,
            double startingPrice,
            Map<String, String> attributes) {

        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category must not be empty.");
        }
        if (attributes == null) {
            throw new IllegalArgumentException("Attributes map must not be null.");
        }

        return switch (category.trim()) {
            case "Jewelry" -> new Jewelry(
                    id, name, description, startingPrice,
                    attributes.getOrDefault("material", "Unknown"),
                    attributes.getOrDefault("gemstone", "Unknown"));

            case "Watches" -> new Watch(
                    id, name, description, startingPrice,
                    attributes.getOrDefault("brand",    "Unknown"),
                    attributes.getOrDefault("movement", "Unknown"));

            case "Bags" -> new Bag(
                    id, name, description, startingPrice,
                    attributes.getOrDefault("brand",    "Unknown"),
                    attributes.getOrDefault("material", "Unknown"));

            case "Fine Art" -> new FineArt(
                    id, name, description, startingPrice,
                    attributes.getOrDefault("artist", "Unknown"),
                    attributes.getOrDefault("medium", "Unknown"));

            case "Cars" -> new Vehicle(
                    id, name, description, startingPrice,
                    parseInt(attributes.getOrDefault("year",    "0")),
                    parseDouble(attributes.getOrDefault("mileage", "0.0")));

            case "Electronics" -> new Electronics(
                    id, name, description, startingPrice,
                    attributes.getOrDefault("brand",    "Unknown"),
                    parseInt(attributes.getOrDefault("warranty", "0")));

            case "Others" -> new OtherItem(
                    id, name, description, startingPrice,
                    attributes.getOrDefault("details", ""));

            default -> throw new IllegalArgumentException(
                    "Unsupported category: " + category);
        };
    }

    private static int parseInt(String value) {
        try { return Integer.parseInt(value.trim()); }
        catch (NumberFormatException e) { return 0; }
    }

    private static double parseDouble(String value) {
        try { return Double.parseDouble(value.trim()); }
        catch (NumberFormatException e) { return 0.0; }
    }
}