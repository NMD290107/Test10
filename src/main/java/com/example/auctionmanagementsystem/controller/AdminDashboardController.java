package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AdminDAO;
import java.util.List;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Controller for the admin dashboard screen ({@code AdminDashboard.fxml}).
 *
 * <p>Displays platform statistics, an auction management table, and a user
 * management table. All database calls are delegated to {@link AdminDAO}.
 */
public class AdminDashboardController {

    // ---------------------------------------------------------------------------
    // FXML fields — top bar
    // ---------------------------------------------------------------------------

    @FXML private Label usernameLabel;

    // ---------------------------------------------------------------------------
    // FXML fields — stat cards
    // ---------------------------------------------------------------------------

    @FXML private Label totalListingsLabel;
    @FXML private Label activeAuctionsLabel;
    @FXML private Label totalUsersLabel;
    @FXML private Label revenueLabel;

    // ---------------------------------------------------------------------------
    // FXML fields — auction table
    // ---------------------------------------------------------------------------

    @FXML private TableView<AuctionRow>           listingsTable;
    @FXML private TableColumn<AuctionRow, String> colItem;
    @FXML private TableColumn<AuctionRow, String> colCategory;
    @FXML private TableColumn<AuctionRow, String> colSeller;
    @FXML private TableColumn<AuctionRow, String> colBid;
    @FXML private TableColumn<AuctionRow, String> colStatus;
    @FXML private TableColumn<AuctionRow, String> colActions;

    // ---------------------------------------------------------------------------
    // FXML fields — user table
    // ---------------------------------------------------------------------------

    @FXML private VBox                          usersCard;
    @FXML private TableView<UserRow>            usersTable;
    @FXML private TableColumn<UserRow, String>  colUserId;
    @FXML private TableColumn<UserRow, String>  colUsername;
    @FXML private TableColumn<UserRow, String>  colEmail;
    @FXML private TableColumn<UserRow, String>  colRole;
    @FXML private TableColumn<UserRow, String>  colUserStatus;
    @FXML private TableColumn<UserRow, String>  colJoinDate;
    @FXML private TableColumn<UserRow, String>  colUserActions;

    // ---------------------------------------------------------------------------
    // View-model DTOs (JavaFX table rows)
    // ---------------------------------------------------------------------------

    /**
     * JavaFX view-model for a single auction row.
     * Wraps {@link AdminDAO.AuctionRow} with {@link StringProperty} fields
     * required by {@link PropertyValueFactory}.
     */
    public static class AuctionRow {

        private final int rawId;
        private final String rawStatus;
        private final StringProperty item;
        private final StringProperty category;
        private final StringProperty seller;
        private final StringProperty bid;
        private final StringProperty status;

        public AuctionRow(
                int id,
                String item,
                String category,
                String seller,
                double price,
                int bids,
                String status,
                String endDate) {
            this.rawId    = id;
            this.rawStatus = status;
            this.item     = new SimpleStringProperty(item);
            this.category = new SimpleStringProperty(category);
            this.seller   = new SimpleStringProperty(seller);
            this.bid      = new SimpleStringProperty(
                    String.format("%,.0f USD | %d bids", price, bids));
            this.status   = new SimpleStringProperty(status + " | ends " + endDate);
        }

        public int    getRawId()    { return rawId; }
        public String getRawStatus(){ return rawStatus; }
        public String getItem()     { return item.get(); }
        public String getCategory() { return category.get(); }
        public String getSeller()   { return seller.get(); }
        public String getBid()      { return bid.get(); }
        public String getStatus()   { return status.get(); }
    }

    /**
     * JavaFX view-model for a single user row.
     */
    public static class UserRow {

        private final int rawId;
        private final boolean rawActive;
        private final StringProperty userId;
        private final StringProperty username;
        private final StringProperty email;
        private final StringProperty role;
        private final StringProperty status;
        private final StringProperty joinDate;

        public UserRow(
                int id,
                String username,
                String email,
                String role,
                boolean isActive,
                String joinDate) {
            this.rawId    = id;
            this.rawActive = isActive;
            this.userId   = new SimpleStringProperty(String.valueOf(id));
            this.username = new SimpleStringProperty(username);
            this.email    = new SimpleStringProperty(email);
            this.role     = new SimpleStringProperty(role);
            this.status   = new SimpleStringProperty(isActive ? "Active" : "Banned");
            this.joinDate = new SimpleStringProperty(joinDate);
        }

