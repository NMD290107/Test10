package com.example.auctionmanagementsystem.model;

/**
 * Abstract base for all persistable domain objects.
 *
 * <p>Holds the database primary key. An {@code id} of {@code 0} means the
 * object has not yet been saved to the database.
 */
public abstract class Entity {

    protected int id;

    protected Entity() {
        this.id = 0;
    }

    public int getId() { return id; }

    /** Sets the ID after the database generates it. */
    public void setId(int id) { this.id = id; }
}