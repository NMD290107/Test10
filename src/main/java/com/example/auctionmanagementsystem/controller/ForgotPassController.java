package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.UserDAO;
import com.example.auctionmanagementsystem.service.EmailService;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXPasswordField;
import io.github.palexdev.materialfx.controls.MFXTextField;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Controller for the forgot-password popup ({@code forgotpass.fxml}).
 *
 * <p>Two-step flow:
 * <ol>
 *   <li>User enters their email → system sends a 6-digit OTP.
 *   <li>User enters OTP + new password → system resets the password.
 * </ol>
 */
public class ForgotPassController {

    private static final String EMAIL_REGEX =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    /** Seconds the resend button is disabled after sending an OTP. */
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    // ---------------------------------------------------------------------------
    // FXML fields
    // ---------------------------------------------------------------------------

    @FXML private MFXTextField     emailField;
    @FXML private MFXTextField     codeField;
    @FXML private MFXPasswordField passwordField;
    @FXML private MFXPasswordField confirmPasswordField;
    @FXML private MFXButton        sendCodeButton;
    @FXML private MFXButton        okButton;
    @FXML private MFXButton        closeButton;
    @FXML private Label            unValidLabel;
    @FXML private Label            pwValidLabel;
    @FXML private Label            statusLabel;

    // ---------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------

    /** Set after a successful OTP send; used in step 2 to identify the account. */
    private String verifiedEmail;

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        hideLabel(unValidLabel);
        hideLabel(pwValidLabel);
        hideLabel(statusLabel);

