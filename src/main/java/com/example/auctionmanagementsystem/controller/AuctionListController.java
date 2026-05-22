package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AuctionDAO;
import com.example.auctionmanagementsystem.service.AuctionRealtimeService;
import com.example.auctionmanagementsystem.service.NotificationService;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXScrollPane;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * Controller for the main auction-list screen ({@code auction_list.fxml}).
 */
public class AuctionListController {

    // ---------------------------------------------------------------------------
    // FXML fields
    // ---------------------------------------------------------------------------

    @FXML private Label         usernameLabel;
    @FXML private MFXButton     logoutButton;
    @FXML private MFXButton     themeButton;
    @FXML private HBox          homeButton;
    @FXML private HBox          activeListingButton;
    @FXML private HBox          trendingButton;
    @FXML private HBox          yourListingButton;
    @FXML private HBox          watchListButton;
    @FXML private HBox          profileButton;
    @FXML private MFXButton     sellButton;
    @FXML private MFXButton     adminButton;
    @FXML private Label         allCat;
    @FXML private Label         jewelryCat;
    @FXML private Label         watchesCat;
    @FXML private Label         bagsCat;
    @FXML private Label         fineArtCat;
    @FXML private Label         carsCat;
    @FXML private Label         electronicsCat;
    @FXML private Label         othersCat;
    @FXML private MFXButton     sortButton;
    @FXML private MFXScrollPane scrollPane;

    // ---------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------

