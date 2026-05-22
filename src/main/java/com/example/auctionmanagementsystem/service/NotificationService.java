package com.example.auctionmanagementsystem.service;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Displays win/loss notification dialogs after an auction ends.
 *
 * <p>Extracted from {@code AuctionListController} to keep the controller
 * focused on navigation and data loading rather than UI construction.
 *
 * <p>All methods must be called on the JavaFX Application Thread.
 */
public final class NotificationService {

    private NotificationService() {}

    // ---------------------------------------------------------------------------
    // Win dialog
    // ---------------------------------------------------------------------------

    /**
     * Shows a congratulations dialog listing the auctions the user won.
     *
     * @param wonNames auction names the user won (must not be empty)
     */
    public static void showWonDialog(List<String> wonNames) {
        Stage dialog = buildStage();

        VBox root = buildRoot(
                "rgba(212,168,58,0.35)",
                "rgba(0,0,0,0.6)");
        root.setMinWidth(420);
        root.setMaxWidth(420);

        // Header
        VBox header = buildHeader(
                "linear-gradient(to right, #C8922A, #F0C060, #C8922A)",
                "🏆",
                "Chúc mừng!",
                "Bạn đã thắng " + wonNames.size() + " cuộc đấu giá!");

        // Body
        VBox body = new VBox(8);
        body.setStyle("-fx-padding: 20px 28px 8px 28px;");
        for (String name : wonNames) {
            body.getChildren().add(buildItemRow(
                    name,
                    "rgba(212,168,58,0.08)",
                    "rgba(212,168,58,0.20)",
                    "#F0C060"));
        }
        Label note = buildNote("Hàng sẽ được liên hệ giao trong thời gian sớm nhất.");
        body.getChildren().add(note);

        // Footer
        Button btnClose = buildButton(
                "Xem ngay",
                "linear-gradient(to right, #C8922A, #F0C060)",
                "#0D1018",
                "12px 48px");
        VBox footer = buildFooter(btnClose, "20px 28px 24px 28px");
        btnClose.setOnAction(e -> dialog.close());

        root.getChildren().addAll(header, body, footer);
        showDialog(dialog, root);
    }

    // ---------------------------------------------------------------------------
    // Loss dialog
    // ---------------------------------------------------------------------------

    /**
     * Shows a consolation dialog listing the auctions the user lost.
     *
     * @param lostNames auction names the user participated in but did not win
     */
    public static void showLostDialog(List<String> lostNames) {
        Stage dialog = buildStage();

        VBox root = buildRoot(
                "rgba(255,107,107,0.35)",
                "rgba(0,0,0,0.6)");
        root.setMinWidth(400);
        root.setMaxWidth(400);

        // Header
        VBox header = buildHeader(
                "linear-gradient(to right, #C0392B, #E74C3C, #C0392B)",
                "😔",
                "Rất tiếc!",
                "Bạn đã không thắng " + lostNames.size() + " cuộc đấu giá.");

        // Body
        VBox body = new VBox(8);
        body.setStyle("-fx-padding: 20px 24px 8px 24px;");
        for (String name : lostNames) {
            body.getChildren().add(buildItemRow(
                    name,
                    "rgba(255,107,107,0.07)",
                    "rgba(255,107,107,0.20)",
                    "#FF6B6B"));
        }
        Label note = buildNote("Hãy tiếp tục tham gia để có cơ hội thắng lần sau!");
        body.getChildren().add(note);

        // Footer
        Button btnClose = buildButton(
                "Đóng",
                "rgba(255,107,107,0.15)",
                "#FF6B6B",
                "10px 48px");
        VBox footer = buildFooter(btnClose, "18px 24px 22px 24px");
        btnClose.setOnAction(e -> dialog.close());

        root.getChildren().addAll(header, body, footer);
        showDialog(dialog, root);
    }

    // ---------------------------------------------------------------------------
    // Private UI helpers
    // ---------------------------------------------------------------------------

    private static Stage buildStage() {
        Stage s = new Stage();
        s.initModality(Modality.APPLICATION_MODAL);
        s.initStyle(StageStyle.UNDECORATED);
        return s;
    }

    private static VBox buildRoot(String borderColor, String shadowColor) {
        VBox root = new VBox(0);
        root.setStyle(
                "-fx-background-color: #0D1018;"
                        + "-fx-background-radius: 16px;"
                        + "-fx-border-color: " + borderColor + ";"
                        + "-fx-border-radius: 16px;"
                        + "-fx-border-width: 1.5px;"
                        + "-fx-effect: dropshadow(gaussian, " + shadowColor + ", 24, 0, 0, 8);");
        return root;
    }

    private static VBox buildHeader(String bg, String icon, String title, String subtitle) {
        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.setStyle(
                "-fx-background-color: " + bg + ";"
                        + "-fx-background-radius: 14px 14px 0 0;"
                        + "-fx-padding: 28px 24px 22px 24px;");

        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 38px;");

        Label titleLbl = new Label(title);
        titleLbl.setStyle(
                "-fx-text-fill: #0D1018;"
                        + "-fx-font-size: 22px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-font-family: Georgia;");

        Label subLbl = new Label(subtitle);
        subLbl.setStyle(
                "-fx-text-fill: rgba(13,16,24,0.75);"
                        + "-fx-font-size: 13px;"
                        + "-fx-font-weight: bold;");

        header.getChildren().addAll(iconLbl, titleLbl, subLbl);
        return header;
    }

    private static HBox buildItemRow(String name, String bg, String border, String dotColor) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(
                "-fx-background-color: " + bg + ";"
                        + "-fx-background-radius: 8px;"
                        + "-fx-border-color: " + border + ";"
                        + "-fx-border-radius: 8px;"
                        + "-fx-border-width: 1px;"
                        + "-fx-padding: 10px 14px;");

        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + dotColor + "; -fx-font-size: 10px;");

        Label lbl = new Label(name);
        lbl.setStyle("-fx-text-fill: #F2F0EC; -fx-font-size: 14px; -fx-font-weight: bold;");

        row.getChildren().addAll(dot, lbl);
        return row;
    }

    private static Label buildNote(String text) {
        Label note = new Label(text);
        note.setStyle(
                "-fx-text-fill: rgba(168,164,156,0.55);"
                        + "-fx-font-size: 12px;"
                        + "-fx-padding: 12px 0 0 0;");
        note.setWrapText(true);
        return note;
    }

    private static Button buildButton(String text, String bg, String textColor, String padding) {
        Button btn = new Button(text);
        btn.setStyle(
                "-fx-background-color: " + bg + ";"
                        + "-fx-text-fill: " + textColor + ";"
                        + "-fx-font-size: 14px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-font-family: Georgia;"
                        + "-fx-background-radius: 8px;"
                        + "-fx-cursor: hand;"
                        + "-fx-padding: " + padding + ";");
        return btn;
    }

    private static VBox buildFooter(Button btn, String padding) {
        VBox footer = new VBox();
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-padding: " + padding + ";");
        footer.getChildren().add(btn);
        return footer;
    }

    private static void showDialog(Stage dialog, VBox root) {
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }
}