package com.example.auctionmanagementsystem.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;


public class Auction {

    private int id;           // DB primary key
    private int sellerId;     // FK to users.id
    private String idAuction; // legacy string ID (kept for backward compat)

    private Item item;
    private double currentPrice;
    private User highestBidder;
    private AuctionStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private final List<BidTransaction> historyBid = new ArrayList<>();
    private final List<AutoBid> hisAutoBid = new ArrayList<>();
    private final ReentrantLock lock = new ReentrantLock();

    // ---------------------------------------------------------------------------
    // Getters / setters
    // ---------------------------------------------------------------------------

    public int getId()               { return id; }
    public void setId(int id)        { this.id = id; }

    public int getSellerId()               { return sellerId; }
    public void setSellerId(int sellerId)  { this.sellerId = sellerId; }

    public String getIdAuction()                  { return idAuction; }
    public void   setIdAuction(String idAuction)  { this.idAuction = idAuction; }

    public Item getItem()            { return item; }
    public void setItem(Item item)   { this.item = item; }

    public double getCurrentPrice()               { return currentPrice; }
    public void   setCurrentPrice(double price)   { this.currentPrice = price; }

    public User getHighestBidder()                    { return highestBidder; }
    public void setHighestBidder(User highestBidder)  { this.highestBidder = highestBidder; }

    public AuctionStatus getStatus()                { return status; }
    public void          setStatus(AuctionStatus s) { this.status = s; }

    public LocalDateTime getStartTime()               { return startTime; }
    public void          setStartTime(LocalDateTime t){ this.startTime = t; }

    public LocalDateTime getEndTime()               { return endTime; }
    public void          setEndTime(LocalDateTime t){ this.endTime = t; }

    public List<BidTransaction> getHistoryBid()  { return historyBid; }
    public List<AutoBid>        getHisAutoBid()  { return hisAutoBid; }
    public ReentrantLock        getLock()         { return lock; }

    // ---------------------------------------------------------------------------
    // Domain logic
    // ---------------------------------------------------------------------------

    /**
     * Returns {@code true} if this auction is currently accepting bids.
     * An auction is open only when its status is {@link AuctionStatus#RUNNING}.
     */
    public boolean isOpen() {
        return status == AuctionStatus.RUNNING;
    }

    /**
     * Records a bid in the in-memory bid history.
     *
     * @param bid the bid transaction to record
     */
    public void addBid(BidTransaction bid) {
        historyBid.add(bid);
    }

    /**
     * Registers an auto-bid for this auction.
     *
     * @param autoBid the auto-bid configuration to add
     */
    public void addAutoBid(AutoBid autoBid) {
        hisAutoBid.add(autoBid);
    }
}