    private String currentCategory = "ALL";
    private String currentSort     = "ENDING_SOON";

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        if (usernameLabel != null) {
            usernameLabel.setText(SessionManager.getInstance().getUsername());
        }
        setupNavigation();
        setupCategoryFilters();
        setupSellAndAdminButtons();
        setupThemeButton();
        loadListings();
        checkNotifications();
    }

    // ---------------------------------------------------------------------------
    // Setup helpers
    // ---------------------------------------------------------------------------

    private void setupNavigation() {
        if (homeButton          != null) homeButton.setOnMouseClicked(e          -> { currentCategory = "ALL";      loadListings(); });
        if (activeListingButton != null) activeListingButton.setOnMouseClicked(e -> { currentCategory = "ALL";      loadListings(); });
        if (trendingButton      != null) trendingButton.setOnMouseClicked(e      -> { currentCategory = "TRENDING"; loadListings(); });
        if (watchListButton     != null) watchListButton.setOnMouseClicked(e     -> { currentCategory = "WATCHLIST";loadListings(); });
        if (profileButton       != null) profileButton.setOnMouseClicked(e       -> openProfile());
        if (logoutButton        != null) logoutButton.setOnAction(e              -> handleLogout());
        if (sellButton          != null) sellButton.setOnAction(e                -> handleSell());
        if (sortButton          != null) sortButton.setOnAction(e                -> handleSort());

        if (yourListingButton != null) {
            boolean isSeller = SessionManager.getInstance().isSeller();
            yourListingButton.setOnMouseClicked(e -> {
                currentCategory = isSeller ? "MY_LISTINGS" : "MY_BIDS";
                loadListings();
            });
        }
    }

    private void setupCategoryFilters() {
        // ✅ Khớp với ItemFactory.CATEGORIES và auction_list.fxml
        Label[]  cats    = { allCat, jewelryCat, watchesCat, bagsCat, fineArtCat, carsCat, electronicsCat, othersCat };
        String[] filters = { "ALL", "Jewelry", "Watches", "Bags", "Fine Art", "Cars", "Electronics", "Others" };

        for (int i = 0; i < cats.length; i++) {
            final String filter = filters[i];
            final Label  cat    = cats[i];
            if (cat != null) {
                cat.setOnMouseClicked(e -> {
                    selectCategory(cats, cat);
                    currentCategory = filter;
                    loadListings();
                });
            }
        }
    }

    private void setupSellAndAdminButtons() {
        if (sellButton != null) {
            boolean isSeller = SessionManager.getInstance().isSeller();
            sellButton.setVisible(isSeller);
            sellButton.setManaged(isSeller);
        }
        if (adminButton != null) {
            boolean isAdmin = SessionManager.getInstance().isAdmin();
            adminButton.setVisible(isAdmin);
            adminButton.setManaged(isAdmin);
            adminButton.setOnAction(e -> NavigationUtil.goTo(adminButton, NavigationUtil.ADMIN));
        }
    }

    private void setupThemeButton() {
        if (themeButton == null) return;
        updateThemeButtonText();
        themeButton.setOnAction(e -> {
            ThemeManager.getInstance().toggleTheme(themeButton.getScene());
            updateThemeButtonText();
        });
    }

    // ---------------------------------------------------------------------------
    // Event handlers
    // ---------------------------------------------------------------------------

    private void handleLogout() {
        AuctionRealtimeService.getInstance().stop();
        SessionManager.getInstance().logout();
        NavigationUtil.goTo(logoutButton, NavigationUtil.LOGIN);
    }

    private void handleSell() {
        NavigationUtil.openPopupAndWait(sellButton, NavigationUtil.ADD_LISTING, "Add Listing");
        loadListings();
    }

    private void handleSort() {
        SortingMenuController ctrl = NavigationUtil.openPopupAndWait(
                sortButton, NavigationUtil.SORTING_MENU, "Sort By");
        if (ctrl != null) {
            currentSort = ctrl.getSelectedSort();
            loadListings();
        }
    }

    private void openProfile() {
        NavigationUtil.openPopupAndWait(profileButton, NavigationUtil.PROFILE, "My Profile");
    }

    public void reloadListings() { loadListings(); }

    public void openAuctionDetail(int auctionId) {
        AuctionDetailController ctrl = NavigationUtil.openPopup(
                scrollPane, NavigationUtil.AUCTION_DETAIL, "Auction Detail");
        if (ctrl != null) ctrl.loadAuction(auctionId);
    }

    @FXML private void onAdminButtonClick()  { NavigationUtil.goTo(adminButton, NavigationUtil.ADMIN); }
    @FXML private void onLogOutButtonClick() { handleLogout(); }
    @FXML private void onSellButtonClick()   { handleSell(); }
    @FXML private void onSortByButtonClick() { handleSort(); }

    // ---------------------------------------------------------------------------
    // Notifications
    // ---------------------------------------------------------------------------

    private void checkNotifications() {
        int userId = SessionManager.getInstance().getUserId();
        if (userId <= 0) return;

        Task<String[][]> task = new Task<>() {
            @Override
            protected String[][] call() {
                List<String> won  = AuctionDAO.getRecentlyWonNames(userId);
                List<String> lost = AuctionDAO.getRecentlyLostNames(userId);
                return new String[][]{ won.toArray(new String[0]), lost.toArray(new String[0]) };
            }
        };

        task.setOnSucceeded(e -> {
            String[] won  = task.getValue()[0];
            String[] lost = task.getValue()[1];
            Platform.runLater(() -> {
                if (won.length  > 0) NotificationService.showWonDialog(Arrays.asList(won));
                if (lost.length > 0) NotificationService.showLostDialog(Arrays.asList(lost));
            });
        });

        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Data loading
    // ---------------------------------------------------------------------------

    private void loadListings() {
        showLoading();
        int userId = SessionManager.getInstance().getUserId();

        Task<List<AuctionDAO.AuctionItem>> task = new Task<>() {
            @Override
            protected List<AuctionDAO.AuctionItem> call() {
                return switch (currentCategory) {
                    case "MY_BIDS"     -> AuctionDAO.getMyBids(userId);
                    case "MY_LISTINGS" -> AuctionDAO.getMyListings(userId);
                    case "WATCHLIST"   -> AuctionDAO.getWatchlist(userId);
                    case "TRENDING"    -> AuctionDAO.getTrending();
                    default -> currentCategory.equals("ALL")
                            ? AuctionDAO.getAllRunning()
                            : AuctionDAO.getByCategory(currentCategory);
                };
            }
        };

        task.setOnSucceeded(e -> {
            List<AuctionDAO.AuctionItem> items = task.getValue();
            sortItems(items);
            Platform.runLater(() -> renderGrid(items));
        });

        task.setOnFailed(e -> {
            if (task.getException() != null) task.getException().printStackTrace();
            Platform.runLater(() -> showError("Không thể tải dữ liệu. Kiểm tra kết nối DB."));
        });

        new Thread(task).start();
    }

    private void sortItems(List<AuctionDAO.AuctionItem> items) {
        switch (currentSort) {
            case "PRICE_DESC"  -> items.sort(Comparator.comparingDouble((AuctionDAO.AuctionItem a) -> a.price).reversed());
            case "PRICE_ASC"   -> items.sort(Comparator.comparingDouble(a -> a.price));
            case "NEWEST"      -> items.sort(Comparator.comparingInt((AuctionDAO.AuctionItem a) -> a.id).reversed());
            case "OLDEST"      -> items.sort(Comparator.comparingInt(a -> a.id));
            case "ENDING_SOON" -> items.sort(Comparator.comparingInt(a -> a.daysLeft));
        }
    }

    // ---------------------------------------------------------------------------
    // Grid rendering
    // ---------------------------------------------------------------------------

    private void renderGrid(List<AuctionDAO.AuctionItem> items) {
        if (items.isEmpty()) {
            String msg = switch (currentCategory) {
                case "MY_BIDS"     -> "Bạn chưa tham gia đấu giá nào.";
                case "MY_LISTINGS" -> "Bạn chưa đăng sản phẩm nào.";
                case "WATCHLIST"   -> "Chưa có sản phẩm đang chạy trong watchlist.";
                case "TRENDING"    -> "Chưa có sản phẩm trending.";
                default            -> "Không có sản phẩm nào.";
            };
            showMessage(msg, "rgba(255,255,255,0.5)");
            return;
        }

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.setPadding(new Insets(16));

        ColumnConstraints col = new ColumnConstraints();
        col.setPercentWidth(50);
        col.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col, col);

        int index = 0;
        for (AuctionDAO.AuctionItem dao : items) {
            try {
                FXMLLoader loader = new FXMLLoader(
                        NavigationUtil.class.getResource("../" + NavigationUtil.AUCTION_CARD));
                Node card = loader.load();
                AuctionCardController ctrl = loader.getController();
                ctrl.setAuction(dao, this);
                ctrl.setImage(dao.imagePath);
                GridPane.setHgrow(card, Priority.ALWAYS);
                grid.add(card, index % 2, index / 2);
                index++;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        scrollPane.setContent(grid);
    }

    // ---------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------

    private void showLoading() { showMessage("Đang tải...", "rgba(255,255,255,0.5)"); }
    private void showError(String msg) { showMessage(msg, "#FF6B6B"); }

    private void showMessage(String msg, String color) {
        if (scrollPane == null) return;
        Label lbl = new Label(msg);
        lbl.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 15px;");
        scrollPane.setContent(lbl);
    }

    private void selectCategory(Label[] all, Label selected) {
        for (Label l : all) {
            if (l != null) l.getStyleClass().remove("catSelected");
        }
        if (!selected.getStyleClass().contains("catSelected")) {
            selected.getStyleClass().add("catSelected");
        }
    }

    private void updateThemeButtonText() {
        if (themeButton == null) return;
        themeButton.setText(ThemeManager.getInstance().isDarkMode() ? "Light" : "Dark");
    }
}