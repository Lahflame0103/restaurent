package com.example.demo3;

import java.sql.*;


public class Database {

    // ── CONFIG ────────────────────────────────────────────────────────────────
    private static final String DB_URL  =
            "jdbc:mysql://localhost:3306/lamaison_db";
    private static final String DB_USER = "root";          // your MySQL username
    private static final String DB_PASS = "0987654321";  // your MySQL password
    // ─────────────────────────────────────────────────────────────────────────

    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // ── STAFF: Register ───────────────────────────────────────────────────────

    /**
     * Registers a new staff user into the staff table.
     */
    public static RegisterResult registerUser(String username, String password) {
        String sql = "INSERT INTO staff (username, password) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);
            ps.executeUpdate();
            return RegisterResult.SUCCESS;

        } catch (SQLIntegrityConstraintViolationException e) {
            return RegisterResult.USERNAME_TAKEN;
        } catch (SQLException e) {
            e.printStackTrace();
            return RegisterResult.DB_ERROR;
        }
    }

    // ── STAFF: Login ──────────────────────────────────────────────────────────

    /**
     * Validates login credentials against the staff table.
     */
    public static boolean validateUser(String username, String password) {
        String sql = "SELECT id FROM staff WHERE username = ? AND password = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ── TRANSACTIONS: Save ────────────────────────────────────────────────────

    /**
     * Saves a completed transaction to the transactions table.
     *
     * @param items        summary of ordered items (e.g. "Grilled Steak, Coffee")
     * @param total        order total amount
     * @param cashTendered cash handed by the customer
     * @param changeGiven  change returned to customer
     * @param servedBy     username of the logged-in cashier
     * @return true if saved successfully, false on error
     */
    public static boolean saveTransaction(String items, double total,
                                          double cashTendered, double changeGiven,
                                          String servedBy) {
        String sql = "INSERT INTO transactions " +
                "(items, total, cash_tendered, change_given, served_by) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, items);
            ps.setDouble(2, total);
            ps.setDouble(3, cashTendered);
            ps.setDouble(4, changeGiven);
            ps.setString(5, servedBy);
            ps.executeUpdate();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ── Connection test ───────────────────────────────────────────────────────

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("[DB] Connection failed: " + e.getMessage());
            return false;
        }
    }

    // ── Enums ─────────────────────────────────────────────────────────────────

    public enum RegisterResult {
        SUCCESS,
        USERNAME_TAKEN,
        DB_ERROR
    }
}