        if (sendCodeButton != null) sendCodeButton.setOnAction(e -> handleSendCode());
        if (okButton       != null) okButton.setOnAction(e       -> handleResetPassword());
        if (closeButton    != null) closeButton.setOnAction(e    -> closePopup());
    }

    // ---------------------------------------------------------------------------
    // Step 1 — send OTP
    // ---------------------------------------------------------------------------

    private void handleSendCode() {
        hideLabel(unValidLabel);
        hideLabel(statusLabel);

        String email = emailField != null ? emailField.getText().trim() : "";

        if (email.isEmpty()) {
            showError(unValidLabel, "Vui lòng nhập email."); return;
        }
        if (!email.matches(EMAIL_REGEX)) {
            showError(unValidLabel, "Email không hợp lệ."); return;
        }

        setSendCodeState(false, "Đang gửi...");

        Task<SendCodeResult> task = new Task<>() {
            @Override
            protected SendCodeResult call() {
                if (!UserDAO.emailExistsForReset(email)) return SendCodeResult.EMAIL_NOT_FOUND;

                String code      = EmailService.generateCode();
                long   expiresAt = System.currentTimeMillis() + EmailService.OTP_EXPIRE_MS;

                if (!UserDAO.saveResetCode(email, code, expiresAt)) return SendCodeResult.DB_ERROR;
                if (!EmailService.sendResetCode(email, code))       return SendCodeResult.EMAIL_SEND_FAIL;

                return SendCodeResult.SUCCESS;
            }
        };

        task.setOnSucceeded(e -> {
            switch (task.getValue()) {
                case SUCCESS -> {
                    verifiedEmail = email;
                    showStatus("✅ OTP đã được gửi đến email của bạn.", true);
                    startResendCooldown();
                }
                case EMAIL_NOT_FOUND -> { showError(unValidLabel, "Email chưa được đăng ký."); setSendCodeState(true, "Send Code"); }
                case DB_ERROR        -> { showStatus("❌ Lỗi hệ thống.", false);               setSendCodeState(true, "Send Code"); }
                case EMAIL_SEND_FAIL -> { showStatus("❌ Không thể gửi email.", false);         setSendCodeState(true, "Send Code"); }
            }
        });

        task.setOnFailed(e -> {
            showStatus("❌ Có lỗi xảy ra.", false);
            setSendCodeState(true, "Send Code");
            if (task.getException() != null) task.getException().printStackTrace();
        });

        startDaemon(task);
    }

    // ---------------------------------------------------------------------------
    // Step 2 — reset password
    // ---------------------------------------------------------------------------

    private void handleResetPassword() {
        hideLabel(unValidLabel);
        hideLabel(pwValidLabel);
        hideLabel(statusLabel);

        String code            = codeField            != null ? codeField.getText().trim()            : "";
        String password        = passwordField        != null ? passwordField.getText()               : "";
        String confirmPassword = confirmPasswordField != null ? confirmPasswordField.getText()        : "";

        if (verifiedEmail == null)          { showError(unValidLabel, "Vui lòng gửi OTP trước.");            return; }
        if (code.isEmpty())                  { showError(unValidLabel, "Vui lòng nhập OTP.");                  return; }
        if (!code.matches("\\d{6}"))         { showError(unValidLabel, "OTP phải gồm 6 chữ số.");              return; }
        if (password.length() < 8)           { showError(pwValidLabel, "Mật khẩu phải có ít nhất 8 ký tự.");  return; }
        if (!password.equals(confirmPassword)){ showError(pwValidLabel, "Mật khẩu xác nhận không khớp.");     return; }

        setOkButtonState(false, "Đang lưu...");
        final String emailToReset = verifiedEmail;

        Task<ResetResult> task = new Task<>() {
            @Override
            protected ResetResult call() {
                if (!UserDAO.verifyResetCode(emailToReset, code)) return ResetResult.INVALID_CODE;
                return UserDAO.resetPassword(emailToReset, code, password)
                        ? ResetResult.SUCCESS
                        : ResetResult.DB_ERROR;
            }
        };

        task.setOnSucceeded(e -> {
            switch (task.getValue()) {
                case SUCCESS -> {
                    showStatus("✅ Đổi mật khẩu thành công.", true);
                    // Auto-close after 2 seconds
                    PauseTransition delay = new PauseTransition(Duration.seconds(2));
                    delay.setOnFinished(ev -> closePopup());
                    delay.play();
                }
                case INVALID_CODE -> { showError(unValidLabel, "OTP không đúng hoặc đã hết hạn."); setOkButtonState(true, "Save New Password"); }
                case DB_ERROR     -> { showStatus("❌ Không thể cập nhật mật khẩu.", false);        setOkButtonState(true, "Save New Password"); }
            }
        });

        task.setOnFailed(e -> {
            showStatus("❌ Có lỗi xảy ra.", false);
            setOkButtonState(true, "Save New Password");
            if (task.getException() != null) task.getException().printStackTrace();
        });

        startDaemon(task);
    }

    // ---------------------------------------------------------------------------
    // Resend cooldown
    // ---------------------------------------------------------------------------

    private void startResendCooldown() {
        Thread t = new Thread(() -> {
            for (int i = RESEND_COOLDOWN_SECONDS; i >= 1; i--) {
                final int sec = i;
                Platform.runLater(() -> {
                    if (sendCodeButton != null) sendCodeButton.setText("Gửi lại sau " + sec + "s");
                });
                try { Thread.sleep(1000); } catch (InterruptedException ex) { break; }
            }
            Platform.runLater(() -> setSendCodeState(true, "Send Code"));
        });
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------------------
    // Close
    // ---------------------------------------------------------------------------

    @FXML private void handleClose() { closePopup(); }

    private void closePopup() {
        if (closeButton != null && closeButton.getScene() != null) {
            ((Stage) closeButton.getScene().getWindow()).close();
        }
    }

    // ---------------------------------------------------------------------------
    // UI helpers
    // ---------------------------------------------------------------------------

    private void showError(Label label, String message) {
        if (label == null) return;
        Platform.runLater(() -> {
            label.setText(message);
            label.setStyle("-fx-text-fill: #FF6B6B;");
            label.setVisible(true);
            label.setManaged(true);
        });
    }

    private void showStatus(String message, boolean success) {
        if (statusLabel == null) return;
        Platform.runLater(() -> {
            statusLabel.setText(message);
            statusLabel.setStyle(success ? "-fx-text-fill: #3DBA7F;" : "-fx-text-fill: #FF6B6B;");
            statusLabel.setVisible(true);
            statusLabel.setManaged(true);
        });
    }

    private void hideLabel(Label label) {
        if (label == null) return;
        label.setText("");
        label.setVisible(false);
        label.setManaged(false);
    }

    private void setSendCodeState(boolean enabled, String text) {
        Platform.runLater(() -> {
            if (sendCodeButton != null) {
                sendCodeButton.setDisable(!enabled);
                sendCodeButton.setText(text);
            }
        });
    }

    private void setOkButtonState(boolean enabled, String text) {
        Platform.runLater(() -> {
            if (okButton != null) {
                okButton.setDisable(!enabled);
                okButton.setText(text);
            }
        });
    }

    private static void startDaemon(Task<?> task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------------------
    // Enums
    // ---------------------------------------------------------------------------

    private enum SendCodeResult {
        SUCCESS, EMAIL_NOT_FOUND, DB_ERROR, EMAIL_SEND_FAIL
    }

    private enum ResetResult {
        SUCCESS, INVALID_CODE, DB_ERROR
    }
}