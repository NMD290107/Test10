package com.example.auctionmanagementsystem.exception;

/**
 * Thrown when a user attempts an action they are not permitted to perform.
 */
public class UnauthorizedActionException extends AuctionException {

    public UnauthorizedActionException() {
        super("You are not allowed to perform this action.");
    }
}
