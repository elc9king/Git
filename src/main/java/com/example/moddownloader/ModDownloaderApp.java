package com.example.moddownloader;

import com.example.moddownloader.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class ModDownloaderApp extends Application {
    @Override
    public void start(Stage stage) {
        MainView mainView = new MainView(stage);
        Scene scene = new Scene(mainView.root(), 1180, 760);
        scene.getStylesheets().add(getClass().getResource("/com/example/moddownloader/styles.css").toExternalForm());

        stage.setTitle("Minecraft Mod Downloader");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
