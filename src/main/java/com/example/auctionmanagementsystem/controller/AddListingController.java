package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.AuctionDAO;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXComboBox;
import io.github.palexdev.materialfx.controls.MFXTextField;
import java.io.File;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * Controller for the add-listing popup ({@code add_listing.fxml}).
 *
 * <p>Allows a seller to create a new auction by entering item details,
 * choosing a duration in minutes / hours / days (minimum 10 minutes),
 * and optionally uploading a product image.
 */
public class AddListingController {

    private static final DateTimeFormatter PREVIEW_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final int MIN_DURATION_MINUTES = 10;

    // ---------------------------------------------------------------------------
    // FXML fields
    // ---------------------------------------------------------------------------

    @FXML private MFXTextField        name;
    @FXML private MFXComboBox<String> category;
    @FXML private MFXTextField        startingprice;
    @FXML private MFXTextField        durationField;
    @FXML private RadioButton         radioMinutes;
    @FXML private RadioButton         radioHours;
    @FXML private RadioButton         radioDays;
    @FXML private Label               durationHint;
    @FXML private Label               endTimePreview;
    @FXML private MFXTextField        description;
    @FXML private MFXButton           chooseImageButton;
    @FXML private Label               imageLabel;
    @FXML private MFXButton           addButton;
    @FXML private Label               validationLabel;
    @FXML private ImageView           closeButton;

    // ---------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------

    private File        selectedImageFile;
    private ToggleGroup durationGroup;

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        if (validationLabel != null) validationLabel.setText("");
        if (endTimePreview  != null) endTimePreview.setText("");

        // Must match ItemFactory.CATEGORIES and auction_list.fxml filter bar
        category.getItems().addAll(
                com.example.auctionmanagementsystem.model.ItemFactory.CATEGORIES);

        setupDurationToggle();

        if (chooseImageButton != null) chooseImageButton.setOnAction(e -> chooseImage());
        if (addButton         != null) addButton.setOnAction(e         -> handleAdd());
        if (closeButton       != null) closeButton.setOnMouseClicked(this::handleClose);

