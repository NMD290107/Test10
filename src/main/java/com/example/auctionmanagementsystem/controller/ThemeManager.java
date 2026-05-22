package com.example.auctionmanagementsystem.controller;

import java.net.URL;
import javafx.scene.Scene;

/**
 * Singleton that manages the application-wide dark/light theme.
 *
 * <p>Usage:
 * <pre>{@code
 * ThemeManager.getInstance().toggleTheme(scene);
 * ThemeManager.getInstance().applyTheme(scene, CssType.MAIN);
 * }</pre>
 */
public final class ThemeManager {

    /** Identifies which dark-mode stylesheet to apply for a given screen. */
    public enum CssType {
        /** {@code styles.css} — auction list, deposit */
        MAIN,
        /** {@code loginsignupstyles.css} — login, signup, forgot password */
        LOGIN,
        /** {@code adminstyles.css} — admin dashboard */
        ADMIN,
        /** {@code listingpagestyles.css} — auction detail */
        DETAIL,
        /** {@code profilepagestyles.css} — user profile */
        PROFILE
    }

    private static ThemeManager instance;

    /** Dark mode is active by default. */
    private boolean darkMode = true;

    private ThemeManager() {}

    /** Returns the singleton instance. */
    public static ThemeManager getInstance() {
        if (instance == null) {
            instance = new ThemeManager();
        }
        return instance;
    }

    // ---------------------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------------------

    /**
     * Toggles between dark and light mode and applies the change to {@code scene}.
     *
     * @param scene the scene to update
     */
    public void toggleTheme(Scene scene) {
        darkMode = !darkMode;
        applyTheme(scene, CssType.MAIN);
    }

    /**
     * Applies the current theme stylesheet to {@code scene}.
     *
     * @param scene the scene to style; ignored if {@code null}
     * @param type  the CSS variant for the current screen
     */
    public void applyTheme(Scene scene, CssType type) {
        if (scene == null) {
            return;
        }
        String cssFile = darkMode ? darkCssFile(type) : "lightstyles.css";
        String cssUrl = resolveCss(cssFile);
        if (cssUrl == null) {
            System.err.println("[ThemeManager] Cannot apply: " + cssFile);
            return;
        }
        scene.getStylesheets().clear();
        scene.getStylesheets().add(cssUrl);
        System.out.println("[ThemeManager] Applied: " + cssFile);
    }

    /**
     * Applies the current theme using {@link CssType#MAIN}.
     *
     * @param scene the scene to style; ignored if {@code null}
     */
    public void applyTheme(Scene scene) {
        applyTheme(scene, CssType.MAIN);
    }

    /** Returns {@code true} if dark mode is currently active. */
    public boolean isDarkMode() {
        return darkMode;
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private static String darkCssFile(CssType type) {
        return switch (type) {
            case LOGIN   -> "loginsignupstyles.css";
            case ADMIN   -> "adminstyles.css";
            case DETAIL  -> "listingpagestyles.css";
            case PROFILE -> "profilepagestyles.css";
            default      -> "styles.css";
        };
    }

    private static String resolveCss(String cssFileName) {
        URL url = ThemeManager.class.getResource("../css/" + cssFileName);
        if (url != null) return url.toExternalForm();

        url = ThemeManager.class.getResource(
                "/com/example/auctionmanagementsystem/css/" + cssFileName);
        if (url != null) return url.toExternalForm();

        url = ThemeManager.class.getClassLoader().getResource(
                "com/example/auctionmanagementsystem/css/" + cssFileName);
        if (url != null) return url.toExternalForm();

        System.err.println("[ThemeManager] NOT FOUND: " + cssFileName);
        return null;
    }
}