package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AuctionDAO;
import com.example.auctionmanagementsystem.dao.BidDAO;
import com.example.auctionmanagementsystem.dao.BidDAO.BidResult;
import com.example.auctionmanagementsystem.dao.CommentDAO;
import com.example.auctionmanagementsystem.dao.UserDAO;
import com.example.auctionmanagementsystem.dao.WatchlistDAO;
import com.example.auctionmanagementsystem.observer.AuctionNotifier;
import com.example.auctionmanagementsystem.observer.Observer;
import com.example.auctionmanagementsystem.service.AuctionRealtimeService;
import com.example.auctionmanagementsystem.service.BiddingService;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXScrollPane;
import io.github.palexdev.materialfx.controls.MFXTextField;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Controller for the auction-detail popup ({@code auction_detail.fxml}).
 */
public class AuctionDetailController {

    // ---------------------------------------------------------------------------
    // FXML fields
    // ---------------------------------------------------------------------------

    @FXML private ImageView     image;
    @FXML private Label         titleLabel;
    @FXML private Label         priceLabel;
    @FXML private Label         totalBidsLabel;
    @FXML private Label         startLabel;
    @FXML private Label         endLabel;
    @FXML private Label         countdownLabel;
    @FXML private Label         categoryLabel;
    @FXML private Label         activeLabel;
    @FXML private Label         popularNowLabel;
    @FXML private Label         userLabel;
    @FXML private Label         descriptionLabel;
    @FXML private Label         winnerLabel;
    @FXML private Label         bidValidationLabel;

    @FXML private MFXTextField  bidField;
    @FXML private MFXButton     placeBidButton;
    @FXML private MFXButton     endnowButton;
    @FXML private MFXButton     watchlistButton;

    @FXML private MFXTextField  commentField;
    @FXML private MFXButton     commentPostButton;
    @FXML private MFXScrollPane commentsPane;
    @FXML private MFXScrollPane bidHistoryPane;
    @FXML private ImageView     closeButton;

    // ---------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------

    private int                   currentAuctionId;
    private AuctionDAO.AuctionItem currentAuction;
    private Observer               realtimeObserver;

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        if (bidValidationLabel != null) bidValidationLabel.setText("");
        if (winnerLabel        != null) { winnerLabel.setText(""); winnerLabel.setVisible(false); winnerLabel.setManaged(false); }
        if (endnowButton       != null) { endnowButton.setVisible(false); endnowButton.setManaged(false); }
        if (watchlistButton    != null) watchlistButton.setText("☆ Watchlist");

