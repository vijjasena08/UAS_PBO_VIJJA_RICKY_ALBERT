package main.java.controller;

import java.sql.SQLException;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.PesananDAO;
import main.java.model.Menu;
import main.java.model.Pesanan;
import main.java.model.Rupiah;

/**
 * Controller riwayat_pesanan.fxml (versi GUI dari "Cetak Struk Terakhir").
 * Semua pesanan dari database bisa dilihat, dicari, dicetak ulang struknya, atau dihapus.
 */
public class RiwayatPesananController {
    @FXML private TextField cariField;
    @FXML private TableView<Pesanan> pesananTable;
    @FXML private TableView<Menu> detailTable;
    @FXML private Label lblRingkasan;
    @FXML private Label lblStatus;

    private final PesananDAO pesananDAO = new PesananDAO();
    private final ObservableList<Pesanan> data = FXCollections.observableArrayList();
    private FilteredList<Pesanan> filtered;

    @FXML
    public void initialize() {
        filtered = new FilteredList<>(data, p -> true);
        pesananTable.setItems(filtered);

        // Cari berdasarkan no struk / nama pelanggan / kasir
        cariField.textProperty().addListener((o, a, kata) -> {
            String k = kata == null ? "" : kata.trim().toLowerCase();
            filtered.setPredicate(p -> k.isEmpty()
                    || p.getNoStruk().toLowerCase().contains(k)
                    || p.getNamaPelanggan().toLowerCase().contains(k)
                    || (p.getKasir() != null && p.getKasir().getNama().toLowerCase().contains(k)));
        });

        pesananTable.getSelectionModel().selectedItemProperty().addListener((o, a, p) -> showDetail(p));
        refresh();
    }

    public void refresh() {
        try {
            data.setAll(pesananDAO.getAll());
            lblStatus.setText("Status: " + data.size() + " pesanan dimuat dari PostgreSQL.");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Connection failed! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void showDetail(Pesanan p) {
        if (p == null) {
            detailTable.getItems().clear();
            lblRingkasan.setText("");
            return;
        }
        detailTable.setItems(FXCollections.observableArrayList(p.getListMenu()));
        lblRingkasan.setText(p.getJumlahItem() + " items   |   Subtotal " + Rupiah.format(p.getSubtotal())
                + "   |   Service " + Rupiah.format(p.getServiceCharge())
                + "   |   PB1 " + Rupiah.format(p.getPb1())
                + "   |   Grand Total Rp " + Rupiah.format(p.getGrandTotal()));
    }

    @FXML
    private void handleRefresh() {
        refresh();
    }

    // Cetak ulang struk (interface CetakStruk)
    @FXML
    private void handleCetakUlang() {
        Pesanan p = pesananTable.getSelectionModel().getSelectedItem();
        if (p == null) {
            showAlert("No Selection", "Pilih pesanan di tabel yang mau dicetak struknya.");
            return;
        }
        try {
            p.cetakStruk();
            MainWindowController.showStruk(p);
        } catch (RuntimeException ex) {
            showAlert("Error", ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void handleDelete() {
        Pesanan p = pesananTable.getSelectionModel().getSelectedItem();
        if (p == null) {
            showAlert("No Selection", "Please select a row in the table to delete.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Hapus pesanan " + p.getNoStruk() + "?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        if (confirmation.getResult() == ButtonType.YES) {
            try {
                if (pesananDAO.delete(p.getId())) {
                    data.remove(p);
                    showAlert("Success", "Record deleted successfully.");
                }
            } catch (SQLException ex) {
                showAlert("Error", "Failed to delete record: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
