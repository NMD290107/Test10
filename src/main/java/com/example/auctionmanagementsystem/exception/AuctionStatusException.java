package com.example.auctionmanagementsystem.exception;


public class AuctionStatusException extends AuctionException {

    public AuctionStatusException(String status) {
        super("Action denied: Auction is currently in " + status + " state.");
    }
}