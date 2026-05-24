package com.example.auctionmanagementsystem.controller;

import com.example.auctionmanagementsystem.dao.UserDAO;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXPasswordField;
import io.github.palexdev.materialfx.controls.MFXTextField;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;

/** Controller for the sign-up screen ({@code auction_signup.fxml}). */
public class SignupController {

    private static final String EMAIL_REGEX =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String PHONE_REGEX = "[+\\d\\s\\-()]+";

    // ---------------------------------------------------------------------------
    // FXML fields
    // ---------------------------------------------------------------------------

    @FXML private ToggleButton     bidderToggle;
    @FXML private ToggleButton     sellerToggle;
    @FXML private MFXTextField     firstNameField;
    @FXML private MFXTextField     lastNameField;
    @FXML private MFXTextField     usernameField;
    @FXML private MFXTextField     emailField;
    @FXML private MFXTextField     phoneField;
    @FXML private MFXPasswordField passwordField;
    @FXML private MFXPasswordField confirmPasswordField;
    @FXML private MFXTextField     addressField;
    @FXML private CheckBox         termsCheckBox;
    @FXML private Label            firstNameError;
    @FXML private Label            lastNameError;
    @FXML private Label            usernameError;
    @FXML private Label            emailError;
    @FXML private Label            phoneError;
    @FXML private Label            passwordError;
    @FXML private Label            confirmPasswordError;
    @FXML private Label            termsError;
    @FXML private Label            generalError;
    @FXML private MFXButton        loginButton;
    @FXML private MFXButton        signupButton;

    // ---------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------

    @FXML
    public void initialize() {
        if (signupButton != null) signupButton.setOnAction(e -> handleSignup());
        if (loginButton  != null) loginButton.setOnAction(e  -> goToLogin());

        // Role toggles are mutually exclusive
        if (bidderToggle != null) {
            bidderToggle.setOnAction(e -> {
                bidderToggle.setSelected(true);
                if (sellerToggle != null) sellerToggle.setSelected(false);
            });
        }
        if (sellerToggle != null) {
            sellerToggle.setOnAction(e -> {
                sellerToggle.setSelected(true);
                if (bidderToggle != null) bidderToggle.setSelected(false);
            });
        }
    }

    // ---------------------------------------------------------------------------
    // Handlers
    // ---------------------------------------------------------------------------

    @FXML private void onRoleToggle() {}
    @FXML private void onTermsClick(MouseEvent event) {}

    // FXML backward-compatibility aliases
    @FXML private void onLoginButtonClick()  { goToLogin(); }
    @FXML private void onSignupButtonClick() { handleSignup(); }

    private void goToLogin() {
        NavigationUtil.goTo(loginButton, NavigationUtil.LOGIN);
    }

