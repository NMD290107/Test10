package com.example.auctionmanagementsystem.exception;

/**
 * Thrown when a bid amount does not exceed the current highest price.
 */
public class InvalidBidException extends AuctionException {

    public InvalidBidException(double attemptedAmount, double currentPrice) {
        super(
                "Bid rejected: Your amount ("
                        + attemptedAmount
                        + ") must be higher than the current price ("
                        + currentPrice
                        + ").");
    }
}
