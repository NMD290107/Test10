package com.example.auctionmanagementsystem.controller;

import java.io.IOException;
import java.net.URL;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Utility class for navigating between screens and opening modal popups.
 *
 * <p>All FXML paths are relative to the resources root of the application.
 */
public final class NavigationUtil {

    // ---------------------------------------------------------------------------
    // FXML paths
    // ---------------------------------------------------------------------------

    public static final String LOGIN = "View/auction_login.fxml";
    public static final String SIGNUP = "View/auction_signup.fxml";
    public static final String FORGOT_PASS = "View/forgotpass.fxml";
    public static final String AUCTION_LIST = "View/auction_list.fxml";
    public static final String AUCTION_DETAIL = "View/auction_detail.fxml";
    public static final String PROFILE = "View/auction_profile.fxml";
    public static final String ADMIN = "View/AdminDashboard.fxml";
    public static final String MAIN_LAYOUT = "View/main_layout.fxml";
    public static final String DEPOSIT = "View/deposit.fxml";

    public static final String AUCTION_CARD = "View/components/auction_card.fxml";
    public static final String ADD_LISTING = "View/components/add_listing.fxml";
    public static final String EDIT_LISTING = "View/components/edit_listing.fxml";
    public static final String BID_CHART    = "View/components/bid_chart.fxml";
    public static final String SORTING_MENU = "View/components/sortingmenu.fxml";
    public static final String CHART = "View/components/chart.fxml";
    public static final String COMMENT = "View/components/comment.fxml";

    private NavigationUtil() {}

    // ---------------------------------------------------------------------------
    // Scene navigation
    // ---------------------------------------------------------------------------

    /**
     * Replaces the current scene with the one loaded from {@code fxmlPath}.
     *
     * @param source   any node on the stage to replace
     * @param fxmlPath path to the target FXML
     */
    public static void goTo(Node source, String fxmlPath) {
        try {
            goTo((Stage) source.getScene().getWindow(), fxmlPath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Replaces the scene on the given stage.
     *
     * @param stage    the stage whose scene will be replaced
     * @param fxmlPath path to the target FXML
     */
    public static void goTo(Stage stage, String fxmlPath) {
        try {
            URL url = resolveUrl(fxmlPath);
            if (url == null) {
                System.err.println("[NavigationUtil] FXML not found: " + fxmlPath);
                return;
            }
            Parent root = FXMLLoader.load(url);
            Scene scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root);
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
            ThemeManager.getInstance().applyTheme(scene, getCssType(fxmlPath));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------------
    // Popup openers
    // ---------------------------------------------------------------------------

    /**
     * Opens a modal popup and returns its controller <em>before</em> the window
     * is shown, allowing the caller to inject data (e.g. call
     * {@code loadAuction(id)}) prior to display.
     *
     * @param <T>      controller type
     * @param source   node used to determine the owner window
     * @param fxmlPath path to the popup FXML
     * @param title    window title
     * @return the popup's controller, or {@code null} on failure
     */
    public static <T> T openPopup(Node source, String fxmlPath, String title) {
        try {
            URL url = resolveUrl(fxmlPath);
            if (url == null) {
                System.err.println("[NavigationUtil] FXML not found: " + fxmlPath);
                return null;
            }
            FXMLLoader loader = new FXMLLoader(url);
            Parent root = loader.load();

            Scene popupScene = new Scene(root);
            ThemeManager.getInstance().applyTheme(popupScene, getCssType(fxmlPath));

            Stage popup = buildPopup(source, title, popupScene);
            T controller = loader.getController();
            popup.show();
            return controller;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Opens a blocking modal popup and returns its controller after the window
     * closes.
     *
     * <p>Use this for popups that do not require data injection before display
     * (e.g. sorting menus, profile editor).
     *
     * @param <T>      controller type
     * @param source   node used to determine the owner window
     * @param fxmlPath path to the popup FXML
     * @param title    window title
     * @return the popup's controller, or {@code null} on failure
     */
    public static <T> T openPopupAndWait(Node source, String fxmlPath, String title) {
        try {
            URL url = resolveUrl(fxmlPath);
            if (url == null) {
                System.err.println("[NavigationUtil] FXML not found: " + fxmlPath);
                return null;
            }
            FXMLLoader loader = new FXMLLoader(url);
            Parent root = loader.load();

            Scene popupScene = new Scene(root);
            ThemeManager.getInstance().applyTheme(popupScene, getCssType(fxmlPath));

            Stage popup = buildPopup(source, title, popupScene);
            popup.showAndWait();
            return loader.getController();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private static Stage buildPopup(Node source, String title, Scene scene) {
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.initOwner(source.getScene().getWindow());
        popup.initStyle(StageStyle.UNDECORATED);
        popup.setTitle(title);
        popup.setScene(scene);
        return popup;
    }

    private static ThemeManager.CssType getCssType(String fxmlPath) {
        if (fxmlPath == null) {
            return ThemeManager.CssType.MAIN;
        }
        if (fxmlPath.contains("login")
                || fxmlPath.contains("signup")
                || fxmlPath.contains("forgot")) {
            return ThemeManager.CssType.LOGIN;
        }
        if (fxmlPath.contains("Admin"))   return ThemeManager.CssType.ADMIN;
        if (fxmlPath.contains("detail"))  return ThemeManager.CssType.DETAIL;
        if (fxmlPath.contains("profile")) return ThemeManager.CssType.PROFILE;
        return ThemeManager.CssType.MAIN;
    }

    private static URL resolveUrl(String fxmlPath) {
        URL url = NavigationUtil.class.getResource("../" + fxmlPath);
        if (url != null) return url;

        url = NavigationUtil.class.getResource(
                "/com/example/auctionmanagementsystem/" + fxmlPath);
        if (url != null) return url;

        url = NavigationUtil.class.getClassLoader().getResource(
                "com/example/auctionmanagementsystem/" + fxmlPath);
        if (url != null) return url;

        System.err.println("[NavigationUtil] All strategies failed for: " + fxmlPath);
        return null;
    }
}