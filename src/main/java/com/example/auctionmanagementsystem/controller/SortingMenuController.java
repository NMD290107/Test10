package com.example.auctionmanagementsystem.controller;

import io.github.palexdev.materialfx.controls.MFXRadioButton;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

/**
 * Controller for the sort-options popup ({@code sortingmenu.fxml}).
 *
 * <p>Opened by {@code AuctionListController} via
 * {@link NavigationUtil#openPopupAndWait}. After the popup closes, read the
 * chosen criterion with {@link #getSelectedSort()}.
 *
 * <p>Sort keys:
 * <ul>
 *   <li>{@code PRICE_DESC}   — price, high to low
 *   <li>{@code PRICE_ASC}    — price, low to high
 *   <li>{@code NEWEST}       — most recently listed (default)
 *   <li>{@code OLDEST}       — oldest listing
 *   <li>{@code ENDING_SOON}  — ending soonest
 *   <li>{@code ENDING_LATER} — ending latest
 * </ul>
 */
public class SortingMenuController {

    @FXML private MFXRadioButton radio1;
    @FXML private MFXRadioButton radio2;
    @FXML private MFXRadioButton radio3;
    @FXML private MFXRadioButton radio4;
    @FXML private MFXRadioButton radio5;
    @FXML private MFXRadioButton radio6;
    @FXML private ImageView closeButton;

    private ToggleGroup toggleGroup;
    private String selectedSort = "NEWEST";

    @FXML
    public void initialize() {
        toggleGroup = new ToggleGroup();
        radio1.setToggleGroup(toggleGroup);
        radio2.setToggleGroup(toggleGroup);
        radio3.setToggleGroup(toggleGroup);
        radio4.setToggleGroup(toggleGroup);
        radio5.setToggleGroup(toggleGroup);
        radio6.setToggleGroup(toggleGroup);
        radio3.setSelected(true);

        if (closeButton != null) {
            closeButton.setOnMouseClicked(this::handleClose);
        }
    }

    /**
     * Reads the selected radio button, stores the sort key, and closes the popup.
     * Bound to the "Apply" button via {@code onAction="#applySort"} in FXML.
     */
    @FXML
    public void applySort() {
        if      (radio1.isSelected()) selectedSort = "PRICE_DESC";
        else if (radio2.isSelected()) selectedSort = "PRICE_ASC";
        else if (radio3.isSelected()) selectedSort = "NEWEST";
        else if (radio4.isSelected()) selectedSort = "OLDEST";
        else if (radio5.isSelected()) selectedSort = "ENDING_SOON";
        else if (radio6.isSelected()) selectedSort = "ENDING_LATER";

        ((Stage) radio1.getScene().getWindow()).close();
    }

    /**
     * Returns the sort key chosen by the user.
     *
     * @return one of the sort-key constants documented on this class
     */
    public String getSelectedSort() {
        return selectedSort;
    }

    @FXML
    private void handleClose(MouseEvent event) {
        if (closeButton != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }
}