        public int     getRawId()    { return rawId; }
        public boolean isRawActive() { return rawActive; }
        public String  getUserId()   { return userId.get(); }
        public String  getUsername() { return username.get(); }
        public String  getEmail()    { return email.get(); }
        public String  getRole()     { return role.get(); }
        public String  getStatus()   { return status.get(); }
        public String  getJoinDate() { return joinDate.get(); }
    }

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        if (usernameLabel != null) {
            usernameLabel.setText(SessionManager.getInstance().getUsername());
        }
        setupAuctionTable();
        setupUserTable();
        loadStats();
        loadAuctionTable("ALL");
    }

    // ---------------------------------------------------------------------------
    // Sidebar handlers
    // ---------------------------------------------------------------------------

    @FXML private void handleHome() {
        NavigationUtil.goTo(usernameLabel, NavigationUtil.AUCTION_LIST);
    }

    @FXML private void handleListings() {
        loadAuctionTable("ALL");
    }

    @FXML private void handleUsers() {
        if (usersCard == null) return;
        boolean show = !usersCard.isVisible();
        usersCard.setVisible(show);
        usersCard.setManaged(show);
        if (show) loadUserTable("ALL");
    }

    @FXML private void handleAnalytics() {
        NavigationUtil.openPopupAndWait(usernameLabel, NavigationUtil.CHART, "Analytics");
    }

    @FXML private void handleLogout() {
        SessionManager.getInstance().logout();
        NavigationUtil.goTo(usernameLabel, NavigationUtil.LOGIN);
    }

    // ---------------------------------------------------------------------------
    // Auction category filters
    // ---------------------------------------------------------------------------

    @FXML private void filterAll()     { loadAuctionTable("ALL"); }
    @FXML private void filterJewelry() { loadAuctionTable("Jewelry"); }
    @FXML private void filterWatches() { loadAuctionTable("Watches"); }
    @FXML private void filterCars()    { loadAuctionTable("Cars"); }
    @FXML private void filterOthers()  { loadAuctionTable("Others"); }

    // ---------------------------------------------------------------------------
    // User filters
    // ---------------------------------------------------------------------------

    @FXML private void filterUsersAll()    { loadUserTable("ALL"); }
    @FXML private void filterUsersActive() { loadUserTable("Active"); }
    @FXML private void filterUsersBanned() { loadUserTable("Banned"); }
    @FXML private void filterUsersAdmin()  { loadUserTable("Admin"); }

    // ---------------------------------------------------------------------------
    // Table setup
    // ---------------------------------------------------------------------------

    private void setupAuctionTable() {
        if (listingsTable == null) return;
        colItem.setCellValueFactory(new PropertyValueFactory<>("item"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colSeller.setCellValueFactory(new PropertyValueFactory<>("seller"));
        colBid.setCellValueFactory(new PropertyValueFactory<>("bid"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        if (colActions == null) return;
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEnd = new Button("End");
            private final Button btnDel = new Button("Delete");

            {
                btnEnd.setStyle("-fx-background-color: #D4A83A; -fx-text-fill: #0D1018;"
                        + "-fx-font-size: 11px; -fx-cursor: hand;");
                btnDel.setStyle("-fx-background-color: #E05454; -fx-text-fill: white;"
                        + "-fx-font-size: 11px; -fx-cursor: hand;");

                btnEnd.setOnAction(e -> {
                    AuctionRow row = getTableView().getItems().get(getIndex());
                    if (!"RUNNING".equals(row.getRawStatus())) return;
                    runAsync(
                            () -> AdminDAO.endAuction(row.getRawId()),
                            success -> loadAuctionTable("ALL"));
                });

                btnDel.setOnAction(e -> {
                    AuctionRow row = getTableView().getItems().get(getIndex());
                    confirm(
                            "Xóa auction \"" + row.getItem() + "\"?",
                            () -> runAsync(
                                    () -> AdminDAO.deleteAuction(row.getRawId()),
                                    success -> { loadAuctionTable("ALL"); loadStats(); }));
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : new HBox(4, btnEnd, btnDel));
            }
        });
    }

    private void setupUserTable() {
        if (usersTable == null) return;
        colUserId.setCellValueFactory(new PropertyValueFactory<>("userId"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colUserStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colJoinDate.setCellValueFactory(new PropertyValueFactory<>("joinDate"));

        if (colUserActions == null) return;
        colUserActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnBan = new Button("Ban");
            private final Button btnDel = new Button("Delete");

            {
                btnBan.setStyle("-fx-background-color: #D4A83A; -fx-text-fill: #0D1018;"
                        + "-fx-font-size: 11px; -fx-cursor: hand;");
                btnDel.setStyle("-fx-background-color: #E05454; -fx-text-fill: white;"
                        + "-fx-font-size: 11px; -fx-cursor: hand;");

                btnBan.setOnAction(e -> {
                    UserRow row = getTableView().getItems().get(getIndex());
                    runAsync(
                            () -> AdminDAO.toggleUserStatus(row.getRawId(), row.isRawActive()),
                            success -> loadUserTable("ALL"));
                });

                btnDel.setOnAction(e -> {
                    UserRow row = getTableView().getItems().get(getIndex());
                    confirm(
                            "Xóa user \"" + row.getUsername() + "\"?",
                            () -> runAsync(
                                    () -> AdminDAO.deleteUser(row.getRawId()),
                                    success -> { loadUserTable("ALL"); loadStats(); }));
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }
                UserRow row = getTableView().getItems().get(getIndex());
                btnBan.setText(row.isRawActive() ? "Ban" : "Unban");
                setGraphic(new HBox(4, btnBan, btnDel));
            }
        });
    }

    // ---------------------------------------------------------------------------
    // Data loading
    // ---------------------------------------------------------------------------

    private void loadStats() {
        Task<double[]> task = new Task<>() {
            @Override
            protected double[] call() {
                return new double[]{
                        AdminDAO.getTotalListings(),
                        AdminDAO.getActiveAuctions(),
                        AdminDAO.getTotalUsers(),
                        AdminDAO.getTotalRevenue()
                };
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            double[] d = task.getValue();
            if (totalListingsLabel  != null) totalListingsLabel.setText(String.valueOf((int) d[0]));
            if (activeAuctionsLabel != null) activeAuctionsLabel.setText(String.valueOf((int) d[1]));
            if (totalUsersLabel     != null) totalUsersLabel.setText(String.valueOf((int) d[2]));
            if (revenueLabel        != null) revenueLabel.setText(String.format("%,.0f USD", d[3]));
        }));
        new Thread(task).start();
    }

    private void loadAuctionTable(String category) {
        Task<List<AdminDAO.AuctionRow>> task = new Task<>() {
            @Override
            protected List<AdminDAO.AuctionRow> call() {
                return AdminDAO.getAuctions(category);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            ObservableList<AuctionRow> data = FXCollections.observableArrayList();
            for (AdminDAO.AuctionRow r : task.getValue()) {
                data.add(new AuctionRow(
                        r.id, r.name, r.category, r.sellerName,
                        r.currentPrice, r.bids, r.status, r.endDate));
            }
            if (listingsTable != null) listingsTable.setItems(data);
        }));
        new Thread(task).start();
    }

    private void loadUserTable(String filter) {
        Task<List<AdminDAO.UserRow>> task = new Task<>() {
            @Override
            protected List<AdminDAO.UserRow> call() {
                return AdminDAO.getUsers(filter);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            ObservableList<UserRow> data = FXCollections.observableArrayList();
            for (AdminDAO.UserRow r : task.getValue()) {
                data.add(new UserRow(r.id, r.username, r.email, r.role, r.isActive, r.joinDate));
            }
            if (usersTable != null) usersTable.setItems(data);
        }));
        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    /**
     * Runs {@code action} on a background thread; on success calls
     * {@code onSuccess} on the FX thread.
     */
    private <T> void runAsync(java.util.concurrent.Callable<T> action,
                              java.util.function.Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return action.call(); }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> onSuccess.accept(task.getValue())));
        new Thread(task).start();
    }

    /** Shows a confirmation dialog and runs {@code onConfirm} if the user clicks Yes. */
    private void confirm(String message, Runnable onConfirm) {
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, message,
                ButtonType.YES, ButtonType.NO);
        dialog.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) onConfirm.run();
        });
    }
}