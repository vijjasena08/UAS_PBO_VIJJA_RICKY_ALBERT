package main.java.controller;

import java.sql.SQLException;
import java.time.LocalDateTime;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import main.java.database.MenuDAO;
import main.java.database.PesananDAO;
import main.java.model.Menu;
import main.java.model.Pelanggan;
import main.java.model.Pembayaran;
import main.java.model.Pesanan;
import main.java.model.Rupiah;

/**
 * Controller pesanan_form.fxml (Buat Pesanan / kasir).
 * Versi GUI dari buatPesanan() di program CLI:
 *   data pelanggan -> pilih menu + jumlah -> ringkasan -> pembayaran -> cetak struk
 */
public class PesananController {
    // Data pelanggan
    @FXML private TextField namaPelangganField;
    @FXML private ToggleGroup tipeGroup;
    @FXML private RadioButton dineInRadio;
    @FXML private RadioButton takeAwayRadio;
    @FXML private TextField noMejaField;

    // Pilih menu
    @FXML private ComboBox<Menu> menuComboBox;
    @FXML private Spinner<Integer> jumlahSpinner;
    @FXML private TableView<Menu> keranjangTable;

    // Ringkasan
    @FXML private Label lblJumlahItem;
    @FXML private Label lblSubtotal;
    @FXML private Label lblService;
    @FXML private Label lblPb1;
    @FXML private Label lblGrandTotal;

    // Pembayaran
    @FXML private ComboBox<String> metodeComboBox;
    @FXML private TextField uangField;
    @FXML private Label lblKembalian;
    @FXML private Label lblStatus;

    private final MenuDAO menuDAO = new MenuDAO();
    private final PesananDAO pesananDAO = new PesananDAO();

