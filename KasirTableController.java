package main.java.controller;

import java.sql.SQLException;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.KasirDAO;
import main.java.model.Kasir;

/**
 * Controller kasir_table.fxml (Kelola Kasir) - Secure Password.
 * Password disimpan sebagai hash BCrypt dan TIDAK pernah ditampilkan.
 */
public class KasirTableController {
    @FXML private TextField namaField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TableView<Kasir> kasirTable;
    @FXML private Label lblStatus;

    private final ObservableList<Kasir> data = FXCollections.observableArrayList();
    private final KasirDAO kasirDAO = new KasirDAO();

    @FXML
    public void initialize() {
        try {
            data.addAll(kasirDAO.getAll());
            lblStatus.setText("Status: Connected to PostgreSQL successfully!");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Connection failed! " + ex.getMessage());
            ex.printStackTrace();
        }
        kasirTable.setItems(data);

        kasirTable.getSelectionModel().selectedItemProperty().addListener((o, a, k) -> {
            if (k == null) return;
            namaField.setText(k.getNama());
            usernameField.setText(k.getUsername());
            passwordField.clear(); // hash tidak ditampilkan
            passwordField.setPromptText("kosongkan jika password tidak diubah");
        });
    }

    // CREATE
    @FXML
    private void handleSubmit() {
        Kasir k = new Kasir(namaField.getText().trim(), usernameField.getText().trim(), passwordField.getText());
        if (!validate(k, false, 0)) return;
        try {
            kasirDAO.insert(k); // password di-hash BCrypt di dalam DAO
            data.add(k);
            clearForm();
            showAlert("Success", "Kasir " + k.getNama() + " berhasil ditambahkan.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Insert failed! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // UPDATE
    @FXML
    private void handleUpdate() {
        Kasir selected = kasirTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a row in the table to update.");
            return;
        }
        boolean keepPassword = passwordField.getText().isEmpty();
        Kasir k = new Kasir(selected.getId(), namaField.getText().trim(), usernameField.getText().trim(),
                keepPassword ? selected.getPassword() : passwordField.getText());
        if (!validate(k, keepPassword, selected.getId())) return;

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to update this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        if (confirmation.getResult() == ButtonType.YES) {
            try {
                if (kasirDAO.update(k)) {
                    int index = data.indexOf(selected);
                    kasirTable.getSelectionModel().clearSelection();
                    data.set(index, k);
                    clearForm();
                    showAlert("Success", "Record updated successfully.");
                }
            } catch (SQLException ex) {
                showAlert("Error", "Failed to update record: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    // DELETE
    @FXML
    private void handleDelete() {
        Kasir selected = kasirTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a row in the table to delete.");
            return;
        }
        if (selected.getId() == MainWindowController.getCurrentKasir().getId()) {
            showAlert("Delete", "Akun yang sedang login tidak bisa dihapus.");
            return;
        }
        try {
            if (kasirDAO.punyaPesanan(selected.getId())) {
                showAlert("Delete", selected.getNama() + " sudah pernah membuat pesanan, tidak bisa dihapus.");
                return;
            }
        } catch (SQLException ex) {
            showAlert("Error", ex.getMessage());
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        if (confirmation.getResult() == ButtonType.YES) {
            try {
                if (kasirDAO.delete(selected.getId())) {
                    kasirTable.getSelectionModel().clearSelection();
                    data.remove(selected);
                    clearForm();
                    showAlert("Success", "Record deleted successfully.");
                }
            } catch (SQLException ex) {
                showAlert("Error", "Failed to delete record: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    // validate() dipanggil SEBELUM password di-hash.
    // keepPassword = true -> Update tanpa ganti password, jadi password tidak dicek.
    private boolean validate(Kasir k, boolean keepPassword, int idSendiri) {
        if (k.getNama().isEmpty() || k.getNama().length() > 50) {
            showWarning("Nama kasir wajib diisi (maks 50 karakter)!");
            return false;
        }
        if (!Kasir.isValidUsername(k.getUsername())) {
            showWarning("Username harus berupa email (misal: kasir@rumahsejoli.com)!");
            return false;
        }
        if (!keepPassword && !k.validate()) {
            showWarning("Password 8-20 karakter, minimal 1 angka, 1 huruf kecil,\n"
                    + "1 huruf besar, 1 karakter spesial (!@#$%^&+=()), tanpa spasi!");
            return false;
        }
        try {
            if (kasirDAO.usernameDipakai(k.getUsername(), idSendiri)) {
                showWarning("Username " + k.getUsername() + " sudah dipakai kasir lain!");
                return false;
            }
        } catch (SQLException ex) {
            showAlert("Error", ex.getMessage());
            return false;
        }
        return true;
    }

    @FXML
    private void clearForm() {
        namaField.clear();
        usernameField.clear();
        passwordField.clear();
        passwordField.setPromptText("");
        kasirTable.getSelectionModel().clearSelection();
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.showAndWait();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
