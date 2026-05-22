package com.example.auctionmanagementsystem.exception;

/**
 * Thrown when a seller attempts to bid on their own auction.
 */
public class SellerBiddingOwnItemException extends AuctionException {

    public SellerBiddingOwnItemException() {
        super("Sellers cannot bid on their own items.");
    }
}