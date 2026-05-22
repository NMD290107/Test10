package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.UserDAO;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXTextField;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/** Controller for the deposit-funds popup ({@code deposit.fxml}). */
public class DepositController {

    private static final double MIN_DEPOSIT = 10.0;
    private static final double MAX_DEPOSIT = 100_000.0;

    @FXML private Label balanceLabel;
    @FXML private MFXTextField amountField;
    @FXML private Label validationLabel;
    @FXML private MFXButton depositButton;
    @FXML private MFXButton closeButton;

    // Quick-select preset buttons
    @FXML private MFXButton btn10;
    @FXML private MFXButton btn50;
    @FXML private MFXButton btn100;
    @FXML private MFXButton btn500;
    @FXML private MFXButton btn1000;
    @FXML private MFXButton btn2000;
    @FXML private MFXButton btn5000;
    @FXML private MFXButton btn10000;

    private int userId;
    private double currentBalance;

    @FXML
    public void initialize() {
        validationLabel.setText("");
        userId = SessionManager.getInstance().getUserId();
        loadBalance();
    }

    // ---------------------------------------------------------------------------
    // Event handlers
    // ---------------------------------------------------------------------------

    /** Fills {@link #amountField} with the preset amount from the clicked button. */
    @FXML
    private void onQuickAmount(ActionEvent event) {
        MFXButton clicked = (MFXButton) event.getSource();
        amountField.setText(clicked.getText());
        validationLabel.setText("");
        validationLabel.setStyle("");
    }

    @FXML
    private void handleDeposit() {
        validationLabel.setStyle("-fx-text-fill: #FF6B6B;");
        validationLabel.setText("");

        String raw = amountField.getText().trim().replace(",", "");
        if (raw.isEmpty()) {
            validationLabel.setText("Vui lòng nhập số tiền.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(raw);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            validationLabel.setText("Số tiền không hợp lệ.");
            return;
        }

        if (amount < MIN_DEPOSIT) {
            validationLabel.setText("Số tiền tối thiểu là " + formatMoney(MIN_DEPOSIT) + " USD.");
            return;
        }
        if (amount > MAX_DEPOSIT) {
            validationLabel.setText("Số tiền tối đa là " + formatMoney(MAX_DEPOSIT) + " USD.");
            return;
        }

        depositButton.setDisable(true);
        depositButton.setText("Đang nạp...");

        double finalAmount = amount;
        Task<Double> task = new Task<>() {
            @Override
            protected Double call() {
                return UserDAO.deposit(userId, finalAmount);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            double newBalance = task.getValue();
            if (newBalance >= 0) {
                currentBalance = newBalance;
                updateBalanceLabel();
                amountField.setText("");
                validationLabel.setStyle("-fx-text-fill: #3DBA7F;");
                validationLabel.setText("✅ Nạp thành công +" + formatMoney(finalAmount) + " USD");
            } else {
                validationLabel.setText("❌ Nạp tiền thất bại. Vui lòng thử lại.");
            }
            depositButton.setDisable(false);
            depositButton.setText("Deposit Now");
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            validationLabel.setText("❌ Lỗi kết nối. Vui lòng thử lại.");
            depositButton.setDisable(false);
            depositButton.setText("Deposit Now");
        }));

        new Thread(task).start();
    }

    @FXML
    private void handleClose() {
        ((Stage) closeButton.getScene().getWindow()).close();
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private void loadBalance() {
        Task<Double> task = new Task<>() {
            @Override
            protected Double call() {
                return UserDAO.getBalance(userId);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            currentBalance = task.getValue();
            updateBalanceLabel();
        }));
        new Thread(task).start();
    }

    private void updateBalanceLabel() {
        balanceLabel.setText(formatMoney(currentBalance) + " USD");
    }

    private static String formatMoney(double amount) {
        return String.format("%,.2f", amount);
    }
}