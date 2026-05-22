package com.example.auctionmanagementsystem.model;

/**
 * Abstract base for all auctionable item types.
 *
 * <p>Concrete subclasses (e.g. {@link Electronics}, {@link }, {@link Vehicle})
 * must implement {@link #getCategoryDetails()} to return category-specific
 * attributes as a formatted string (Polymorphism).
 */
public abstract class Item {

    private String id;
    private String name;
    private String description;
    private double startingPrice;

    protected Item() {}

    /**
     * Creates an item with all required attributes.
     *
     * @param id           the item identifier
     * @param name         the display name
     * @param description  a short description
     * @param startingPrice the opening bid price (must be ≥ 0)
     * @throws IllegalArgumentException if {@code startingPrice} is negative
     */
    public Item(String id, String name, String description, double startingPrice) {
        if (startingPrice < 0) {
            throw new IllegalArgumentException("Starting price must be >= 0.");
        }
        this.id           = id;
        this.name         = name;
        this.description  = description;
        this.startingPrice = startingPrice;
    }

    // ---------------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------------

    public String getId()            { return id; }
    public String getName()          { return name; }
    public String getDescription()   { return description; }
    public double getStartingPrice() { return startingPrice; }

    public void setName(String name)                  { this.name = name; }
    public void setDescription(String description)    { this.description = description; }

    // ---------------------------------------------------------------------------
    // Polymorphism
    // ---------------------------------------------------------------------------

    /**
     * Returns a formatted string describing category-specific attributes
     * (e.g. brand and warranty months for electronics).
     */
    public abstract String getCategoryDetails();
}