        if (placeBidButton    != null) placeBidButton.setOnAction(e    -> handlePlaceBid());
        if (endnowButton      != null) endnowButton.setOnAction(e      -> handleEndNow());
        if (commentPostButton != null) commentPostButton.setOnAction(e -> handlePostComment());
        if (watchlistButton   != null) watchlistButton.setOnAction(e   -> handleToggleWatchlist());
        if (closeButton       != null) closeButton.setOnMouseClicked(this::handleClose);
    }

    // ---------------------------------------------------------------------------
    // Load
    // ---------------------------------------------------------------------------

    public void loadAuction(int auctionId) {
        this.currentAuctionId = auctionId;

        Task<AuctionDAO.AuctionItem> task = new Task<>() {
            @Override
            protected AuctionDAO.AuctionItem call() {
                return AuctionDAO.getById(auctionId);
            }
        };

        task.setOnSucceeded(e -> {
            currentAuction = task.getValue();
            Platform.runLater(() -> {
                if (currentAuction != null) {
                    renderAuction(currentAuction);
                    loadComments();
                    loadBidHistory();
                    updateWatchlistButton();
                } else {
                    setText(titleLabel, "Không tìm thấy auction.");
                }
            });
        });

        task.setOnFailed(e -> {
            if (task.getException() != null) task.getException().printStackTrace();
            Platform.runLater(() -> setText(titleLabel, "Lỗi tải dữ liệu."));
        });

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------------------
    // Render
    // ---------------------------------------------------------------------------

    private void renderAuction(AuctionDAO.AuctionItem a) {
        setText(titleLabel,       a.name        != null ? a.name        : "---");
        setText(priceLabel,       String.format("%,.2f USD", a.price));
        setText(totalBidsLabel,   String.valueOf(a.bids));
        setText(startLabel,       a.startDate   != null ? a.startDate   : "---");
        setText(endLabel,         a.endDate     != null ? a.endDate     : "---");
        setText(categoryLabel,    a.category    != null ? a.category    : "---");
        setText(activeLabel,      "RUNNING".equals(a.status) ? "Active" : a.status);
        setText(popularNowLabel,  a.bids > 10 ? "Popular Now" : "");
        setText(userLabel,        a.sellerName  != null ? a.sellerName  : "---");
        setText(descriptionLabel, a.description != null && !a.description.isEmpty()
                ? a.description : "No description.");

        loadImage(a.imagePath);

        if (endnowButton != null) {
            int userId = SessionManager.getInstance().getUserId();
            boolean canEnd = SessionManager.getInstance().isAdmin() || userId == a.sellerId;
            endnowButton.setVisible(canEnd && "RUNNING".equals(a.status));
            endnowButton.setManaged(canEnd && "RUNNING".equals(a.status));
        }

        if ("RUNNING".equals(a.status)) {
            startRealtimeWatch(a);
        } else {
            hideBidForm();
            renderResultBanner(a);
        }
    }

    private void hideBidForm() {
        if (placeBidButton != null) { placeBidButton.setDisable(true); placeBidButton.setVisible(false); }
        if (bidField       != null) bidField.setVisible(false);
        if (countdownLabel != null) { countdownLabel.setText("⏰ Đã kết thúc"); countdownLabel.setStyle("-fx-text-fill: #FF6B6B;"); }
    }

    /**
     * Hiển thị banner kết quả cho người đặt giá NGAY KHI auction kết thúc
     * hoặc khi reload lại auction đã kết thúc.
     */
    private void renderResultBanner(AuctionDAO.AuctionItem a) {
        if (winnerLabel == null) return;
        int userId = SessionManager.getInstance().getUserId();

        String text;
        String style;

        if (a.highestBidderId == null) {
            // Không có ai bid
            text  = "Auction đã kết thúc — Không có lượt đặt giá nào.";
            style = "-fx-text-fill: rgba(168,164,156,0.7); -fx-font-size: 14px;"
                    + "-fx-background-color: rgba(255,255,255,0.04);"
                    + "-fx-background-radius: 8px; -fx-padding: 12px 16px;";
        } else if (a.highestBidderId == userId) {
            // ✅ User này THẮNG — hiện ngay sau khi đặt giá thành công
            text  = "🏆  Chúc mừng! Bạn đã thắng với giá " + String.format("%,.2f USD", a.price);
            style = "-fx-text-fill: #0D1018; -fx-font-size: 15px; -fx-font-weight: bold;"
                    + "-fx-font-family: Georgia;"
                    + "-fx-background-color: linear-gradient(to right, #D4A83A, #F0C060);"
                    + "-fx-background-radius: 10px; -fx-padding: 14px 20px;";
        } else if (userId == a.sellerId) {
            // ✅ User là người BÁN — hiện thông báo đã nhận tiền
            text  = "✅  Sản phẩm của bạn đã được bán thành công! Tiền đã được cộng vào ví.";
            style = "-fx-text-fill: #3DBA7F; -fx-font-size: 14px; -fx-font-weight: bold;"
                    + "-fx-background-color: rgba(61,186,127,0.10);"
                    + "-fx-background-radius: 8px; -fx-padding: 12px 16px;";
        } else {
            // ✅ User đã bid nhưng THUA
            text  = "😔  Rất tiếc! Bạn đã không thắng auction này.";
            style = "-fx-text-fill: #FF6B6B; -fx-font-size: 14px; -fx-font-weight: bold;"
                    + "-fx-background-color: rgba(255,107,107,0.10);"
                    + "-fx-background-radius: 8px; -fx-padding: 12px 16px;";
        }

        winnerLabel.setText(text);
        winnerLabel.setStyle(style);
        winnerLabel.setWrapText(true);
        winnerLabel.setManaged(true);
        winnerLabel.setVisible(true);
    }

    // ---------------------------------------------------------------------------
    // Real-time
    // ---------------------------------------------------------------------------

    private void startRealtimeWatch(AuctionDAO.AuctionItem a) {
        try {
            LocalDateTime endDateTime = LocalDateTime.parse(a.endDate + "T23:59:59");
            long epochSec = endDateTime.atZone(ZoneId.systemDefault()).toEpochSecond();
            AuctionRealtimeService.getInstance().watchAuction(a.id, a.price, a.bids, epochSec);
        } catch (Exception e) {
            System.err.println("[Detail] Cannot parse endDate: " + a.endDate);
        }

        if (realtimeObserver != null) {
            AuctionNotifier.getInstance().removeObserver(realtimeObserver);
        }

        realtimeObserver = message -> {
            if (message == null) return;
            String[] parts = message.split("\\|");
            if (parts.length < 2) return;
            int targetId;
            try { targetId = Integer.parseInt(parts[1]); }
            catch (NumberFormatException e) { return; }
            if (targetId != currentAuctionId) return;
            Platform.runLater(() -> handleRealtimeMessage(parts));
        };

        AuctionNotifier.getInstance().registerObserver(realtimeObserver);
        AuctionRealtimeService.getInstance().startCommentPolling(
                currentAuctionId, msg -> Platform.runLater(this::loadComments));
    }

    private void handleRealtimeMessage(String[] parts) {
        switch (parts[0]) {
            case "NEW_BID" -> {
                if (parts.length < 4) return;
                double newPrice = Double.parseDouble(parts[2]);
                int    newBids  = Integer.parseInt(parts[3]);
                if (priceLabel != null) {
                    priceLabel.setText(String.format("%,.2f USD", newPrice));
                    priceLabel.setStyle("-fx-text-fill: #3DBA7F; -fx-font-weight: bold;");
                    PauseTransition pause = new PauseTransition(Duration.seconds(2));
                    pause.setOnFinished(e -> priceLabel.setStyle(""));
                    pause.play();
                }
                setText(totalBidsLabel, String.valueOf(newBids));
                if (currentAuction != null) { currentAuction.price = newPrice; currentAuction.bids = newBids; }
                loadBidHistory();
            }
            case "COUNTDOWN" -> {
                if (parts.length < 3 || countdownLabel == null) return;
                long secs = Long.parseLong(parts[2]);
                countdownLabel.setText(formatCountdown(secs));
                if      (secs <= 3600)  countdownLabel.setStyle("-fx-text-fill: #FF6B6B; -fx-font-weight: bold;");
                else if (secs <= 86400) countdownLabel.setStyle("-fx-text-fill: #F0C060;");
                else                    countdownLabel.setStyle("-fx-text-fill: rgba(168,164,156,0.7);");
            }
            case "AUCTION_END" -> {
                // ✅ Khi auction kết thúc realtime — reload và hiện banner ngay
                hideBidForm();
                loadAuction(currentAuctionId);
            }
        }
    }

    private static String formatCountdown(long secondsLeft) {
        if (secondsLeft <= 0) return "⏰ Đã kết thúc";
        long days    = secondsLeft / 86400;
        long hours   = (secondsLeft % 86400) / 3600;
        long minutes = (secondsLeft % 3600) / 60;
        long secs    = secondsLeft % 60;
        if (days > 0)    return "⏳ " + days + "d " + hours + "h " + minutes + "m";
        if (hours > 0)   return "⚡ " + hours + "h " + minutes + "m " + secs + "s";
        if (minutes > 0) return "🔥 " + minutes + "m " + secs + "s";
        return "🔥 " + secs + "s";
    }

    // ---------------------------------------------------------------------------
    // Place bid
    // ---------------------------------------------------------------------------

    private void handlePlaceBid() {
        setStatus("", false);
        String raw = bidField != null ? bidField.getText().trim() : "";
        if (raw.isEmpty()) { setStatus("Vui lòng nhập số tiền.", true); return; }

        double amount;
        try {
            amount = Double.parseDouble(raw.replace(",", ""));
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            setStatus("Số tiền không hợp lệ.", true); return;
        }

        if (currentAuction != null && amount <= currentAuction.price) {
            setStatus(String.format("Giá phải cao hơn %,.2f USD.", currentAuction.price), true); return;
        }

        setBidButtonState(false, "Đang đặt...");

        int    userId      = SessionManager.getInstance().getUserId();
        double finalAmount = amount;

        Task<BidResult> task = new Task<>() {
            @Override protected BidResult call() {
                return BiddingService.getInstance().placeBid(currentAuctionId, userId, finalAmount);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            BidResult result = task.getValue();
            switch (result) {
                case SUCCESS -> {
                    setStatus(String.format("✅ Đặt giá %,.2f USD thành công!", finalAmount), false);
                    if (bidField != null) bidField.setText("");
                    loadBidHistory();
                    // Notify observers + reload giá
                    Task<AuctionDAO.AuctionItem> reload = new Task<>() {
                        @Override protected AuctionDAO.AuctionItem call() {
                            return AuctionDAO.getById(currentAuctionId);
                        }
                    };
                    reload.setOnSucceeded(ne -> {
                        AuctionDAO.AuctionItem updated = reload.getValue();
                        if (updated != null) {
                            Platform.runLater(() -> {
                                setText(priceLabel, String.format("%,.2f USD", updated.price));
                                setText(totalBidsLabel, String.valueOf(updated.bids));
                                if (currentAuction != null) {
                                    currentAuction.price = updated.price;
                                    currentAuction.bids  = updated.bids;
                                    currentAuction.highestBidderId = updated.highestBidderId;
                                }
                                AuctionNotifier.getInstance().notifyBid(
                                        currentAuctionId, updated.price, updated.bids);
                            });
                        }
                    });
                    new Thread(reload).start();
                }
                case TOO_LOW              -> setStatus("Giá quá thấp.", true);
                case AUCTION_CLOSED       -> setStatus("Auction đã kết thúc.", true);
                case SELLER_BID           -> setStatus("Bạn không thể đặt giá sản phẩm của mình.", true);
                case NOT_FOUND            -> setStatus("Không tìm thấy auction.", true);
                case INSUFFICIENT_BALANCE -> setStatus("❌ Số dư không đủ.", true);
                default                   -> setStatus("Lỗi hệ thống.", true);
            }
            setBidButtonState(true, "Place Bid");
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            setStatus("Lỗi kết nối.", true);
            setBidButtonState(true, "Place Bid");
        }));

        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // End now
    // ---------------------------------------------------------------------------

    private void handleEndNow() {
        if (endnowButton != null) endnowButton.setDisable(true);
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() { return AuctionDAO.endAuction(currentAuctionId); }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            if (Boolean.TRUE.equals(task.getValue())) {
                AuctionNotifier.getInstance().notifyEnd(currentAuctionId);
                // ✅ Reload để hiện banner kết quả ngay cho seller
                loadAuction(currentAuctionId);
            } else {
                if (endnowButton != null) endnowButton.setDisable(false);
                setStatus("Không thể kết thúc auction.", true);
            }
        }));
        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Watchlist
    // ---------------------------------------------------------------------------

    private void handleToggleWatchlist() {
        int userId = SessionManager.getInstance().getUserId();
        if (userId <= 0) { setStatus("Vui lòng đăng nhập.", true); return; }
        if (watchlistButton != null) watchlistButton.setDisable(true);
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() { return WatchlistDAO.toggle(userId, currentAuctionId); }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            updateWatchlistButton();
            if (watchlistButton != null) watchlistButton.setDisable(false);
        }));
        task.setOnFailed(e -> Platform.runLater(() -> {
            if (watchlistButton != null) watchlistButton.setDisable(false);
        }));
        new Thread(task).start();
    }

    private void updateWatchlistButton() {
        if (watchlistButton == null) return;
        int userId = SessionManager.getInstance().getUserId();
        if (userId <= 0) return;
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() { return WatchlistDAO.isWatched(userId, currentAuctionId); }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            boolean watched = Boolean.TRUE.equals(task.getValue());
            watchlistButton.setText(watched ? "★ Watching" : "☆ Watchlist");
            watchlistButton.setStyle(watched ? "-fx-text-fill: #F0C060;" : "");
        }));
        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Comments
    // ---------------------------------------------------------------------------

    private void handlePostComment() {
        String text = commentField != null ? commentField.getText().trim() : "";
        if (text.isEmpty()) return;
        int userId = SessionManager.getInstance().getUserId();
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() { return CommentDAO.postComment(currentAuctionId, userId, text); }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            if (Boolean.TRUE.equals(task.getValue())) {
                if (commentField != null) commentField.setText("");
                loadComments();
            }
        }));
        new Thread(task).start();
    }

    private void loadComments() {
        Task<List<CommentDAO.CommentItem>> task = new Task<>() {
            @Override protected List<CommentDAO.CommentItem> call() {
                return CommentDAO.getComments(currentAuctionId);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            List<CommentDAO.CommentItem> comments = task.getValue();
            VBox box = new VBox(8);
            if (comments.isEmpty()) {
                Label empty = new Label("Chưa có comment nào.");
                empty.setStyle("-fx-text-fill: rgba(168,164,156,0.5); -fx-font-size: 13px;");
                box.getChildren().add(empty);
            } else {
                for (CommentDAO.CommentItem c : comments) {
                    try {
                        FXMLLoader loader = new FXMLLoader(
                                NavigationUtil.class.getResource("../" + NavigationUtil.COMMENT));
                        Node node = loader.load();
                        CommentController ctrl = loader.getController();
                        ctrl.setComment(c.username, c.content, c.timeAgo);
                        box.getChildren().add(node);
                    } catch (IOException ex) { ex.printStackTrace(); }
                }
            }
            if (commentsPane != null) commentsPane.setContent(box);
        }));
        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Bid history
    // ---------------------------------------------------------------------------

    private void loadBidHistory() {
        Task<List<String[]>> task = new Task<>() {
            @Override protected List<String[]> call() {
                return BidDAO.getBidHistory(currentAuctionId);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            VBox box = new VBox(6);
            box.setStyle("-fx-padding: 8px;");
            List<String[]> history = task.getValue();
            if (history.isEmpty()) {
                Label empty = new Label("Chưa có lượt đặt giá nào.");
                empty.setStyle("-fx-text-fill: rgba(168,164,156,0.5); -fx-font-size: 13px;");
                box.getChildren().add(empty);
            } else {
                for (String[] row : history) {
                    HBox item = new HBox();
                    item.setStyle("-fx-padding: 8px 10px; -fx-background-color: rgba(255,255,255,0.03); -fx-background-radius: 6px;");
                    Label userLbl = new Label(row[0]);
                    userLbl.setStyle("-fx-text-fill: #F2F0EC; -fx-font-size: 13px; -fx-min-width: 120px;");
                    Label amtLbl = new Label(row[1]);
                    amtLbl.setStyle("-fx-text-fill: #F0C060; -fx-font-size: 13px; -fx-font-weight: bold;");
                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    Label timeLbl = new Label(row[2]);
                    timeLbl.setStyle("-fx-text-fill: rgba(168,164,156,0.5); -fx-font-size: 11px;");
                    item.getChildren().addAll(userLbl, amtLbl, spacer, timeLbl);
                    box.getChildren().add(item);
                }
            }
            if (bidHistoryPane != null) bidHistoryPane.setContent(box);
        }));
        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Close
    // ---------------------------------------------------------------------------

    @FXML
    private void handleClose(MouseEvent event) {
        if (realtimeObserver != null) AuctionNotifier.getInstance().removeObserver(realtimeObserver);
        AuctionRealtimeService.getInstance().stopCommentPolling();
        if (closeButton != null && closeButton.getScene() != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }

    // ---------------------------------------------------------------------------
    // UI helpers
    // ---------------------------------------------------------------------------

    private void setStatus(String message, boolean isError) {
        if (bidValidationLabel == null) return;
        bidValidationLabel.setText(message);
        bidValidationLabel.setStyle(isError ? "-fx-text-fill: #FF6B6B;" : "-fx-text-fill: #3DBA7F;");
    }

    private void setBidButtonState(boolean enabled, String text) {
        if (placeBidButton == null) return;
        placeBidButton.setDisable(!enabled);
        placeBidButton.setText(text);
    }

    private static void setText(Label label, String text) {
        if (label != null) label.setText(text);
    }

    private void loadImage(String imagePath) {
        if (image == null || imagePath == null || imagePath.isBlank()) return;
        try {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) image.setImage(new Image(imgFile.toURI().toString()));
        } catch (Exception e) {
            System.err.println("[Detail] Cannot load image: " + e.getMessage());
        }
    }
}