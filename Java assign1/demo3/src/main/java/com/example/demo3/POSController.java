package com.example.demo3;

import javafx.animation.*;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.*;
import javafx.util.Duration;

import java.io.*;
import java.net.URL;
import java.time.*;
import java.time.format.*;
import java.util.*;

public class POSController implements Initializable {

    // ══════════════════════════════════════════════════════════════════════════
    //  FXML Controls
    // ══════════════════════════════════════════════════════════════════════════

    @FXML private Label clockLabel;

    @FXML private CheckBox cbSteak, cbChicken, cbSalmon, cbSalad, cbLasagna, cbStew;

    @FXML private RadioButton rbCheesecake, rbCremeBrulee, rbLavaCake, rbIceCream, rbAppleTart;

    @FXML private ComboBox<String> drinksCombo;

    @FXML private TextArea  receiptArea;
    @FXML private Label     totalLabel;
    @FXML private TextField cashField;
    @FXML private Label     changeLabel;
    @FXML private Label     statusLabel;

    // ══════════════════════════════════════════════════════════════════════════
    //  Price Maps
    // ══════════════════════════════════════════════════════════════════════════

    private final Map<String, Double> dinnerPrices  = new LinkedHashMap<>();
    private final Map<String, Double> dessertPrices = new LinkedHashMap<>();
    private final Map<String, Double> drinkPrices   = new LinkedHashMap<>();

    private Stage       primaryStage;
    private Timeline    clockTimeline;
    private final ToggleGroup dessertGroup = new ToggleGroup();

    /** Tracks who is logged in — set by LoginController after loading this screen. */
    private String loggedInUser = "admin";

    // Auto-save .txt log path
    private static final String LOG_DIR  = "transactions";
    private static final String LOG_FILE = LOG_DIR + File.separator + "transactions_log.txt";

    // ══════════════════════════════════════════════════════════════════════════
    //  Initialization
    // ══════════════════════════════════════════════════════════════════════════

