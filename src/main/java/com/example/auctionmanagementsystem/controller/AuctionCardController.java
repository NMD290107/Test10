package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AuctionDAO;
import com.example.auctionmanagementsystem.observer.AuctionNotifier;
import com.example.auctionmanagementsystem.observer.Observer;
import java.io.File;
import java.net.URL;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

public class AuctionCardController implements Observer {

    @FXML private Label     title;
    @FXML private Label     price;
    @FXML private Label     totalBids;
    @FXML private Label     timeLeft;
    @FXML private Label     categoryLabel;
    @FXML private Label     popularNowLabel;
    @FXML private ImageView image;
    @FXML private HBox      actionBar;

    private AuctionListController  parentController;
    private int                    auctionId;
    private AuctionDAO.AuctionItem currentItem;

    public void setAuction(AuctionDAO.AuctionItem item, AuctionListController parent) {
        if (item == null) return;
        this.auctionId        = item.id;
        this.parentController = parent;
        this.currentItem      = item;
        renderUI();
        showSellerActions(item);
        AuctionNotifier.getInstance().registerObserver(this);
    }

    private void renderUI() {
        if (currentItem == null) return;
        title.setText(currentItem.name);
        price.setText(String.format("%,.0f USD", currentItem.price));
        totalBids.setText(currentItem.bids + " bids");
        categoryLabel.setText(currentItem.category);
        popularNowLabel.setText(currentItem.bids > 10 ? "Popular Now" : "");
        updateTimeLabel(currentItem.daysLeft * 86400L);
    }

    private void showSellerActions(AuctionDAO.AuctionItem item) {
        int userId = SessionManager.getInstance().getUserId();
        if (userId != item.sellerId) return;

        javafx.scene.control.Button btnEdit = new javafx.scene.control.Button("✏ Edit");
        btnEdit.setStyle(
                "-fx-background-color: rgba(212,168,58,0.15);"
                        + "-fx-text-fill: #F0C060; -fx-font-size: 11px;"
                        + "-fx-background-radius: 6px; -fx-cursor: hand; -fx-padding: 4px 10px;");

        javafx.scene.control.Button btnDelete = new javafx.scene.control.Button("🗑 Delete");
        btnDelete.setStyle(
                "-fx-background-color: rgba(255,107,107,0.15);"
                        + "-fx-text-fill: #FF6B6B; -fx-font-size: 11px;"
                        + "-fx-background-radius: 6px; -fx-cursor: hand; -fx-padding: 4px 10px;");

        btnEdit.setOnAction(e -> openEditPopup());
        btnDelete.setOnAction(e -> confirmDelete());

        if (actionBar != null) {
            actionBar.getChildren().setAll(btnEdit, btnDelete);
            actionBar.setVisible(true);
            actionBar.setManaged(true);
        } else {
            if (title.getParent() instanceof javafx.scene.layout.VBox vbox) {
                HBox bar = new HBox(8, btnEdit, btnDelete);
                bar.setAlignment(Pos.CENTER_RIGHT);
                bar.setStyle("-fx-padding: 4px 0 0 0;");
                vbox.getChildren().add(bar);
            }
        }
    }

    // ✅ Fix: dùng openPopup (non-blocking) rồi setData ngay
    private void openEditPopup() {
        if (currentItem == null) return;
        EditListingController ctrl = NavigationUtil.openPopup(
                title, NavigationUtil.EDIT_LISTING, "Edit Listing");
        if (ctrl != null) {
            ctrl.setData(
                    currentItem.id,
                    currentItem.name,
                    currentItem.description != null ? currentItem.description : "",
                    currentItem.price,
                    () -> Platform.runLater(() -> {
                        if (parentController != null) parentController.reloadListings();
                    }));
        }
    }

