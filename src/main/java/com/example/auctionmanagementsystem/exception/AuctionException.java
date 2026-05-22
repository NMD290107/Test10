package com.example.auctionmanagementsystem.exception;

/**
 * Base class for all auction domain exceptions.
 *
 * <p>Extend this class for specific business rule violations (e.g. invalid
 * bid, closed auction). Using a common base allows callers to catch all
 * auction-related errors with a single {@code catch (AuctionException e)}.
 */
public class AuctionException extends RuntimeException {

    public AuctionException(String message) {
        super(message);
    }
}