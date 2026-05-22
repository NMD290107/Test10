package com.example.auctionmanagementsystem.exception;

/**
 * Thrown when a referenced user account cannot be found in the system.
 */
public class UserNotFoundException extends AuctionException {

    public UserNotFoundException() {
        super("Access denied: User could not be found in the system.");
    }
}
