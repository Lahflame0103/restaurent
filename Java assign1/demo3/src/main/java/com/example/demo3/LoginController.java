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

public class LoginController implements Initializable {

    @FXML private VBox          loginCard;
    @FXML private Label         logoLabel;
    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label         errorLabel;
    @FXML private Button        loginButton;

    private Stage primaryStage;

    public void setPrimaryStage(Stage stage) { this.primaryStage = stage; }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        playEntryAnimation();
        playLogoAnimation();
    }

    // ── FXML Handlers ─────────────────────────────────────────────────────────

    @FXML
    private void onUsernameEnter() { passwordField.requestFocus(); }

    @FXML
    private void onLoginClicked() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            showError("⚠  Please fill in all fields.");
            return;
        }

        // Hardcoded admin account
        if (user.equals("admin") && pass.equals("admin123")) {
            openPOSScreen(user);
            return;
        }

        // Check MySQL staff table
        if (Database.validateUser(user, pass)) {
            openPOSScreen(user);
        } else {
            showError("✖  Invalid username or password.");
            playShakeAnimation();
        }
    }

    @FXML
    private void onGoToRegister() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("RegisterScreen.fxml"));
            Parent root = loader.load();
            RegisterController rc = loader.getController();
            rc.setPrimaryStage(primaryStage);
            Scene scene = new Scene(root, 480, 680);
            primaryStage.setScene(scene);
            primaryStage.setTitle("La Maison – Staff Registration");
            primaryStage.setResizable(false);
        } catch (Exception e) {
            showError("Error loading register screen: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    /**
     * Loads the POS screen and passes the logged-in username to it.
     * This username is used in receipts and saved to the transactions table.
     */
    private void openPOSScreen(String username) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("Mainpos.fxml"));
            Parent root = loader.load();

            POSController posController = loader.getController();
            posController.setPrimaryStage(primaryStage);
            posController.setLoggedInUser(username); // ← pass username here

            Scene scene = new Scene(root, 1150, 720);
            primaryStage.setScene(scene);
            primaryStage.setTitle("La Maison – Point of Sale");
            primaryStage.setResizable(true);

        } catch (Exception e) {
            showError("Error loading POS screen: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void playEntryAnimation() {
        loginCard.setTranslateY(40);
        FadeTransition fade = new FadeTransition(Duration.seconds(1.1), loginCard);
        fade.setFromValue(0); fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.seconds(1.1), loginCard);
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
        TranslateTransition shake = new TranslateTransition(Duration.millis(55), loginCard);
        shake.setFromX(-10); shake.setToX(10);
        shake.setAutoReverse(true); shake.setCycleCount(6);
        shake.setOnFinished(e -> loginCard.setTranslateX(0));
        shake.play();
    }
}