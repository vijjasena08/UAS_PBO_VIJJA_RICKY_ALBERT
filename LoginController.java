package main.java.controller;

import java.sql.SQLException;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import main.java.database.KasirDAO;
import main.java.model.Kasir;

/**
 * Controller login_form.fxml (Login Kasir).
 * Password dicocokkan dengan hash BCrypt di tabel kasir.
 */
public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label lblStatus;

    private final KasirDAO kasirDAO = new KasirDAO();

    @FXML
    private void handleSignIn() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Username dan password wajib diisi.");
            return;
        }
        try {
            Kasir kasir = kasirDAO.login(username, password);
            if (kasir == null) {
                lblStatus.setText("Username atau password salah.");
                passwordField.clear();
                return;
            }
            MainWindowController.showMainWindow(kasir);
        } catch (SQLException ex) {
            lblStatus.setText("Koneksi database gagal: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