    private void confirmDelete() {
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Xóa sản phẩm \"" + currentItem.name + "\"?\nChỉ xóa được nếu chưa có bid.",
                ButtonType.YES, ButtonType.NO);
        dialog.setTitle("Xác nhận xóa");
        dialog.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) handleDelete();
        });
    }

    private void handleDelete() {
        int userId = SessionManager.getInstance().getUserId();
        javafx.concurrent.Task<Boolean> task = new javafx.concurrent.Task<>() {
            @Override protected Boolean call() {
                return AuctionDAO.deleteAuctionBySeller(auctionId, userId);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            if (Boolean.TRUE.equals(task.getValue())) {
                if (parentController != null) parentController.reloadListings();
            } else {
                new Alert(Alert.AlertType.ERROR,
                        "Không thể xóa — auction đã có bid hoặc đã kết thúc.").showAndWait();
            }
        }));
        new Thread(task).start();
    }

    public void setImage(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) return;
        try {
            Image img = null;
            if (imagePath.startsWith("products/")) {
                URL url = getClass().getResource("../images/" + imagePath);
                if (url != null) img = new Image(url.toExternalForm());
            } else {
                File file = new File(imagePath);
                if (file.exists()) img = new Image(file.toURI().toString());
            }
            if (img != null && !img.isError()) {
                image.setImage(img);
                image.setPreserveRatio(true);
            }
        } catch (Exception e) {
            System.err.println("[AuctionCard] Cannot load image: " + imagePath);
        }
    }

    private void updateTimeLabel(long secondsLeft) {
        if (secondsLeft <= 0) {
            timeLeft.setText("⏰ Đã kết thúc");
            timeLeft.setStyle("-fx-text-fill: #FF6B6B;");
            return;
        }
        long days    = secondsLeft / 86400;
        long hours   = (secondsLeft % 86400) / 3600;
        long minutes = (secondsLeft % 3600) / 60;
        long secs    = secondsLeft % 60;

        String text;
        if (days > 1) {
            text = "⏳ " + days + " ngày " + hours + " giờ";
            timeLeft.setStyle("-fx-text-fill: rgba(168,164,156,0.7);");
        } else if (days == 1) {
            text = "⏳ 1 ngày " + hours + " giờ";
            timeLeft.setStyle("-fx-text-fill: #F0C060;");
        } else if (hours > 0) {
            text = "⚡ " + hours + "h " + minutes + "m";
            timeLeft.setStyle("-fx-text-fill: #F0A030;");
        } else if (minutes > 0) {
            text = "🔥 " + minutes + "m " + secs + "s";
            timeLeft.setStyle("-fx-text-fill: #FF6B6B; -fx-font-weight: bold;");
        } else {
            text = "🔥 " + secs + "s";
            timeLeft.setStyle("-fx-text-fill: #FF4444; -fx-font-weight: bold; -fx-font-size: 13px;");
        }
        timeLeft.setText(text);
    }

    @Override
    public void update(String message) {
        if (message == null || message.isBlank()) return;
        Platform.runLater(() -> {
            try {
                String[] parts = message.split("\\|");
                if (parts.length < 2) return;
                int targetId = Integer.parseInt(parts[1]);
                if (targetId != auctionId) return;
                switch (parts[0]) {
                    case "NEW_BID" -> {
                        if (parts.length < 4) return;
                        double newPrice = Double.parseDouble(parts[2]);
                        int    newBids  = Integer.parseInt(parts[3]);
                        currentItem.price = newPrice;
                        currentItem.bids  = newBids;
                        price.setText(String.format("%,.0f USD", newPrice));
                        price.setStyle("-fx-text-fill: #3DBA7F; -fx-font-weight: bold;");
                        totalBids.setText(newBids + " bids");
                        popularNowLabel.setText(newBids > 10 ? "Popular Now" : "");
                        PauseTransition pause = new PauseTransition(Duration.seconds(2));
                        pause.setOnFinished(e -> price.setStyle(""));
                        pause.play();
                    }
                    case "COUNTDOWN" -> {
                        if (parts.length < 3) return;
                        updateTimeLabel(Long.parseLong(parts[2]));
                    }
                    case "AUCTION_END" -> {
                        timeLeft.setText("⏰ Đã kết thúc");
                        timeLeft.setStyle("-fx-text-fill: #FF6B6B;");
                        price.setStyle("-fx-text-fill: rgba(168,164,156,0.5);");
                    }
                }
            } catch (Exception e) {
                System.err.println("[AuctionCard] Realtime update failed: " + e.getMessage());
            }
        });
    }

    @FXML
    private void onCardClick(MouseEvent event) {
        if (parentController != null) parentController.openAuctionDetail(auctionId);
    }

    public void cleanup() {
        AuctionNotifier.getInstance().removeObserver(this);
    }
}