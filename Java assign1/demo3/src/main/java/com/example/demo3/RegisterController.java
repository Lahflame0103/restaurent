package com.example.demo3;

import javafx.animation.*;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class RegisterController implements Initializable {

    @FXML private VBox          registerCard;
    @FXML private Label         logoLabel;
    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label         statusLabel;
    @FXML private Button        registerButton;

    private Stage primaryStage;

    public void setPrimaryStage(Stage stage) {
        this.primaryStage = stage;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        playEntryAnimation();
        playLogoAnimation();
    }

    // ── FXML Handlers ─────────────────────────────────────────────────────────

    @FXML
    private void onRegisterClicked() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        String confirm  = confirmPasswordField.getText().trim();

        if (username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            showStatus("⚠  Please fill in all fields.", false);
            return;
        }
        if (username.length() < 3) {
            showStatus("⚠  Username must be at least 3 characters.", false);
            return;
        }
        if (password.length() < 6) {
            showStatus("⚠  Password must be at least 6 characters.", false);
            return;
        }
        if (!password.equals(confirm)) {
            showStatus("✖  Passwords do not match.", false);
            playShakeAnimation();
            return;
        }

        Database.RegisterResult result = Database.registerUser(username, password);

        switch (result) {
            case SUCCESS:
                showStatus("✅  Account created! Redirecting to login...", true);
                PauseTransition pause = new PauseTransition(Duration.seconds(1.5));
                pause.setOnFinished(e -> onGoToLogin());
                pause.play();
                break;
            case USERNAME_TAKEN:
                showStatus("✖  Username '" + username + "' is already taken.", false);
                playShakeAnimation();
                break;
            case DB_ERROR:
                showStatus("✖  Database error. Check your MySQL connection.", false);
                break;
        }
    }

    @FXML
    private void onGoToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("Login.fxml")
            );
            Parent root = loader.load();
            LoginController lc = loader.getController();
            lc.setPrimaryStage(primaryStage);

            Scene scene = new Scene(root, 480, 640);
            primaryStage.setScene(scene);
            primaryStage.setTitle("La Maison – Login");
            primaryStage.setResizable(false);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void showStatus(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
        statusLabel.setStyle(success
                ? "-fx-text-fill: #C9A84C; -fx-font-size: 12;"
                : "-fx-text-fill: #FF6B6B; -fx-font-size: 12;");
    }

    private void playEntryAnimation() {
        registerCard.setTranslateY(40);
        FadeTransition fade = new FadeTransition(Duration.seconds(1.1), registerCard);
        fade.setFromValue(0); fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.seconds(1.1), registerCard);
        slide.setFromY(40); slide.setToY(0);
        new ParallelTransition(fade, slide).play();
    }

    private void playLogoAnimation() {
        RotateTransition rotate = new RotateTransition(Duration.seconds(1.3), logoLabel);
        rotate.setFromAngle(-14); rotate.setToAngle(14);
        rotate.setAutoReverse(true);
        rotate.setCycleCount(Animation.INDEFINITE);
        rotate.play();
    }

    private void playShakeAnimation() {
        TranslateTransition shake = new TranslateTransition(Duration.millis(55), registerCard);
        shake.setFromX(-10); shake.setToX(10);
        shake.setAutoReverse(true); shake.setCycleCount(6);
        shake.setOnFinished(e -> registerCard.setTranslateX(0));
        shake.play();
    }
}