        updateHint();
    }

    private void setupDurationToggle() {
        durationGroup = new ToggleGroup();
        if (radioMinutes != null) radioMinutes.setToggleGroup(durationGroup);
        if (radioHours   != null) radioHours.setToggleGroup(durationGroup);
        if (radioDays    != null) radioDays.setToggleGroup(durationGroup);
        if (radioMinutes != null) radioMinutes.setSelected(true);

        durationGroup.selectedToggleProperty().addListener((obs, old, nw) -> {
            updateHint();
            updatePreview();
        });

        if (durationField != null) {
            durationField.textProperty().addListener((obs, old, nw) -> updatePreview());
        }
    }

    // ---------------------------------------------------------------------------
    // Duration hint and preview
    // ---------------------------------------------------------------------------

    private void updateHint() {
        if (durationHint == null) return;
        if (isMinutesSelected())      durationHint.setText("≥ " + MIN_DURATION_MINUTES + " phút");
        else if (isHoursSelected())   durationHint.setText("≥ 1 giờ");
        else                          durationHint.setText("≥ 1 ngày");
    }

    private void updatePreview() {
        if (endTimePreview == null || durationField == null) return;
        String raw = durationField.getText().trim();
        if (raw.isEmpty()) { endTimePreview.setText(""); return; }

        try {
            long value = Long.parseLong(raw);
            if (value <= 0) { endTimePreview.setText(""); return; }

            LocalDateTime endTime = LocalDateTime.now();
            if      (isMinutesSelected()) endTime = endTime.plusMinutes(value);
            else if (isHoursSelected())   endTime = endTime.plusHours(value);
            else                          endTime = endTime.plusDays(value);

            endTimePreview.setText("⏰ Kết thúc lúc: " + endTime.format(PREVIEW_FMT));
        } catch (NumberFormatException e) {
            endTimePreview.setText("");
        }
    }

    // ---------------------------------------------------------------------------
    // Image chooser
    // ---------------------------------------------------------------------------

    private void chooseImage() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn ảnh sản phẩm");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        selectedImageFile = fc.showOpenDialog(
                (Stage) chooseImageButton.getScene().getWindow());
        if (selectedImageFile != null && imageLabel != null) {
            imageLabel.setText(selectedImageFile.getName());
        }
    }

    // ---------------------------------------------------------------------------
    // Add listing
    // ---------------------------------------------------------------------------

    private void handleAdd() {
        setError("");

        // Validate name
        String itemName = name != null ? name.getText().trim() : "";
        if (itemName.isEmpty()) { setError("Vui lòng nhập tên sản phẩm."); return; }

        // Validate category
        String cat = category != null ? category.getValue() : null;
        if (cat == null) { setError("Vui lòng chọn danh mục."); return; }

        // Validate price
        double price;
        try {
            price = Double.parseDouble(startingprice != null ? startingprice.getText().trim() : "");
            if (price <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            setError("Giá khởi điểm không hợp lệ (phải > 0)."); return;
        }

        // Validate duration
        String durationRaw = durationField != null ? durationField.getText().trim() : "";
        if (durationRaw.isEmpty()) { setError("Vui lòng nhập thời gian kết thúc."); return; }

        long durationValue;
        try {
            durationValue = Long.parseLong(durationRaw);
            if (durationValue <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            setError("Thời gian không hợp lệ."); return;
        }

        long totalMinutes = toMinutes(durationValue);
        if (totalMinutes < 0) return; // setError already called inside toMinutes

        String desc     = description != null ? description.getText().trim() : "";
        int    sellerId = SessionManager.getInstance().getUserId();
        String imagePath = selectedImageFile != null
                ? copyImage(selectedImageFile)
                : null;

        setAddButtonState(false, "Đang lưu...");

        final long   finalMinutes   = totalMinutes;
        final double finalPrice     = price;
        final String finalImagePath = imagePath;

        // ✅ Delegates to AuctionDAO.createAuction (renamed from createAuctionByMinutes)
        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() {
                return AuctionDAO.createAuction(
                        itemName, desc, cat, finalPrice,
                        sellerId, finalMinutes, finalImagePath);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            if (task.getValue() > 0) {
                ((Stage) addButton.getScene().getWindow()).close();
            } else {
                setError("Lỗi lưu dữ liệu. Vui lòng thử lại.");
                setAddButtonState(true, "Add");
            }
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            if (task.getException() != null) task.getException().printStackTrace();
            setError("Lỗi kết nối database.");
            setAddButtonState(true, "Add");
        }));

        new Thread(task).start();
    }

    /**
     * Converts the entered duration to minutes, applying unit-specific minimums.
     * Returns {@code -1} and sets an error message if the value is below the minimum.
     */
    private long toMinutes(long value) {
        if (isMinutesSelected()) {
            if (value < MIN_DURATION_MINUTES) {
                setError("Thời gian tối thiểu là " + MIN_DURATION_MINUTES + " phút.");
                return -1;
            }
            return value;
        }
        if (isHoursSelected()) {
            if (value < 1) { setError("Thời gian tối thiểu là 1 giờ."); return -1; }
            return value * 60;
        }
        // Days
        if (value < 1) { setError("Thời gian tối thiểu là 1 ngày."); return -1; }
        return value * 60 * 24;
    }

    // ---------------------------------------------------------------------------
    // Image copy
    // ---------------------------------------------------------------------------

    /**
     * Copies the chosen image into the {@code product_images/} folder at project
     * root and returns the absolute path of the copy.
     * Falls back to the source path if the copy fails.
     */
    private String copyImage(File sourceFile) {
        try {
            URL classUrl = getClass().getResource("");
            if (classUrl == null) return sourceFile.getAbsolutePath();

            Path root = Paths.get(classUrl.toURI());
            for (int i = 0; i < 10; i++) {
                if (root.resolve("src").toFile().exists()) break;
                root = root.getParent();
                if (root == null) return sourceFile.getAbsolutePath();
            }

            Path dest = root.resolve("product_images")
                    .resolve(System.currentTimeMillis() + "_" + sourceFile.getName());
            Files.createDirectories(dest.getParent());
            Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
            return dest.toAbsolutePath().toString();

        } catch (Exception e) {
            System.err.println("[AddListing] Cannot copy image: " + e.getMessage());
            return sourceFile.getAbsolutePath();
        }
    }

    // ---------------------------------------------------------------------------
    // Close
    // ---------------------------------------------------------------------------

    @FXML
    private void onCloseButtonClick(MouseEvent e) {
        if (e.getTarget() == closeButton
                || (closeButton != null && closeButton.getScene() != null)) {
            if (closeButton != null && closeButton.getScene() != null) {
                ((Stage) closeButton.getScene().getWindow()).close();
            }
        }
    }

    private void handleClose(MouseEvent e) {
        if (closeButton != null && closeButton.getScene() != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private boolean isMinutesSelected() { return radioMinutes != null && radioMinutes.isSelected(); }
    private boolean isHoursSelected()   { return radioHours   != null && radioHours.isSelected(); }

    private void setError(String message) {
        if (validationLabel == null) return;
        validationLabel.setText(message);
        validationLabel.setStyle("-fx-text-fill: #FF6B6B;");
    }

    private void setAddButtonState(boolean enabled, String text) {
        if (addButton == null) return;
        addButton.setDisable(!enabled);
        addButton.setText(text);
    }
}