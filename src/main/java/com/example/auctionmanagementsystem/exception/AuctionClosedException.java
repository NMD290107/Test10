package com.example.auctionmanagementsystem.exception;

/**
 * Thrown when a bid is attempted on an auction that is no longer active.
 */
public class AuctionClosedException extends AuctionException {

    public AuctionClosedException() {
        super("Action denied: This auction has already ended or is not active.");
    }
}