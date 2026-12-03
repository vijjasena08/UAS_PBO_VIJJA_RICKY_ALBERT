package main.java.controller;

import java.sql.SQLException;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import main.java.database.MenuDAO;
import main.java.model.Makanan;
import main.java.model.Menu;
import main.java.model.Minuman;

/**
 * Controller menu_table.fxml (Kelola Menu) - versi GUI dari "Lihat Menu" & "Tambah Menu".
 * Makanan punya field Jenis, Minuman punya field Suhu (inheritance).
 */
public class MenuTableController {
    @FXML private TextField namaField;
    @FXML private TextField hargaField;
    @FXML private ToggleGroup kategoriGroup;
    @FXML private RadioButton makananRadio;
    @FXML private RadioButton minumanRadio;

    // khusus Makanan
    @FXML private Label jenisLabel;
    @FXML private TextField jenisField;
    // khusus Minuman
    @FXML private Label suhuLabel;
    @FXML private ComboBox<String> suhuComboBox;

    @FXML private TableView<Menu> menuTable;
    @FXML private Label lblStatus;

    private final ObservableList<Menu> data = FXCollections.observableArrayList();
    private final MenuDAO menuDAO = new MenuDAO();

    @FXML
    public void initialize() {
        suhuComboBox.setItems(FXCollections.observableArrayList("Dingin", "Panas"));
        suhuComboBox.setValue("Dingin");
        kategoriGroup.selectedToggleProperty().addListener((o, a, b) -> updateKategoriFields());
        updateKategoriFields();

        try {
            data.addAll(menuDAO.getAll());
            lblStatus.setText("Status: Connected to PostgreSQL successfully!");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Connection failed! " + ex.getMessage());
            ex.printStackTrace();
        }
        menuTable.setItems(data);

        menuTable.getSelectionModel().selectedItemProperty().addListener((o, a, m) -> {
            if (m != null) fillForm(m);
        });
    }

    private void fillForm(Menu m) {
        namaField.setText(m.getNama());
        hargaField.setText(String.valueOf((long) m.getHarga()));
        if (m instanceof Minuman) {
            minumanRadio.setSelected(true);
            suhuComboBox.setValue(((Minuman) m).getSuhu());
            jenisField.clear();
        } else {
            makananRadio.setSelected(true);
            jenisField.setText(((Makanan) m).getJenis());
        }
    }

    // CREATE
    @FXML
    private void handleSubmit() {
        Menu m = buildFromForm(0);
        if (m == null) return;
        try {
            menuDAO.insert(m);
            data.add(m);
            clearForm();
        } catch (SQLException ex) {
            lblStatus.setText("Status: Insert failed! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // UPDATE
    @FXML
    private void handleUpdate() {
        Menu selected = menuTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a row in the table to update.");
            return;
        }
        Menu updated = buildFromForm(selected.getId());
        if (updated == null) return;

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to update this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        if (confirmation.getResult() == ButtonType.YES) {
            try {
                if (menuDAO.update(updated)) {
                    int index = data.indexOf(selected);
                    menuTable.getSelectionModel().clearSelection();
                    data.set(index, updated);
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
        Menu selected = menuTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("No Selection", "Please select a row in the table to delete.");
            return;
        }
        try {
            if (menuDAO.pernahDipesan(selected.getId())) {
                showAlert("Delete", selected.getNama() + " sudah pernah dipesan, tidak bisa dihapus.\n"
                        + "(Supaya riwayat struk tetap utuh.)");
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
                if (menuDAO.delete(selected.getId())) {
                    menuTable.getSelectionModel().clearSelection();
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

    // Membuat object Makanan / Minuman dari isi form
    private Menu buildFromForm(int id) {
        double harga;
        try {
            harga = Double.parseDouble(hargaField.getText().trim().replace(".", ""));
        } catch (NumberFormatException e) {
            showWarning("Harga harus berupa angka (misal 42000)!");
            return null;
        }
        String nama = namaField.getText().trim();

        Menu m;
        if (minumanRadio.isSelected()) {
            m = new Minuman(id, nama, harga, 0, suhuComboBox.getValue());
        } else {
            String jenis = jenisField.getText().trim();
            if (jenis.isEmpty()) {
                showWarning("Jenis makanan wajib diisi (misal Nasi / Mie)!");
                return null;
            }
            m = new Makanan(id, nama, harga, 0, jenis);
        }
        if (!m.validate()) {
            showWarning("Nama menu wajib diisi (maks 50 karakter) dan harga harus lebih dari 0!");
            return null;
        }
        return m;
    }

    private void updateKategoriFields() {
        boolean minuman = minumanRadio.isSelected();
        setShown(jenisLabel, !minuman);
        setShown(jenisField, !minuman);
        setShown(suhuLabel, minuman);
        setShown(suhuComboBox, minuman);
    }

    private void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    @FXML
    private void clearForm() {
        namaField.clear();
        hargaField.clear();
        makananRadio.setSelected(true);
        jenisField.clear();
        suhuComboBox.setValue("Dingin");
        menuTable.getSelectionModel().clearSelection();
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
