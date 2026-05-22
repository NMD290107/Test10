package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AuctionDAO;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXTextField;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

/**
 * Controller for the edit-listing popup ({@code edit_listing.fxml}).
 *
 * <p>Allows a seller to update the name, description, and starting price
 * of an auction that has not yet received any bids.
 */
public class EditListingController {

    @FXML private MFXTextField nameField;
    @FXML private MFXTextField descriptionField;
    @FXML private MFXTextField priceField;
    @FXML private MFXButton    saveButton;
    @FXML private MFXButton    closeButton;
    @FXML private Label        statusLabel;

    private int    auctionId;
    private Runnable onSaved;

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        if (statusLabel != null) { statusLabel.setText(""); }
        if (saveButton  != null) saveButton.setOnAction(e -> handleSave());
        if (closeButton != null) closeButton.setOnAction(e -> closePopup());
    }

    /**
     * Pre-fills the form with the current auction data.
     *
     * @param auctionId   the auction to edit
     * @param name        current item name
     * @param description current item description
     * @param price       current starting price
     * @param onSaved     callback invoked after a successful save
     */
    public void setData(int auctionId, String name, String description,
                        double price, Runnable onSaved) {
        this.auctionId = auctionId;
        this.onSaved   = onSaved;
        if (nameField        != null) nameField.setText(name);
        if (descriptionField != null) descriptionField.setText(description);
        if (priceField       != null) priceField.setText(String.valueOf(price));
    }

    // ---------------------------------------------------------------------------
    // Save
    // ---------------------------------------------------------------------------

    private void handleSave() {
        setStatus("", false);

        String name = nameField != null ? nameField.getText().trim() : "";
        if (name.isEmpty()) { setStatus("Vui lòng nhập tên sản phẩm.", true); return; }

        String desc = descriptionField != null ? descriptionField.getText().trim() : "";

        double price;
        try {
            price = Double.parseDouble(priceField != null ? priceField.getText().trim() : "");
            if (price <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            setStatus("Giá không hợp lệ (phải > 0).", true); return;
        }

        setSaveButtonState(false, "Đang lưu...");

        final double finalPrice = price;
        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() {
                return AuctionDAO.updateListing(auctionId, name, desc, finalPrice);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            if (Boolean.TRUE.equals(task.getValue())) {
                if (onSaved != null) onSaved.run();
                closePopup();
            } else {
                setStatus("Không thể sửa — auction đã có bid hoặc đã kết thúc.", true);
                setSaveButtonState(true, "Save");
            }
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            setStatus("Lỗi kết nối.", true);
            setSaveButtonState(true, "Save");
        }));

        new Thread(task).start();
    }

    // ---------------------------------------------------------------------------
    // Close
    // ---------------------------------------------------------------------------

    @FXML private void onCloseButtonClick(MouseEvent e) { closePopup(); }

    private void closePopup() {
        if (closeButton != null && closeButton.getScene() != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }

    // ---------------------------------------------------------------------------
    // UI helpers
    // ---------------------------------------------------------------------------

    private void setStatus(String message, boolean isError) {
        if (statusLabel == null) return;
        statusLabel.setText(message);
        statusLabel.setStyle(isError ? "-fx-text-fill: #FF6B6B;" : "-fx-text-fill: #3DBA7F;");
    }

    private void setSaveButtonState(boolean enabled, String text) {
        if (saveButton == null) return;
        saveButton.setDisable(!enabled);
        saveButton.setText(text);
    }
}