    private void handleSignup() {
        if (!validateForm()) return;
        setButtonState(false, "Đang đăng ký...");
        hideLabel(generalError);

        final String  firstName = firstNameField.getText().trim();
        final String  lastName  = lastNameField.getText().trim();
        final String  username  = usernameField.getText().trim();
        final String  email     = emailField.getText().trim();
        final String  phone     = phoneField.getText().trim();
        final String  password  = passwordField.getText();
        final String  address   = addressField != null ? addressField.getText().trim() : "";
        final boolean isSeller  = sellerToggle != null && sellerToggle.isSelected();

        Task<RegisterResult> task = new Task<>() {
            @Override
            protected RegisterResult call() {
                if (UserDAO.usernameExists(username)) return RegisterResult.USERNAME_TAKEN;
                if (UserDAO.emailExists(email))       return RegisterResult.EMAIL_TAKEN;
                boolean ok = isSeller
                        ? UserDAO.registerSeller(firstName, lastName, username, email, phone, password, address)
                        : UserDAO.register(firstName, lastName, username, email, phone, password, address);
                return ok ? RegisterResult.SUCCESS : RegisterResult.DB_ERROR;
            }
        };

        task.setOnSucceeded(e -> {
            switch (task.getValue()) {
                case SUCCESS        -> NavigationUtil.goTo(signupButton, NavigationUtil.LOGIN);
                case USERNAME_TAKEN -> { showLabel(usernameError, "Tên đăng nhập đã tồn tại."); setButtonState(true, "Create Account"); }
                case EMAIL_TAKEN    -> { showLabel(emailError,    "Email đã được sử dụng.");    setButtonState(true, "Create Account"); }
                case DB_ERROR       -> { showGeneralError("Đăng ký thất bại. Vui lòng thử lại."); setButtonState(true, "Create Account"); }
            }
        });

        task.setOnFailed(e -> {
            showGeneralError("Lỗi kết nối. Vui lòng thử lại.");
            setButtonState(true, "Create Account");
            if (task.getException() != null) task.getException().printStackTrace();
        });

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------------------
    // Validation
    // ---------------------------------------------------------------------------

    private boolean validateForm() {
        clearErrors();
        boolean valid = true;

        if (firstNameField.getText().trim().isEmpty()) {
            showLabel(firstNameError, "Vui lòng nhập họ."); valid = false;
        }
        if (lastNameField.getText().trim().isEmpty()) {
            showLabel(lastNameError, "Vui lòng nhập tên."); valid = false;
        }

        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            showLabel(usernameError, "Vui lòng nhập tên đăng nhập."); valid = false;
        } else if (username.length() < 4) {
            showLabel(usernameError, "Tên đăng nhập tối thiểu 4 ký tự."); valid = false;
        } else if (username.contains(" ")) {
            showLabel(usernameError, "Tên đăng nhập không được chứa khoảng trắng."); valid = false;
        }

        String email = emailField.getText().trim();
        if (email.isEmpty()) {
            showLabel(emailError, "Vui lòng nhập email."); valid = false;
        } else if (!email.matches(EMAIL_REGEX)) {
            showLabel(emailError, "Email không hợp lệ."); valid = false;
        }

        String phone = phoneField.getText().trim();
        if (phone.isEmpty()) {
            showLabel(phoneError, "Vui lòng nhập số điện thoại."); valid = false;
        } else if (!phone.matches(PHONE_REGEX)) {
            showLabel(phoneError, "Số điện thoại không hợp lệ."); valid = false;
        }

        String password = passwordField.getText();
        if (password.length() < 8) {
            showLabel(passwordError, "Mật khẩu phải có ít nhất 8 ký tự."); valid = false;
        } else if (!password.matches(".*[a-zA-Z].*") || !password.matches(".*\\d.*")) {
            showLabel(passwordError, "Mật khẩu phải chứa chữ và số."); valid = false;
        }

        if (!password.equals(confirmPasswordField.getText())) {
            showLabel(confirmPasswordError, "Mật khẩu xác nhận không khớp."); valid = false;
        }
        if (termsCheckBox != null && !termsCheckBox.isSelected()) {
            showLabel(termsError, "Bạn phải đồng ý điều khoản sử dụng."); valid = false;
        }

        return valid;
    }

    // ---------------------------------------------------------------------------
    // UI helpers
    // ---------------------------------------------------------------------------

    private void showLabel(Label label, String message) {
        if (label == null) return;
        label.setText(message);
        label.setVisible(true);
        label.setManaged(true);
    }

    private void hideLabel(Label label) {
        if (label == null) return;
        label.setText("");
        label.setVisible(false);
        label.setManaged(false);
    }

    private void clearErrors() {
        Label[] labels = {
                firstNameError, lastNameError, usernameError, emailError,
                phoneError, passwordError, confirmPasswordError, termsError, generalError
        };
        for (Label l : labels) hideLabel(l);
    }

    private void showGeneralError(String message) {
        Platform.runLater(() -> {
            if (generalError != null) {
                generalError.setText(message);
                generalError.setStyle("-fx-text-fill: #FF6B6B;");
                generalError.setVisible(true);
                generalError.setManaged(true);
            }
        });
    }

    private void setButtonState(boolean enabled, String text) {
        Platform.runLater(() -> {
            if (signupButton != null) {
                signupButton.setDisable(!enabled);
                signupButton.setText(text);
            }
        });
    }

    // ---------------------------------------------------------------------------
    // Enum
    // ---------------------------------------------------------------------------

    private enum RegisterResult {
        SUCCESS, USERNAME_TAKEN, EMAIL_TAKEN, DB_ERROR
    }
}