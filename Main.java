package main.java.view;

import javafx.application.Application;
import javafx.stage.Stage;
import main.java.controller.MainWindowController;

public class Main extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        // Aplikasi dimulai dari Login Kasir.
        // Setelah login berhasil -> Main Window dengan tampilan Tab.
        MainWindowController.init(primaryStage);
        MainWindowController.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