    // Pesanan yang sedang dibuat (menampung listMenu sebelum dibayar)
    private Pesanan pesananBaru = new Pesanan();
    private final ObservableList<Menu> keranjang = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        jumlahSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 99, 1));
        jumlahSpinner.setEditable(true);

        metodeComboBox.setItems(FXCollections.observableArrayList("QRIS", "TUNAI", "DEBIT"));
        metodeComboBox.setValue("QRIS");
        metodeComboBox.valueProperty().addListener((o, a, b) -> updatePembayaran());
        uangField.textProperty().addListener((o, a, b) -> updatePembayaran());

        // TAKE AWAY tidak perlu nomor meja
        tipeGroup.selectedToggleProperty().addListener((o, a, b) -> {
            boolean takeAway = takeAwayRadio.isSelected();
            noMejaField.setDisable(takeAway);
            if (takeAway) noMejaField.clear();
        });

        keranjangTable.setItems(keranjang);
        refreshMenu();
        updateRingkasan();
    }

    // Isi ulang pilihan menu dari database (dipanggil juga saat tab dibuka lagi)
    public void refreshMenu() {
        try {
            menuComboBox.setItems(FXCollections.observableArrayList(menuDAO.getAll()));
            lblStatus.setText("Status: Connected to PostgreSQL successfully!");
        } catch (SQLException ex) {
            lblStatus.setText("Status: Connection failed! " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void handleTambahItem() {
        Menu dipilih = menuComboBox.getValue();
        if (dipilih == null) {
            showWarning("Pilih menu dulu!");
            return;
        }
        Integer jumlah = jumlahSpinner.getValue();
        if (jumlah == null || jumlah <= 0) {
            showWarning("Jumlah harus lebih dari 0.");
            return;
        }
        // salin() -> objek baru (Makanan/Minuman) supaya jumlah di daftar menu tidak berubah
        pesananBaru.addMenu(dipilih.salin(jumlah));
        keranjang.setAll(pesananBaru.getListMenu());
        keranjangTable.refresh();
        jumlahSpinner.getValueFactory().setValue(1);
        menuComboBox.setValue(null);
        updateRingkasan();
    }

    @FXML
    private void handleHapusItem() {
        Menu item = keranjangTable.getSelectionModel().getSelectedItem();
        if (item == null) {
            showWarning("Pilih item di tabel pesanan yang mau dihapus!");
            return;
        }
        pesananBaru.removeMenu(item);
        keranjang.setAll(pesananBaru.getListMenu());
        updateRingkasan();
    }

    @FXML
    private void handleBatal() {
        if (keranjang.isEmpty()) {
            resetForm();
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Batalkan pesanan ini? Semua item akan dihapus.", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait();
        if (confirm.getResult() == ButtonType.YES) resetForm();
    }

    // Bayar -> simpan ke database -> cetak struk
    @FXML
    private void handleBayar() {
        // 1. Data pelanggan
        String tipe = takeAwayRadio.isSelected() ? "TAKE AWAY" : "DINE IN";
        int meja = 0;
        if ("DINE IN".equals(tipe)) {
            try {
                meja = Integer.parseInt(noMejaField.getText().trim());
            } catch (NumberFormatException e) {
                showWarning("Nomor meja harus berupa angka!");
                return;
            }
        }
        Pelanggan pelanggan = new Pelanggan(namaPelangganField.getText().trim(), meja, tipe);
        if (!pelanggan.validate()) {
            showWarning("Nama pelanggan wajib diisi (maks 50 karakter)\n"
                    + "dan nomor meja harus lebih dari 0 untuk DINE IN!");
            return;
        }

        // 2. Item pesanan
        if (pesananBaru.getListMenu().isEmpty()) {
            showWarning("Pesanan masih kosong. Tambahkan minimal 1 menu!");
            return;
        }
        double grandTotal = pesananBaru.hitungGrandTotal();

        // 3. Pembayaran
        String metode = metodeComboBox.getValue();
        Pembayaran bayar;
        if ("TUNAI".equals(metode)) {
            Double uang = parseUang();
            if (uang == null) {
                showWarning("Masukkan uang yang dibayar (angka)!");
                return;
            }
            if (uang < grandTotal) {
                showWarning("Uang kurang! Grand total Rp " + Rupiah.format(grandTotal));
                return;
            }
            bayar = new Pembayaran("TUNAI", uang);
        } else {
            bayar = new Pembayaran(metode, grandTotal);
        }
        bayar.hitungKembalian(grandTotal);

        // 4. Konfirmasi (seperti "Lanjutkan pesanan? (y/n)" di versi CLI)
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Grand Total: Rp " + Rupiah.format(grandTotal) + "\n"
                + "Pembayaran: " + metode
                + (bayar.getKembalian() > 0 ? "\nKembalian: Rp " + Rupiah.format(bayar.getKembalian()) : "")
                + "\n\nLanjutkan pesanan?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Konfirmasi Pesanan");
        confirm.showAndWait();
        if (confirm.getResult() != ButtonType.YES) return;

        // 5. Simpan + cetak struk
        try {
            pesananBaru.setNoStruk(pesananDAO.generateNoStruk());
            pesananBaru.setSalesNo("SRMSJ" + System.currentTimeMillis());
            pesananBaru.setNamaToko("Rumah Sejoli");
            pesananBaru.setTanggal(LocalDateTime.now());
            pesananBaru.setKasir(MainWindowController.getCurrentKasir());
            pesananBaru.setPelanggan(pelanggan);
            pesananBaru.setPembayaran(bayar);

            pesananDAO.insert(pesananBaru);

            pesananBaru.cetakStruk();                  // method dari interface CetakStruk
            MainWindowController.showStruk(pesananBaru);
            lblStatus.setText("Status: Pesanan " + pesananBaru.getNoStruk() + " berhasil disimpan.");
            resetForm();
        } catch (SQLException ex) {
            showAlert("Error", "Gagal menyimpan pesanan: " + ex.getMessage());
            ex.printStackTrace();
        } catch (RuntimeException ex) {
            showAlert("Error", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void updateRingkasan() {
        pesananBaru.hitungGrandTotal();
        lblJumlahItem.setText(pesananBaru.getJumlahItem() + " items");
        lblSubtotal.setText(Rupiah.format(pesananBaru.getSubtotal()));
        lblService.setText(Rupiah.format(pesananBaru.getServiceCharge()));
        lblPb1.setText(Rupiah.format(pesananBaru.getPb1()));
        lblGrandTotal.setText("Rp " + Rupiah.format(pesananBaru.getGrandTotal()));
        updatePembayaran();
    }

    // Uang dibayar hanya diisi untuk TUNAI; kembalian dihitung langsung
    private void updatePembayaran() {
        boolean tunai = "TUNAI".equals(metodeComboBox.getValue());
        uangField.setDisable(!tunai);
        if (!tunai) {
            lblKembalian.setText("-");
            return;
        }
        Double uang = parseUang();
        double total = pesananBaru.getGrandTotal();
        if (uang == null) {
            lblKembalian.setText("-");
        } else if (uang < total) {
            lblKembalian.setText("Uang kurang Rp " + Rupiah.format(total - uang));
        } else {
            lblKembalian.setText("Rp " + Rupiah.format(uang - total));
        }
    }

    private Double parseUang() {
        String s = uangField.getText() == null ? "" : uangField.getText().trim().replace(".", "");
        if (s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void resetForm() {
        pesananBaru = new Pesanan();
        keranjang.clear();
        namaPelangganField.clear();
        dineInRadio.setSelected(true);
        noMejaField.clear();
        menuComboBox.setValue(null);
        jumlahSpinner.getValueFactory().setValue(1);
        metodeComboBox.setValue("QRIS");
        uangField.clear();
        updateRingkasan();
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
