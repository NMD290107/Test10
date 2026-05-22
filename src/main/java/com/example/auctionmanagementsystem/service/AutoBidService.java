package com.example.auctionmanagementsystem.service;

import com.example.auctionmanagementsystem.model.Auction;
import com.example.auctionmanagementsystem.model.AutoBid;
import com.example.auctionmanagementsystem.model.BidTransaction;
import com.example.auctionmanagementsystem.model.User;
import java.util.List;

/**
 * Processes registered auto-bids after a manual bid is placed.
 *
 * <p>Auto-bids are sorted by registration time (earliest first) to ensure
 * fair priority. The service loops until no auto-bid can raise the price
 * further without exceeding its configured maximum.
 *
 * <p>Called by {@link BiddingService} after each successful manual bid.
 */
public final class AutoBidService {

    /**
     * Runs the auto-bid loop on the given auction's in-memory state.
     *
     * @param auction the auction whose auto-bids should be processed
     */
    public void processAutoBids(Auction auction) {
        List<AutoBid> autoBids = auction.getHisAutoBid();

        // Earlier registrations get priority
        autoBids.sort((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()));

        boolean updated = true;
        while (updated) {
            updated = false;
            for (AutoBid auto : autoBids) {
                User user = auto.getUser();

                // Skip if this user is already leading
                if (user.equals(auction.getHighestBidder())) {
                    continue;
                }

                double nextBid = auction.getCurrentPrice() + auto.getIncrement();

                if (nextBid <= auto.getMaxBid()) {
                    auction.setCurrentPrice(nextBid);
                    auction.setHighestBidder(user);
                    // ✅ uses getUser() / getAmount() — fixed from original user() / amount()
                    auction.addBid(new BidTransaction(user, nextBid));
                    updated = true;
                }
            }
        }
    }
}