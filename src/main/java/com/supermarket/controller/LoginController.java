package com.supermarket.controller;

import com.supermarket.dao.EmployeeDAO;
import com.supermarket.dao.UserDAO;
import com.supermarket.model.User;
import com.supermarket.util.AppSession;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.Objects;

public class LoginController {
    @FXML private TextField loginUsername;
    @FXML private PasswordField loginPassword;
    @FXML private Label loginMessage;

    @FXML private TextField signupEmployeeId;
    @FXML private TextField signupFullName;
    @FXML private TextField signupCnic;
    @FXML private TextField signupPhone;
    @FXML private TextField signupEmail;
    @FXML private TextArea signupAddress;
    @FXML private ComboBox<String> signupGender;
    @FXML private DatePicker signupDob;
    @FXML private DatePicker signupJoiningDate;
    @FXML private ComboBox<String> signupRole;
    @FXML private ComboBox<String> signupShift;
    @FXML private TextField signupUsername;
    @FXML private PasswordField signupPassword;
    @FXML private Label signupMessage;

    private final UserDAO userDAO = new UserDAO();
    private final EmployeeDAO employeeDAO = new EmployeeDAO();

    @FXML
    private void initialize() {
        signupGender.getItems().addAll("Male", "Female", "Other");
        signupRole.getItems().addAll("CASHIER", "INVENTORY_STAFF");
        signupShift.getItems().addAll("Morning 08:00 - 16:00", "Evening 16:00 - 00:00", "Night 00:00 - 08:00");
        signupGender.setValue("Male");
        signupRole.setValue("CASHIER");
        signupShift.setValue("Morning 08:00 - 16:00");
        signupJoiningDate.setValue(LocalDate.now());
    }

    @FXML
    private void handleLogin() {
        try {
            User user = userDAO.login(loginUsername.getText(), loginPassword.getText());
            AppSession.login(user);
            openDashboard();
        } catch (Exception ex) {
            loginMessage.setText(userMessage(ex));
        }
    }

    @FXML
    private void handleSignup() {
        try {
            employeeDAO.addEmployee(
                    text(signupEmployeeId), text(signupFullName), text(signupCnic), text(signupPhone), text(signupEmail),
                    signupAddress.getText(), signupGender.getValue(), signupDob.getValue(), signupJoiningDate.getValue(),
                    signupRole.getValue(), signupShift.getValue(), text(signupUsername), signupPassword.getText()
            );
            signupMessage.setText("Account created successfully. You can now login.");
            signupPassword.clear();
        } catch (Exception ex) {
            signupMessage.setText(userMessage(ex));
        }
    }

    private void openDashboard() throws Exception {
        Parent root = FXMLLoader.load(Objects.requireNonNull(getClass().getResource("/com/supermarket/view/Dashboard.fxml")));
        Scene scene = new Scene(root, 1280, 760);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/com/supermarket/css/modern-theme.css")).toExternalForm());
        Stage stage = (Stage) loginUsername.getScene().getWindow();
        stage.setTitle("Smart Supermarket Management System - " + AppSession.getCurrentUserName());
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    private String text(TextInputControl control) { return control.getText() == null ? "" : control.getText().trim(); }

    private String userMessage(Exception ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? ex.toString() : cause.getMessage();
    }
}