    public void setPrimaryStage(Stage stage)    { this.primaryStage  = stage; }
    public void setLoggedInUser(String username) { this.loggedInUser  = username; }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        buildPriceMaps();
        setupDessertToggleGroup();
        setupDrinksCombo();
        startClock();
        ensureLogDirectory();
        updateReceipt();
    }

    private void buildPriceMaps() {
        dinnerPrices.put("cbSteak",   18.99);
        dinnerPrices.put("cbChicken", 14.99);
        dinnerPrices.put("cbSalmon",  16.99);
        dinnerPrices.put("cbSalad",    9.99);
        dinnerPrices.put("cbLasagna", 13.99);
        dinnerPrices.put("cbStew",    15.99);

        dessertPrices.put("rbCheesecake",  7.99);
        dessertPrices.put("rbCremeBrulee", 8.99);
        dessertPrices.put("rbLavaCake",    6.99);
        dessertPrices.put("rbIceCream",    5.99);
        dessertPrices.put("rbAppleTart",   7.49);

        drinkPrices.put("Soft Drink",    2.99);
        drinkPrices.put("Fresh Juice",   3.99);
        drinkPrices.put("Coffee",        3.49);
        drinkPrices.put("Tea",           2.99);
        drinkPrices.put("Cocktail",      8.99);
        drinkPrices.put("Glass of Wine", 9.99);
        drinkPrices.put("Mineral Water", 1.99);
    }

    private void setupDessertToggleGroup() {
        rbCheesecake.setToggleGroup(dessertGroup);
        rbCremeBrulee.setToggleGroup(dessertGroup);
        rbLavaCake.setToggleGroup(dessertGroup);
        rbIceCream.setToggleGroup(dessertGroup);
        rbAppleTart.setToggleGroup(dessertGroup);
    }

    private void setupDrinksCombo() {
        drinksCombo.setItems(FXCollections.observableArrayList(
                "-- Select a Drink --",
                "Soft Drink       •  M 2.99",
                "Fresh Juice      •  M 3.99",
                "Coffee           •  M 3.49",
                "Tea              •  M 2.99",
                "Cocktail         •  M 8.99",
                "Glass of Wine    •  M 9.99",
                "Mineral Water    •  M 1.99"
        ));
        drinksCombo.getSelectionModel().selectFirst();
    }

    private void ensureLogDirectory() {
        File dir = new File(LOG_DIR);
        if (!dir.exists()) dir.mkdirs();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  FXML Event Handlers
    // ══════════════════════════════════════════════════════════════════════════

    @FXML private void onItemChanged() { updateReceipt(); }

    @FXML private void onCashTyped()   { updateChange(calculateTotal()); }

    @FXML
    private void onSaveReceipt() {
        double total = calculateTotal();
        if (total == 0) {
            showAlert(Alert.AlertType.WARNING, "No Items",
                    "Please select at least one item before saving.");
            return;
        }
        double cash = parseCash();
        if (cash < 0) {
            showAlert(Alert.AlertType.ERROR, "Invalid Amount",
                    "Please enter a valid cash amount.");
            return;
        }
        if (cash < total) {
            showAlert(Alert.AlertType.ERROR, "Insufficient Cash",
                    String.format("Cash (M %.2f) is less than total (M %.2f).", cash, total));
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Receipt");
        chooser.setInitialFileName("Receipt_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files (*.txt)", "*.txt"));

        File file = chooser.showSaveDialog(primaryStage);
        if (file != null) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                pw.print(receiptArea.getText());
                setStatus("💾  Receipt saved: " + file.getName());
                showAlert(Alert.AlertType.INFORMATION, "Saved",
                        "Receipt saved to:\n" + file.getAbsolutePath());
            } catch (IOException ex) {
                showAlert(Alert.AlertType.ERROR, "Save Error", "Could not save:\n" + ex.getMessage());
            }
        }
    }

    @FXML
    private void onReset() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reset Order");
        confirm.setHeaderText("Clear all selected items?");
        confirm.setContentText("This will reset the entire current order.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) resetAll();
        });
    }

    @FXML
    private void onExit() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Exit");
        confirm.setHeaderText("Exit La Maison POS?");
        confirm.setContentText("Unsaved data will be lost.");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                if (clockTimeline != null) clockTimeline.stop();
                primaryStage.close();
            }
        });
    }

    @FXML
    private void onLogout() {
        try {
            if (clockTimeline != null) clockTimeline.stop();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("LoginScreen.fxml"));
            Parent root = loader.load();
            LoginController lc = loader.getController();
            lc.setPrimaryStage(primaryStage);
            Scene scene = new Scene(root, 480, 640);
            primaryStage.setScene(scene);
            primaryStage.setTitle("La Maison Restaurant – Login");
            primaryStage.setResizable(false);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Core Logic
    // ══════════════════════════════════════════════════════════════════════════

    private double calculateTotal() {
        double total = 0;

        CheckBox[] cbs  = {cbSteak, cbChicken, cbSalmon, cbSalad, cbLasagna, cbStew};
        String[]   cIds = {"cbSteak","cbChicken","cbSalmon","cbSalad","cbLasagna","cbStew"};
        for (int i = 0; i < cbs.length; i++) {
            if (cbs[i].isSelected()) total += dinnerPrices.get(cIds[i]);
        }

        RadioButton[] rbs   = {rbCheesecake, rbCremeBrulee, rbLavaCake, rbIceCream, rbAppleTart};
        String[]      rbIds = {"rbCheesecake","rbCremeBrulee","rbLavaCake","rbIceCream","rbAppleTart"};
        for (int i = 0; i < rbs.length; i++) {
            if (rbs[i].isSelected()) { total += dessertPrices.get(rbIds[i]); break; }
        }

        String drinkSel = drinksCombo.getSelectionModel().getSelectedItem();
        if (drinkSel != null && !drinkSel.startsWith("--")) {
            String drinkName = drinkSel.split("  •")[0].trim().replaceAll("\\s{2,}", " ").trim();
            total += drinkPrices.getOrDefault(drinkName, 0.0);
        }

        return total;
    }

    private void updateReceipt() {
        double total = calculateTotal();
        totalLabel.setText(String.format("TOTAL:  M %.2f", total));
        updateChange(total);
        buildReceiptText(total);
    }

    private void updateChange(double total) {
        double cash  = parseCash();
        String green = "-fx-text-fill: #7BE0A0; -fx-font-size: 15; -fx-font-weight: bold;" +
                "-fx-padding: 7 9 7 9; -fx-background-color: rgba(123,224,160,0.08); -fx-background-radius: 7;";
        String red   = "-fx-text-fill: #FF6B6B; -fx-font-size: 15; -fx-font-weight: bold;" +
                "-fx-padding: 7 9 7 9; -fx-background-color: rgba(255,107,107,0.08); -fx-background-radius: 7;";

        if (cash < 0) {
            changeLabel.setText("⚠  Invalid amount");
            changeLabel.setStyle(red);
            return;
        }
        double change = cash - total;
        if (change < 0) {
            changeLabel.setText(String.format("⚠  Short  M %.2f", Math.abs(change)));
            changeLabel.setStyle(red);
        } else {
            changeLabel.setText(String.format("Change:  M %.2f  ✅", change));
            changeLabel.setStyle(green);
        }
    }

    private void buildReceiptText(double total) {
        String now = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy  HH:mm:ss"));

        StringBuilder sb        = new StringBuilder();
        StringBuilder itemsList = new StringBuilder(); // for MySQL items column
        boolean hasItems = false;

        sb.append("===========================================\n");
        sb.append("          LA MAISON RESTAURANT            \n");
        sb.append("          Fine Dining Experience          \n");
        sb.append("===========================================\n");
        sb.append("  Date/Time : ").append(now).append("\n");
        sb.append("  Served by : ").append(loggedInUser).append("\n");
        sb.append("-------------------------------------------\n");

        // ── Dinner ────────────────────────────────────────────────────────────
        CheckBox[] cbs    = {cbSteak, cbChicken, cbSalmon, cbSalad, cbLasagna, cbStew};
        String[]   cIds   = {"cbSteak","cbChicken","cbSalmon","cbSalad","cbLasagna","cbStew"};
        String[]   cNames = {"Grilled Steak","Roast Chicken","Baked Salmon",
                "Caesar Salad","Beef Lasagna","Lamb Stew"};
        boolean dinnerHeader = false;
        for (int i = 0; i < cbs.length; i++) {
            if (cbs[i].isSelected()) {
                if (!dinnerHeader) { sb.append("  [DINNER]\n"); dinnerHeader = true; }
                sb.append(String.format("  %-24s M %6.2f%n", cNames[i], dinnerPrices.get(cIds[i])));
                if (itemsList.length() > 0) itemsList.append(", ");
                itemsList.append(cNames[i]);
                hasItems = true;
            }
        }

        // ── Dessert ───────────────────────────────────────────────────────────
        RadioButton[] rbs    = {rbCheesecake, rbCremeBrulee, rbLavaCake, rbIceCream, rbAppleTart};
        String[]      rbIds  = {"rbCheesecake","rbCremeBrulee","rbLavaCake","rbIceCream","rbAppleTart"};
        String[]      rbNames= {"Cheesecake","Creme Brulee","Choc Lava Cake","Ice Cream Sundae","Apple Tart"};
        for (int i = 0; i < rbs.length; i++) {
            if (rbs[i].isSelected()) {
                sb.append("  [DESSERT]\n");
                sb.append(String.format("  %-24s M %6.2f%n", rbNames[i], dessertPrices.get(rbIds[i])));
                if (itemsList.length() > 0) itemsList.append(", ");
                itemsList.append(rbNames[i]);
                hasItems = true;
                break;
            }
        }

        // ── Drink ─────────────────────────────────────────────────────────────
        String drinkSel = drinksCombo.getSelectionModel().getSelectedItem();
        if (drinkSel != null && !drinkSel.startsWith("--")) {
            String drinkName = drinkSel.split("  •")[0].trim().replaceAll("\\s{2,}", " ").trim();
            double dp = drinkPrices.getOrDefault(drinkName, 0.0);
            sb.append("  [DRINK]\n");
            sb.append(String.format("  %-24s M %6.2f%n", drinkName, dp));
            if (itemsList.length() > 0) itemsList.append(", ");
            itemsList.append(drinkName);
            hasItems = true;
        }

        if (!hasItems) sb.append("  (No items selected yet)\n");

        sb.append("-------------------------------------------\n");
        sb.append(String.format("  %-24s M %6.2f%n", "TOTAL:", total));

        double cash = parseCash();
        if (cash >= 0) {
            sb.append(String.format("  %-24s M %6.2f%n", "Cash Tendered:", cash));
            sb.append(String.format("  %-24s M %6.2f%n", "Change:", Math.max(0, cash - total)));
        }

        sb.append("===========================================\n");
        sb.append("     Thank you for dining with us!        \n");
        sb.append("===========================================\n");

        receiptArea.setText(sb.toString());

        // ── Save transaction when items are selected ───────────────────────────
        if (hasItems) {
            double cashVal   = Math.max(0, cash);
            double changeVal = Math.max(0, cash - total);

            // 1. Save to MySQL transactions table
            boolean dbSaved = Database.saveTransaction(
                    itemsList.toString(), total, cashVal, changeVal, loggedInUser);

            // 2. Auto-append to .txt log file
            autoSaveToTxt(sb.toString());

            if (dbSaved) {
                setStatus("📝  Transaction saved to DB & log — " +
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            } else {
                setStatus("⚠  Saved to log file only (DB error) — " +
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            }
        }
    }

    /**
     * Appends the receipt text to transactions/transactions_log.txt.
     * All orders accumulate — file is never overwritten.
     */
    private void autoSaveToTxt(String receiptText) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            pw.println(receiptText);
            pw.println(); // blank line between orders
        } catch (IOException e) {
            System.err.println("[LOG] .txt auto-save failed: " + e.getMessage());
        }
    }

    private void resetAll() {
        cbSteak.setSelected(false); cbChicken.setSelected(false);
        cbSalmon.setSelected(false); cbSalad.setSelected(false);
        cbLasagna.setSelected(false); cbStew.setSelected(false);
        dessertGroup.selectToggle(null);
        drinksCombo.getSelectionModel().selectFirst();
        cashField.clear();
        totalLabel.setText("TOTAL:  M 0.00");
        changeLabel.setText("Change:  M 0.00");
        changeLabel.setStyle("-fx-text-fill: #7BE0A0; -fx-font-size: 15; -fx-font-weight: bold;" +
                "-fx-padding: 7 9 7 9; -fx-background-color: rgba(123,224,160,0.08); -fx-background-radius: 7;");
        receiptArea.clear();
        setStatus("🔄  Order reset — ready for new customer.");
    }

    private double parseCash() {
        String t = cashField.getText().trim();
        if (t.isEmpty()) return 0;
        try { return Double.parseDouble(t); }
        catch (NumberFormatException e) { return -1; }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Clock
    // ══════════════════════════════════════════════════════════════════════════

    private void startClock() {
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                clockLabel.setText("🕐  " +
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
        ));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
        clockLabel.setText("🕐  " +
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Helpers
    // ══════════════════════════════════════════════════════════════════════════

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void setStatus(String msg) { statusLabel.setText(msg); }
}