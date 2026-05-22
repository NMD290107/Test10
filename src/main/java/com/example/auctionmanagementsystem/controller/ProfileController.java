package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AuctionDAO;
import com.example.auctionmanagementsystem.dao.UserDAO;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXScrollPane;
import io.github.palexdev.materialfx.controls.MFXTextField;
import java.io.File;
import java.util.List;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Controller for the user profile popup ({@code auction_profile.fxml}).
 *
 * <p>Displays personal information, wallet balance, activity stats, and
 * a list of won auctions. Supports toggling between view and edit modes.
 */
public class ProfileController {

    // ---------------------------------------------------------------------------
    // FXML fields
    // ---------------------------------------------------------------------------

    @FXML private Label        name;
    @FXML private Label        balanceLabel;
    @FXML private MFXTextField nameField;
    @FXML private MFXTextField usernameField;
    @FXML private MFXTextField emailField;
    @FXML private MFXTextField phoneField;
    @FXML private MFXButton    editButton;
    @FXML private MFXButton    closeButton;
    @FXML private MFXButton    depositButton;

    @FXML private Label activeBidsLabel;
    @FXML private Label listingsLabel;
    @FXML private Label watchlistLabel;

    @FXML private VBox          wonAuctionsSection;
    @FXML private MFXScrollPane wonAuctionsPane;

    // Sold auctions section (dành cho Seller)
    @FXML private VBox          soldAuctionsSection;
    @FXML private MFXScrollPane soldAuctionsPane;

    // ---------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------

    private boolean editMode = false;
    private int userId;

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        SessionManager session = SessionManager.getInstance();
        userId = session.getUserId();

        String fullName    = session.getFullName();
        String displayName = fullName.isEmpty() ? session.getUsername() : fullName;

        setText(name,          displayName);
        setText(nameField,     displayName);
        setText(usernameField, session.getUsername());
        setText(emailField,    session.getEmail());
        setText(phoneField,    session.getPhone());

        setEditable(false);

        if (editButton    != null) editButton.setOnAction(e    -> toggleEdit());
        if (depositButton != null) depositButton.setOnAction(e -> openDeposit());

