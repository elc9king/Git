package com.example.moddownloader.ui;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.util.concurrent.ExecutorService;

import com.example.moddownloader.service.ExecutorServiceProvider;

public class AsyncImageView extends ImageView {

    private static final ExecutorService EXECUTOR =
            ExecutorServiceProvider.getExecutor();

    public AsyncImageView(String url) {

        setFitWidth(62);
        setFitHeight(62);
        setPreserveRatio(true);
        setSmooth(true);

      if (url == null || url.isBlank()) {

         setImage(new Image(
            getClass().getResourceAsStream("/images/mod-placeholder.png")
        ));

         return;
         }

        EXECUTOR.submit(() -> {

            Platform.runLater(() -> {

    Image image = new Image(url, true);

    image.errorProperty().addListener((obs, oldValue, error) -> {

        if (Boolean.TRUE.equals(error)) {

            setImage(new Image(
                    getClass().getResourceAsStream("/images/mod-placeholder.png")
            ));

        }

        });

        setImage(image);

    });

        });

    }
}