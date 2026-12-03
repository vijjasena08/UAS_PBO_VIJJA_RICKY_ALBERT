package main.java.controller;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/**
 * Controller main_window.fxml (Tab Style).
 * Tombol di sidebar membuka halaman sebagai Tab; kalau sudah terbuka, tab itu dipilih.
 */
public class DashboardController {
    @FXML private TabPane tabPane;
    @FXML private Label lblUser;

    @FXML
    public void initialize() {
        lblUser.setText("Hi, " + MainWindowController.getCurrentKasir().getNama());

        // Saat pindah tab, data di tab tujuan di-refresh
        // (misalnya menu baru langsung muncul di tab Buat Pesanan)
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == null) return;
            Object c = newTab.getUserData();
            if (c instanceof PesananController) ((PesananController) c).refreshMenu();
            if (c instanceof RiwayatPesananController) ((RiwayatPesananController) c).refresh();
        });

        handleBuatPesanan(); // tab yang terbuka pertama kali
    }

    @FXML private void handleBuatPesanan() { openTab("Buat Pesanan", "/main/resources/pesanan_form.fxml"); }
    @FXML private void handleRiwayat()     { openTab("Riwayat Pesanan", "/main/resources/riwayat_pesanan.fxml"); }
    @FXML private void handleKelolaMenu()  { openTab("Kelola Menu", "/main/resources/menu_table.fxml"); }
    @FXML private void handleKelolaKasir() { openTab("Kelola Kasir", "/main/resources/kasir_table.fxml"); }

    @FXML
    private void handleLogout() {
        MainWindowController.showLogin();
    }

    private void openTab(String title, String fxmlFile) {
        for (Tab tab : tabPane.getTabs()) {
            if (tab.getText().equals(title)) {
                tabPane.getSelectionModel().select(tab);
                return;
            }
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            Parent content = loader.load();
            Tab tab = new Tab(title, content);
            tab.setUserData(loader.getController());
            tabPane.getTabs().add(tab);
            tabPane.getSelectionModel().select(tab);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