        loadBalanceAndStats();
        loadWonAuctions();   // Hiện nếu có auction đã thắng (bất kể role)
        loadSoldAuctions();  // Hiện nếu có auction đã bán (bất kể role)
    }

    // ---------------------------------------------------------------------------
    // Edit / save profile
    // ---------------------------------------------------------------------------

    private void toggleEdit() {
        editMode = !editMode;
        setEditable(editMode);
        if (editButton != null) editButton.setText(editMode ? "Save" : "Edit Profile");
        if (!editMode) saveProfile();
    }

    private void setEditable(boolean editable) {
        if (nameField     != null) nameField.setAllowEdit(editable);
        if (usernameField != null) usernameField.setAllowEdit(false); // username is immutable
        if (emailField    != null) emailField.setAllowEdit(editable);
        if (phoneField    != null) phoneField.setAllowEdit(editable);
    }

    private void saveProfile() {
        if (nameField == null) return;

        String fullName  = nameField.getText().trim();
        String[] parts   = fullName.split(" ", 2);
        String firstName = parts.length > 0 ? parts[0] : "";
        String lastName  = parts.length > 1 ? parts[1] : "";
        String email     = emailField != null ? emailField.getText().trim() : "";
        String phone     = phoneField != null ? phoneField.getText().trim() : "";

        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() {
                return UserDAO.updateProfile(userId, firstName, lastName, email, phone);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            if (Boolean.TRUE.equals(task.getValue())) {
                // Refresh session with updated info
                SessionManager.getInstance().login(
                        userId,
                        SessionManager.getInstance().getUsername(),
                        email, phone, firstName, lastName,
                        SessionManager.getInstance().getRole());

                String display = fullName.isEmpty()
                        ? SessionManager.getInstance().getUsername()
                        : fullName;
                setText(name, display);
            }
        }));

        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Stats and balance
    // ---------------------------------------------------------------------------

    private void loadBalanceAndStats() {
        Task<double[]> task = new Task<>() {
            @Override
            protected double[] call() {
                return new double[]{
                        UserDAO.getBalance(userId),
                        UserDAO.getActiveBidsCount(userId),
                        UserDAO.getListingsCount(userId),
                        UserDAO.getWatchlistCount(userId)
                };
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            double[] d = task.getValue();
            if (balanceLabel    != null) balanceLabel.setText(String.format("%,.2f USD", d[0]));
            if (activeBidsLabel != null) activeBidsLabel.setText(String.valueOf((int) d[1]));
            if (listingsLabel   != null) listingsLabel.setText(String.valueOf((int) d[2]));
            if (watchlistLabel  != null) watchlistLabel.setText(String.valueOf((int) d[3]));
        }));

        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Won auctions
    // ---------------------------------------------------------------------------

    private void loadWonAuctions() {
        Task<List<AuctionDAO.WonAuction>> task = new Task<>() {
            @Override
            protected List<AuctionDAO.WonAuction> call() {
                return AuctionDAO.getWonAuctions(userId);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            List<AuctionDAO.WonAuction> wonList = task.getValue();
            boolean hasWon = !wonList.isEmpty();

            if (wonAuctionsSection != null) {
                wonAuctionsSection.setVisible(hasWon);
                wonAuctionsSection.setManaged(hasWon);
            }
            if (!hasWon || wonAuctionsPane == null) return;

            VBox box = new VBox(10);
            box.setStyle("-fx-padding: 8px;");
            for (AuctionDAO.WonAuction w : wonList) {
                box.getChildren().add(buildWonRow(w));
            }
            wonAuctionsPane.setContent(box);
        }));

        new Thread(task).start();
    }

    private HBox buildWonRow(AuctionDAO.WonAuction w) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(
                "-fx-background-color: rgba(212,168,58,0.07);"
                        + "-fx-background-radius: 10px;"
                        + "-fx-border-color: rgba(212,168,58,0.20);"
                        + "-fx-border-radius: 10px;"
                        + "-fx-border-width: 1px;"
                        + "-fx-padding: 12px 16px;");

        // Thumbnail
        ImageView img = new ImageView();
        img.setFitWidth(56);
        img.setFitHeight(56);
        img.setPreserveRatio(true);
        if (w.imagePath != null) {
            try {
                File f = new File(w.imagePath);
                if (f.exists()) img.setImage(new Image(f.toURI().toString()));
            } catch (Exception ignored) {
                // Image load failure is non-critical
            }
        }

        // Info column
        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label nameLbl = new Label("🏆 " + w.name);
        nameLbl.setStyle("-fx-text-fill: #F2F0EC; -fx-font-size: 14px; -fx-font-weight: bold;");

        Label catLbl = new Label(w.category + " • " + w.sellerName);
        catLbl.setStyle("-fx-text-fill: rgba(168,164,156,0.6); -fx-font-size: 12px;");

        Label dateLbl = new Label("Ended: " + w.endDate);
        dateLbl.setStyle("-fx-text-fill: rgba(168,164,156,0.5); -fx-font-size: 11px;");

        info.getChildren().addAll(nameLbl, catLbl, dateLbl);

        // Final price
        Label priceLbl = new Label(String.format("%,.2f USD", w.finalPrice));
        priceLbl.setStyle(
                "-fx-text-fill: #F0C060;"
                        + "-fx-font-size: 15px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-font-family: Georgia;");

        row.getChildren().addAll(img, info, priceLbl);
        return row;
    }

    // ---------------------------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------------------------

    // ---------------------------------------------------------------------------
    // Sold auctions (Seller only)
    // ---------------------------------------------------------------------------

    private void loadSoldAuctions() {
        int sellerId = userId;
        Task<java.util.List<com.example.auctionmanagementsystem.dao.AuctionDAO.SoldAuction>> task =
                new Task<>() {
                    @Override
                    protected java.util.List<com.example.auctionmanagementsystem.dao.AuctionDAO.SoldAuction> call() {
                        return com.example.auctionmanagementsystem.dao.AuctionDAO.getSoldAuctions(sellerId);
                    }
                };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            java.util.List<com.example.auctionmanagementsystem.dao.AuctionDAO.SoldAuction> soldList =
                    task.getValue();
            boolean hasSold = !soldList.isEmpty();

            if (soldAuctionsSection != null) {
                soldAuctionsSection.setVisible(hasSold);
                soldAuctionsSection.setManaged(hasSold);
            }
            if (!hasSold || soldAuctionsPane == null) return;

            VBox box = new VBox(10);
            box.setStyle("-fx-padding: 8px;");
            for (com.example.auctionmanagementsystem.dao.AuctionDAO.SoldAuction s : soldList) {
                box.getChildren().add(buildSoldRow(s));
            }
            soldAuctionsPane.setContent(box);
        }));

        new Thread(task).start();
    }

    private HBox buildSoldRow(com.example.auctionmanagementsystem.dao.AuctionDAO.SoldAuction s) {
        HBox row = new HBox(12);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        row.setStyle(
                "-fx-background-color: rgba(61,186,127,0.07);"
                        + "-fx-background-radius: 10px;"
                        + "-fx-border-color: rgba(61,186,127,0.20);"
                        + "-fx-border-radius: 10px;"
                        + "-fx-border-width: 1px;"
                        + "-fx-padding: 12px 16px;");

        ImageView img = new ImageView();
        img.setFitWidth(56); img.setFitHeight(56); img.setPreserveRatio(true);
        if (s.imagePath != null) {
            try {
                java.io.File f = new java.io.File(s.imagePath);
                if (f.exists()) img.setImage(new javafx.scene.image.Image(f.toURI().toString()));
            } catch (Exception ignored) {}
        }

        VBox info = new VBox(4);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label nameLbl = new Label("✅ " + s.name);
        nameLbl.setStyle("-fx-text-fill: #F2F0EC; -fx-font-size: 14px; -fx-font-weight: bold;");

        Label catLbl = new Label(s.category + " • Mua bởi: " + s.buyerName);
        catLbl.setStyle("-fx-text-fill: rgba(168,164,156,0.6); -fx-font-size: 12px;");

        Label dateLbl = new Label("Sold: " + s.endDate);
        dateLbl.setStyle("-fx-text-fill: rgba(168,164,156,0.5); -fx-font-size: 11px;");

        info.getChildren().addAll(nameLbl, catLbl, dateLbl);

        Label priceLbl = new Label(String.format("%,.2f USD", s.finalPrice));
        priceLbl.setStyle(
                "-fx-text-fill: #3DBA7F;"
                        + "-fx-font-size: 15px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-font-family: Georgia;");

        row.getChildren().addAll(img, info, priceLbl);
        return row;
    }

    @FXML
    private void onDepositButtonClick() {
        openDeposit();
    }

    private void openDeposit() {
        NavigationUtil.openPopupAndWait(depositButton, NavigationUtil.DEPOSIT, "Deposit");
        loadBalanceAndStats();
    }

    @FXML
    private void onCloseButtonClick() {
        if (closeButton != null && closeButton.getScene() != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }

    // ---------------------------------------------------------------------------
    // UI helpers
    // ---------------------------------------------------------------------------

    private static void setText(Label label, String text) {
        if (label != null) label.setText(text);
    }

    private static void setText(MFXTextField field, String text) {
        if (field != null) field.setText(text);
    }
}