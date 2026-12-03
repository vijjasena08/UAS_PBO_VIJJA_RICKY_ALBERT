package main.java.controller;

import java.io.IOException;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import main.java.model.Kasir;
import main.java.model.Pesanan;

/**
 * Pengatur jendela aplikasi:
 *  - Login Form (login_form.fxml)           -> showLogin()
 *  - Main Window tab style (main_window.fxml, controller: DashboardController)
 *  - Menyimpan Kasir yang sedang login
 *  - Menampilkan struk di WebView (javafx.web)
 */
public class MainWindowController {
    private static Stage stage;
    private static Kasir currentKasir;

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    public static void showLogin() {
        currentKasir = null;
        stage.hide();
        stage.setTitle("Rumah Sejoli - Login Kasir");
        stage.setScene(createScene(load("/main/resources/login_form.fxml"), 460, 400));
        stage.setResizable(false);
        stage.centerOnScreen();
        stage.show();
    }

    public static void showMainWindow(Kasir kasir) {
        currentKasir = kasir;
        stage.hide();
        stage.setTitle("Rumah Sejoli - Point of Sale");
        stage.setScene(createScene(load("/main/resources/main_window.fxml"), 1200, 780));
        stage.setResizable(true);
        stage.centerOnScreen();
        stage.show();
    }

    public static Kasir getCurrentKasir() {
        return currentKasir;
    }

    // Tampilkan struk (hasil Pesanan.cetakStruk()) di jendela baru memakai WebView
    public static void showStruk(Pesanan pesanan) {
        WebView webView = new WebView();
        webView.getEngine().load(pesanan.getStrukFile().toUri().toString());

        Stage strukStage = new Stage();

        Button btnPrint = new Button("Print / Simpan PDF");
        btnPrint.setOnAction(e -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(strukStage)) {
                webView.getEngine().print(job);
                job.endJob();
            }
        });
        Button btnTutup = new Button("Tutup");
        btnTutup.setOnAction(e -> strukStage.close());

        btnPrint.setMinWidth(Region.USE_PREF_SIZE);
        btnTutup.setMinWidth(Region.USE_PREF_SIZE);

        Label lblFile = new Label(pesanan.getNoStruk());
        lblFile.setMinWidth(0);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(10, lblFile, spacer, btnPrint, btnTutup);
        toolbar.setPadding(new Insets(8, 12, 8, 12));
        toolbar.setAlignment(Pos.CENTER_LEFT);

        BorderPane root = new BorderPane(webView);
        root.setTop(toolbar);

        strukStage.setTitle("Struk " + pesanan.getNoStruk());
        strukStage.initOwner(stage);
        strukStage.setScene(new Scene(root, 480, 760));
        strukStage.show();
    }

    private static Parent load(String fxmlFile) {
        try {
            return FXMLLoader.load(MainWindowController.class.getResource(fxmlFile));
        } catch (IOException e) {
            throw new RuntimeException("Gagal memuat " + fxmlFile, e);
        }
    }

    private static Scene createScene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(
                MainWindowController.class.getResource("/main/resources/css/style.css").toExternalForm());
        return scene;
    }
}
