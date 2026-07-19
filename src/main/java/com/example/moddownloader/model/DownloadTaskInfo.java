package com.example.moddownloader.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class DownloadTaskInfo {
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty fileName = new SimpleStringProperty();
    private final DoubleProperty progress = new SimpleDoubleProperty(0);
    private final ObjectProperty<DownloadStatus> status = new SimpleObjectProperty<>(DownloadStatus.QUEUED);
    private final StringProperty message = new SimpleStringProperty("Queued");

    public DownloadTaskInfo(String title, String fileName) {
        this.title.set(title);
        this.fileName.set(fileName);
    }

    public StringProperty titleProperty() {
        return title;
    }

    public StringProperty fileNameProperty() {
        return fileName;
    }

    public DoubleProperty progressProperty() {
        return progress;
    }

    public ObjectProperty<DownloadStatus> statusProperty() {
        return status;
    }

    public StringProperty messageProperty() {
        return message;
    }
}
